package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.time.Instant;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class PolicyUseCase {

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.PolicyQueryPort policyQueryPort;

    public PolicyUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.PolicyQueryPort policyQueryPort) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.policyQueryPort = policyQueryPort;
    }

    public PolicyDtos.PolicyPage listPolicies(
            @Nullable String corridorCode,
            ApiEnums.@Nullable PolicyTier tier,
            boolean includeExpired,
            int page,
            int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        if (corridorCode != null) {
            actor.requireCorridorScope(corridorCode);
        }
        boolean excludeUnapproved = runtimeModePort.isProduction();
        ApplicationPorts.PageSlice<PolicyDtos.PolicySummary> slice =
                policyQueryPort.listPolicies(
                        corridorCode,
                        tier,
                        includeExpired,
                        excludeUnapproved,
                        Instant.now(),
                        page,
                        size);
        return new PolicyDtos.PolicyPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }
}
