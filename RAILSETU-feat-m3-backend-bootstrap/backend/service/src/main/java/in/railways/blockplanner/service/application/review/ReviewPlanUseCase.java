package in.railways.blockplanner.service.application.review;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class ReviewPlanUseCase {

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.ReviewPort reviewPort;
    private final ApplicationPorts.PolicyQueryPort policyQueryPort;
    private final ApplicationPorts.AuditEventPort auditEventPort;
    private final SeparationOfDutiesGuard separationOfDutiesGuard;
    private final IdempotencyService idempotencyService;

    public ReviewPlanUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.ReviewPort reviewPort,
            ApplicationPorts.PolicyQueryPort policyQueryPort,
            ApplicationPorts.AuditEventPort auditEventPort,
            SeparationOfDutiesGuard separationOfDutiesGuard,
            IdempotencyService idempotencyService) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.reviewPort = reviewPort;
        this.policyQueryPort = policyQueryPort;
        this.auditEventPort = auditEventPort;
        this.separationOfDutiesGuard = separationOfDutiesGuard;
        this.idempotencyService = idempotencyService;
    }

    public ReviewDtos.ReviewEventResponse submitReview(
            UUID planId,
            @Nullable String idempotencyKey,
            ReviewDtos.ReviewSubmitRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        if (request.decision() == ApiEnums.ReviewDecision.APPROVE) {
            actor.requireAnyRole("APPROVER");
        } else {
            actor.requireAnyRole("APPROVER", "SAFETY_REVIEWER");
        }

        String requestPath = "/api/v1/plans/" + planId + "/reviews";
        return idempotencyService
                .executeOptional(
                        "POST",
                        requestPath,
                        idempotencyKey,
                        request,
                        201,
                        ignored -> null,
                        ReviewDtos.ReviewEventResponse.class,
                        () -> executeReview(planId, request, actor))
                .body();
    }

    private ReviewDtos.ReviewEventResponse executeReview(
            UUID planId,
            ReviewDtos.ReviewSubmitRequest request,
            ApplicationPorts.ActorPrincipal actor) {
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

        separationOfDutiesGuard.verifyApprovalAllowed(
                target.revisionId(),
                request.decision(),
                actor.subjectHash(),
                target.revisionCreatorSubjectHash());

        if (request.decision() == ApiEnums.ReviewDecision.APPROVE) {
            if (target.validationStatus() != ApiEnums.ValidationStatus.PASSED
                    || !target.validationCurrent()) {
                throw new ApiException(
                        ApiErrorCode.VALIDATION_FAILED,
                        "Revision cannot be approved because independent validation is missing, stale, or status is "
                                + target.validationStatus()
                                + ".");
            }
            if (target.snapshotFreshnessStatus() != ApiEnums.FreshnessStatus.FRESH) {
                throw new ApiException(
                        ApiErrorCode.STALE_SOURCE,
                        "Revision cannot be approved because snapshot source freshness is "
                                + target.snapshotFreshnessStatus()
                                + ".");
            }
            PolicyDtos.PolicySummary policy =
                    policyQueryPort
                            .findPolicy(target.policyId(), target.policyVersion())
                            .orElseThrow(
                                    () ->
                                            new ApiException(
                                                    ApiErrorCode.POLICY_UNAPPROVED,
                                                    "Policy "
                                                            + target.policyId()
                                                            + " version "
                                                            + target.policyVersion()
                                                            + " could not be verified."));
            if (runtimeModePort.isProduction()
                    && policy.tier() != ApiEnums.PolicyTier.APPROVED) {
                throw new ApiException(
                        ApiErrorCode.POLICY_UNAPPROVED,
                        "Unapproved policy " + policy.policyId() + " cannot be approved in prod.");
            }
            Instant now = Instant.now();
            if (now.isBefore(policy.effectiveFromUtc()) || now.isAfter(policy.effectiveToUtc())) {
                throw new ApiException(
                        ApiErrorCode.POLICY_EXPIRED,
                        "Policy " + policy.policyId() + " has expired.");
            }
        }

        ApiEnums.ReviewStatus resultingStatus =
                switch (request.decision()) {
                    case APPROVE -> ApiEnums.ReviewStatus.APPROVED;
                    case REJECT -> ApiEnums.ReviewStatus.REJECTED;
                    case REQUEST_REVISION -> ApiEnums.ReviewStatus.REVISION_REQUESTED;
                };

        ReviewDtos.ReviewEventResponse event =
                reviewPort.recordReviewDecision(
                        planId, request, resultingStatus, actor.subjectHash());
        auditEventPort.record(
                "PLAN_REVIEW_" + request.decision().name(),
                actor.subjectHash(),
                target.revisionId().toString(),
                "Recorded " + request.decision() + " on plan " + planId);
        return event;
    }
}
