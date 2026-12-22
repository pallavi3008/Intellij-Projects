package in.railways.blockplanner.service.outbox;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.HandoffDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.configuration.BlockPlannerProperties;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class HandoffUseCase {

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.ReviewPort reviewPort;
    private final ApplicationPorts.AuditEventPort auditEventPort;
    private final BlockPlannerProperties.HandoffProperties handoffProperties;
    private final IdempotencyService idempotencyService;

    public HandoffUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.ReviewPort reviewPort,
            ApplicationPorts.AuditEventPort auditEventPort,
            BlockPlannerProperties.HandoffProperties handoffProperties,
            IdempotencyService idempotencyService) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.reviewPort = reviewPort;
        this.auditEventPort = auditEventPort;
        this.handoffProperties = handoffProperties;
        this.idempotencyService = idempotencyService;
    }

    public HandoffDtos.HandoffResponse requestHandoff(
            UUID planId, @Nullable String idempotencyKey, HandoffDtos.HandoffRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("APPROVER", "CORRIDOR_PLANNER");

        if (!handoffProperties.enabled()
                || handoffProperties.signedAuthorizationRef() == null
                || handoffProperties.signedAuthorizationRef().isBlank()) {
            auditEventPort.record(
                    "HANDOFF_BLOCKED_DISABLED",
                    actor.subjectHash(),
                    request.revisionId().toString(),
                    "Blocked handoff attempt while external handoff is disabled.");
            throw new ApiException(
                    ApiErrorCode.HANDOFF_DISABLED,
                    "External handoff is disabled by deployment safety configuration; download the review packet via /exports/{format}.");
        }

        String path = "/api/v1/plans/" + planId + "/handoffs";
        return idempotencyService
                .executeRequired(
                        "POST",
                        path,
                        idempotencyKey,
                        request,
                        202,
                        ignored -> null,
                        HandoffDtos.HandoffResponse.class,
                        () -> {
                            ApplicationPorts.ReviewTargetContext target =
                                    reviewPort
                                            .findReviewTarget(planId, request.revisionId())
                                            .orElseThrow(
                                                    () ->
                                                            new ApiException(
                                                                    ApiErrorCode.RESOURCE_NOT_FOUND,
                                                                    "Plan "
                                                                            + planId
                                                                            + " revision "
                                                                            + request.revisionId()
                                                                            + " was not found."));
                            actor.requireCorridorScope(target.corridorCode());
                            if (target.currentReviewStatus() != ApiEnums.ReviewStatus.APPROVED) {
                                throw new ApiException(
                                        ApiErrorCode.APPROVAL_REQUIRED,
                                        "Revision must be APPROVED before downstream handoff.");
                            }
                            if (target.validationStatus() != ApiEnums.ValidationStatus.PASSED) {
                                throw new ApiException(
                                        ApiErrorCode.VALIDATION_FAILED,
                                        "Revision validation status must be PASSED before handoff.");
                            }
                            UUID outboxId = UUID.randomUUID();
                            auditEventPort.record(
                                    "HANDOFF_QUEUED",
                                    actor.subjectHash(),
                                    outboxId.toString(),
                                    "Queued handoff to " + request.targetSystem());
                            return new HandoffDtos.HandoffResponse(
                                    runtimeModePort.currentMode(),
                                    outboxId,
                                    planId,
                                    request.revisionId(),
                                    request.targetSystem(),
                                    "QUEUED",
                                    Instant.now());
                        })
                .body();
    }
}
