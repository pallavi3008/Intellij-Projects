package in.railways.blockplanner.service.configuration;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

@NullMarked
public final class BlockPlannerProperties {

    private BlockPlannerProperties() {}

    @ConfigurationProperties(prefix = "blockplanner.safety")
    public record SafetyProperties(
            boolean testFixturesActive,
            @Nullable String testFixturesPath,
            boolean referenceAdaptersActive,
            boolean allowUnapprovedPolicies,
            boolean requireApprovedPolicyOnBoot) {}

    @ConfigurationProperties(prefix = "blockplanner.handoff")
    public record HandoffProperties(
            boolean enabled, @Nullable String signedAuthorizationRef) {}
}
