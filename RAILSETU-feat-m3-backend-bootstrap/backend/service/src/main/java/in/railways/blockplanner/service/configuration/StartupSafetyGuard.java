package in.railways.blockplanner.service.configuration;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.security.DevAuthConfig;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

/**
 * Fail-closed operational safety guard. Aborts {@code prod} startup if any test fixtures,
 * reference adapters, development authentication, unapproved/expired policies, or unsigned
 * external handoff configuration are active.
 */
@Component
@NullMarked
public class StartupSafetyGuard implements SmartInitializingSingleton {

    private final Environment environment;
    private final ApplicationContext applicationContext;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ObjectProvider<ApplicationPorts.PolicyQueryPort> policyQueryPortProvider;
    private final ObjectProvider<JwtDecoder> jwtDecoderProvider;
    private final BlockPlannerProperties.SafetyProperties safetyProperties;
    private final BlockPlannerProperties.HandoffProperties handoffProperties;

    public StartupSafetyGuard(
            Environment environment,
            ApplicationContext applicationContext,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ObjectProvider<ApplicationPorts.PolicyQueryPort> policyQueryPortProvider,
            ObjectProvider<JwtDecoder> jwtDecoderProvider,
            BlockPlannerProperties.SafetyProperties safetyProperties,
            BlockPlannerProperties.HandoffProperties handoffProperties) {
        this.environment = environment;
        this.applicationContext = applicationContext;
        this.runtimeModePort = runtimeModePort;
        this.policyQueryPortProvider = policyQueryPortProvider;
        this.jwtDecoderProvider = jwtDecoderProvider;
        this.safetyProperties = safetyProperties;
        this.handoffProperties = handoffProperties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        verifyStartupSafety();
    }

    public void verifyStartupSafety() {
        if (!environment.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }

        if (runtimeModePort.currentMode() != ApiEnums.OperationalMode.PRODUCTION) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: prod requires OperationalMode.PRODUCTION.");
        }
        if (!applicationContext.getBeansOfType(DevAuthConfig.class).isEmpty()) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: DevAuthConfig must never be active in prod.");
        }
        if (!applicationContext.getBeansOfType(DevReferencePortConfiguration.class).isEmpty()) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: DevReferencePortConfiguration must never be active in prod.");
        }
        if (safetyProperties.testFixturesActive()
                || (safetyProperties.testFixturesPath() != null
                        && !safetyProperties.testFixturesPath().isBlank())) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: test-fixtures cannot be active in prod.");
        }
        if (safetyProperties.referenceAdaptersActive()) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: reference adapters cannot be active in prod.");
        }
        if (safetyProperties.allowUnapprovedPolicies()) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: allowUnapprovedPolicies cannot be true in prod.");
        }

        if (handoffProperties.enabled()
                && (handoffProperties.signedAuthorizationRef() == null
                        || handoffProperties.signedAuthorizationRef().isBlank())) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: external handoff enabled in prod without signedAuthorizationRef.");
        }

        boolean workerOnly =
                environment.acceptsProfiles(Profiles.of("ingest-worker", "solve-worker"))
                        && !environment.acceptsProfiles(Profiles.of("api"));
        if (!workerOnly && jwtDecoderProvider.getIfAvailable() == null) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: OIDC JwtDecoder is required for prod API runtime.");
        }

        ApplicationPorts.PolicyQueryPort policyPort = policyQueryPortProvider.getIfAvailable();
        if (policyPort == null) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: PolicyQueryPort is required in prod.");
        }

        Instant now = Instant.now();
        List<PolicyDtos.PolicySummary> policies =
                policyPort.listPolicies(null, null, true, false, now, 0, 200).items();
        long validApprovedCount = 0;
        for (PolicyDtos.PolicySummary policy : policies) {
            if (policy.tier() != ApiEnums.PolicyTier.APPROVED) {
                throw new IllegalStateException(
                        "StartupSafetyGuard abort: unapproved policy '"
                                + policy.policyId()
                                + "' active in prod.");
            }
            if (now.isBefore(policy.effectiveFromUtc()) || now.isAfter(policy.effectiveToUtc())) {
                throw new IllegalStateException(
                        "StartupSafetyGuard abort: expired policy '"
                                + policy.policyId()
                                + "' active in prod.");
            }
            validApprovedCount++;
        }
        if (safetyProperties.requireApprovedPolicyOnBoot() && validApprovedCount == 0) {
            throw new IllegalStateException(
                    "StartupSafetyGuard abort: at least one valid APPROVED policy is required in prod.");
        }
    }
}
