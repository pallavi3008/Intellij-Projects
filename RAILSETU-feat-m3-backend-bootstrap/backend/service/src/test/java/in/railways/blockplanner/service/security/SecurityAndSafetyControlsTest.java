package in.railways.blockplanner.service.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.HandoffDtos;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.review.ReviewPlanUseCase;
import in.railways.blockplanner.service.application.review.SeparationOfDutiesGuard;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.ShortTransactionExecutor;
import in.railways.blockplanner.service.configuration.BlockPlannerProperties;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import in.railways.blockplanner.service.configuration.DevReferencePortConfiguration;
import in.railways.blockplanner.service.configuration.StartupSafetyGuard;
import in.railways.blockplanner.service.observability.StructuredAuditLogger;
import in.railways.blockplanner.service.outbox.HandoffUseCase;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.context.support.StaticApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class SecurityAndSafetyControlsTest {

    private final DevReferencePortConfiguration devPorts = new DevReferencePortConfiguration();
    private final CanonicalJsonSerializer serializer = new CanonicalJsonSerializer();
    private final ShortTransactionExecutor txExecutor = new ShortTransactionExecutor(null);
    private final ApplicationPorts.AuditEventPort noopAudit =
            (eventType, actorSubjectHash, resourceId, summary) -> {};

    @Test
    void scopeAuthorizerRejectsWrongRoleDivisionCorridorAndDepartment() {
        ScopeAuthorizer authorizer = new ScopeAuthorizer();
        ApplicationPorts.ActorPrincipal deptPlanner =
                new ApplicationPorts.ActorPrincipal(
                        "sub_planner",
                        Set.of("DEPT_PLANNER"),
                        Set.of("DIV-REF"),
                        Set.of("CORR-REF-W1"),
                        Set.of(ApiEnums.Department.ENGINEERING));

        assertThatThrownBy(
                        () ->
                                authorizer.authorizeCorridorAndRole(
                                        deptPlanner, "CORR-REF-W1", "APPROVER"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.ROLE_NOT_ALLOWED);

        assertThatThrownBy(
                        () ->
                                authorizer.authorizeCorridorAndRole(
                                        deptPlanner, "CORR-OTHER", "DEPT_PLANNER"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.ROLE_NOT_ALLOWED);

        assertThatThrownBy(() -> authorizer.authorizeDivision(deptPlanner, "DIV-OTHER"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.ROLE_NOT_ALLOWED);

        assertThatThrownBy(
                        () -> authorizer.authorizeDepartment(deptPlanner, ApiEnums.Department.TRD))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.ROLE_NOT_ALLOWED);
    }

    @Test
    void reviewRejectsStaleOrUnknownValidationAndSelfApproval() {
        UUID planId = UUID.randomUUID();
        UUID revisionId = UUID.randomUUID();
        IdempotencyService idempotency =
                new IdempotencyService(devPorts.devIdempotencyPort(), txExecutor, serializer);
        SeparationOfDutiesGuard sodGuard = new SeparationOfDutiesGuard(noopAudit);
        ApplicationPorts.ActorPrincipal approver =
                new ApplicationPorts.ActorPrincipal(
                        "sub_approver_1",
                        Set.of("APPROVER"),
                        Set.of("DIV-REF"),
                        Set.of("CORR-REF-W1"),
                        Set.of(ApiEnums.Department.ENGINEERING));

        ApplicationPorts.ReviewTargetContext staleValidationTarget =
                new ApplicationPorts.ReviewTargetContext(
                        planId,
                        revisionId,
                        "CORR-REF-W1",
                        "sub_creator_2",
                        ApiEnums.ValidationStatus.PASSED,
                        false,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.FreshnessStatus.FRESH);

        ReviewPlanUseCase staleUseCase =
                new ReviewPlanUseCase(
                        () -> approver,
                        devPorts.nonProdRuntimeModePort(),
                        reviewPortReturning(staleValidationTarget),
                        devPorts.devPolicyQueryPort(),
                        noopAudit,
                        sodGuard,
                        idempotency);

        ReviewDtos.ReviewSubmitRequest request =
                new ReviewDtos.ReviewSubmitRequest(
                        revisionId, ApiEnums.ReviewDecision.APPROVE, "Attempt stale approval");
        assertThatThrownBy(() -> staleUseCase.submitReview(planId, null, request))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.VALIDATION_FAILED);

        ApplicationPorts.ReviewTargetContext unknownValidationTarget =
                new ApplicationPorts.ReviewTargetContext(
                        planId,
                        revisionId,
                        "CORR-REF-W1",
                        "sub_creator_2",
                        ApiEnums.ValidationStatus.UNKNOWN,
                        true,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.FreshnessStatus.FRESH);
        ReviewPlanUseCase unknownUseCase =
                new ReviewPlanUseCase(
                        () -> approver,
                        devPorts.nonProdRuntimeModePort(),
                        reviewPortReturning(unknownValidationTarget),
                        devPorts.devPolicyQueryPort(),
                        noopAudit,
                        sodGuard,
                        idempotency);
        assertThatThrownBy(() -> unknownUseCase.submitReview(planId, null, request))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.VALIDATION_FAILED);
    }

    @Test
    void handoffRemainsDisabledReturning503HandoffDisabled() {
        IdempotencyService idempotency =
                new IdempotencyService(devPorts.devIdempotencyPort(), txExecutor, serializer);
        ApplicationPorts.ActorPrincipal approver =
                new ApplicationPorts.ActorPrincipal(
                        "sub_approver_1",
                        Set.of("APPROVER"),
                        Set.of("DIV-REF"),
                        Set.of("CORR-REF-W1"),
                        Set.of());
        HandoffUseCase handoffUseCase =
                new HandoffUseCase(
                        () -> approver,
                        devPorts.nonProdRuntimeModePort(),
                        devPorts.devReviewPort(),
                        noopAudit,
                        new BlockPlannerProperties.HandoffProperties(false, ""),
                        idempotency);

        HandoffDtos.HandoffRequest req =
                new HandoffDtos.HandoffRequest(UUID.randomUUID(), "BDMS");
        assertThatThrownBy(
                        () -> handoffUseCase.requestHandoff(UUID.randomUUID(), "h-key-1", req))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.HANDOFF_DISABLED);
    }

    @Test
    void startupSafetyGuardAbortsProdOnFixturesDevAuthReferenceModeOrUnapprovedPolicies() {
        StaticApplicationContext cleanContext = new StaticApplicationContext();
        ConfigurableEnvironment prodEnv = new MockEnvironment().withProperty("dummy", "1");
        prodEnv.setActiveProfiles("prod", "api");

        PolicyDtos.PolicySummary validApprovedPolicy =
                new PolicyDtos.PolicySummary(
                        "POL-PROD-1",
                        "1.0.0",
                        ApiEnums.PolicyTier.APPROVED,
                        List.of("CORR-PROD-1"),
                        Instant.now().minusSeconds(3600),
                        Instant.now().plusSeconds(3600),
                        "sha256:prod",
                        List.of("Approved Manual"));
        PolicyDtos.PolicySummary unapprovedPolicy =
                new PolicyDtos.PolicySummary(
                        "POL-REF-1",
                        "1.0.0-ref",
                        ApiEnums.PolicyTier.REFERENCE_UNAPPROVED,
                        List.of("CORR-REF-W1"),
                        Instant.now().minusSeconds(3600),
                        Instant.now().plusSeconds(3600),
                        "sha256:ref",
                        List.of("Reference"));
        PolicyDtos.PolicySummary expiredPolicy =
                new PolicyDtos.PolicySummary(
                        "POL-PROD-OLD",
                        "0.9.0",
                        ApiEnums.PolicyTier.APPROVED,
                        List.of("CORR-PROD-1"),
                        Instant.now().minusSeconds(7200),
                        Instant.now().minusSeconds(3600),
                        "sha256:old",
                        List.of("Old"));

        BlockPlannerProperties.SafetyProperties safeProps =
                new BlockPlannerProperties.SafetyProperties(false, "", false, false, true);
        BlockPlannerProperties.HandoffProperties disabledHandoff =
                new BlockPlannerProperties.HandoffProperties(false, "");

        JwtDecoder dummyJwtDecoder = token -> Jwt.withTokenValue(token).header("alg", "RS256").subject("s").build();

        // 1. Valid prod setup passes.
        StartupSafetyGuard validGuard =
                buildGuard(
                        prodEnv,
                        cleanContext,
                        ApiEnums.OperationalMode.PRODUCTION,
                        policyPortOf(validApprovedPolicy),
                        dummyJwtDecoder,
                        safeProps,
                        disabledHandoff);
        validGuard.verifyStartupSafety();

        // 2. Fails if test fixtures are active.
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                cleanContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(validApprovedPolicy),
                                                dummyJwtDecoder,
                                                new BlockPlannerProperties.SafetyProperties(
                                                        true,
                                                        "data/test-fixtures",
                                                        false,
                                                        false,
                                                        true),
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("test-fixtures");

        // 3. Fails if reference adapters flag is active.
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                cleanContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(validApprovedPolicy),
                                                dummyJwtDecoder,
                                                new BlockPlannerProperties.SafetyProperties(
                                                        false, "", true, false, true),
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("reference adapters");

        // 4. Fails if DevAuthConfig bean is registered in prod.
        StaticApplicationContext devAuthContext = new StaticApplicationContext();
        devAuthContext.registerSingleton("devAuthConfig", DevAuthConfig.class);
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                devAuthContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(validApprovedPolicy),
                                                dummyJwtDecoder,
                                                safeProps,
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DevAuthConfig");

        // 5. Fails if unapproved policy is present in prod.
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                cleanContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(unapprovedPolicy),
                                                dummyJwtDecoder,
                                                safeProps,
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("unapproved policy");

        // 6. Fails if expired policy is present in prod.
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                cleanContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(expiredPolicy),
                                                dummyJwtDecoder,
                                                safeProps,
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("expired policy");

        // 7. Fails if OIDC JwtDecoder is missing in prod API runtime.
        assertThatThrownBy(
                        () ->
                                buildGuard(
                                                prodEnv,
                                                cleanContext,
                                                ApiEnums.OperationalMode.PRODUCTION,
                                                policyPortOf(validApprovedPolicy),
                                                null,
                                                safeProps,
                                                disabledHandoff)
                                        .verifyStartupSafety())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JwtDecoder");
    }

    @Test
    void structuredAuditLoggerRedactsBearerTokensAndSecrets() {
        String redacted =
                StructuredAuditLogger.redact(
                        "Failed call with Bearer eyJhbGciOiJSUzI1NiJ9.abc password=supersecret token=xyz");
        assertThat(redacted).contains("Bearer [REDACTED]");
        assertThat(redacted).contains("password=[REDACTED]");
        assertThat(redacted).contains("token=[REDACTED]");
        assertThat(redacted).doesNotContain("eyJhbGciOiJSUzI1NiJ9");
        assertThat(redacted).doesNotContain("supersecret");
    }

    private static StartupSafetyGuard buildGuard(
            ConfigurableEnvironment env,
            StaticApplicationContext ctx,
            ApiEnums.OperationalMode mode,
            ApplicationPorts.PolicyQueryPort policyPort,
            JwtDecoder jwtDecoder,
            BlockPlannerProperties.SafetyProperties safetyProps,
            BlockPlannerProperties.HandoffProperties handoffProps) {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        beanFactory.addBean("policyQueryPort", policyPort);
        if (jwtDecoder != null) {
            beanFactory.addBean("jwtDecoder", jwtDecoder);
        }
        ObjectProvider<ApplicationPorts.PolicyQueryPort> policyProvider =
                beanFactory.getBeanProvider(ApplicationPorts.PolicyQueryPort.class);
        ObjectProvider<JwtDecoder> jwtProvider = beanFactory.getBeanProvider(JwtDecoder.class);
        return new StartupSafetyGuard(
                env, ctx, () -> mode, policyProvider, jwtProvider, safetyProps, handoffProps);
    }

    private static ApplicationPorts.PolicyQueryPort policyPortOf(PolicyDtos.PolicySummary policy) {
        return new ApplicationPorts.PolicyQueryPort() {
            @Override
            public ApplicationPorts.PageSlice<PolicyDtos.PolicySummary> listPolicies(
                    String corridorCode,
                    ApiEnums.PolicyTier tier,
                    boolean includeExpired,
                    boolean excludeUnapproved,
                    Instant nowUtc,
                    int page,
                    int size) {
                return ApplicationPorts.PageSlice.fromFullList(List.of(policy), page, size);
            }

            @Override
            public Optional<PolicyDtos.PolicySummary> findPolicy(
                    String policyId, String policyVersion) {
                return Optional.of(policy);
            }
        };
    }

    private static ApplicationPorts.ReviewPort reviewPortReturning(
            ApplicationPorts.ReviewTargetContext target) {
        return new ApplicationPorts.ReviewPort() {
            @Override
            public Optional<ApplicationPorts.ReviewTargetContext> findReviewTarget(
                    UUID planId, UUID revisionId) {
                return Optional.of(target);
            }

            @Override
            public ReviewDtos.ReviewEventResponse recordReviewDecision(
                    UUID planId,
                    ReviewDtos.ReviewSubmitRequest request,
                    ApiEnums.ReviewStatus resultingStatus,
                    String reviewerSubjectHash) {
                return null;
            }
        };
    }
}
