package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PlanDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class PlanQueryUseCase {

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.PlanQueryPort planQueryPort;

    public PlanQueryUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.PlanQueryPort planQueryPort) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.planQueryPort = planQueryPort;
    }

    public PlanDtos.PlanPage listPlans(
            @Nullable String corridorCode,
            ApiEnums.@Nullable PlanningHorizon horizon,
            ApiEnums.@Nullable ReviewStatus reviewStatus,
            int page,
            int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        if (corridorCode != null) {
            actor.requireCorridorScope(corridorCode);
        }
        ApplicationPorts.PageSlice<PlanDtos.PlanSummaryResponse> slice =
                planQueryPort.listPlans(
                        corridorCode, horizon, reviewStatus, actor.allowedCorridors(), page, size);
        return new PlanDtos.PlanPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }

    public PlanDtos.PlanSummaryResponse getPlan(UUID planId, @Nullable Integer revisionNumber) {
        if (revisionNumber != null && revisionNumber < 1) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT, "revisionNumber must be >= 1.");
        }
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        PlanDtos.PlanSummaryResponse plan =
                planQueryPort
                        .findPlanSummary(planId, revisionNumber)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Plan " + planId + " was not found."));
        actor.requireCorridorScope(plan.corridorCode());
        return plan;
    }

    public PlanDtos.PlanRevisionSummaryPage listRevisions(UUID planId, int page, int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        PlanDtos.PlanSummaryResponse plan =
                planQueryPort
                        .findPlanSummary(planId, null)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Plan " + planId + " was not found."));
        actor.requireCorridorScope(plan.corridorCode());

        ApplicationPorts.PageSlice<PlanDtos.PlanRevisionSummary> slice =
                planQueryPort.listRevisions(planId, page, size);
        return new PlanDtos.PlanRevisionSummaryPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }

    public PlanDtos.PlanRevisionDetailResponse getRevision(UUID planId, int revisionNumber) {
        if (revisionNumber < 1) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT, "revisionNumber must be >= 1.");
        }
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        PlanDtos.PlanRevisionDetailResponse revision =
                planQueryPort
                        .findRevisionDetail(planId, revisionNumber)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Plan "
                                                        + planId
                                                        + " revision "
                                                        + revisionNumber
                                                        + " was not found."));
        actor.requireCorridorScope(revision.corridorCode());
        return revision;
    }
}
