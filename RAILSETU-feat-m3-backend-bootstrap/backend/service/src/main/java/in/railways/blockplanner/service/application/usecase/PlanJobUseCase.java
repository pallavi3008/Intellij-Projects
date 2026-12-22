package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class PlanJobUseCase {

    private static final String PLAN_JOBS_PATH = "/api/v1/plan-jobs";
    private static final Set<ApiEnums.PlanJobStatus> TERMINAL_STATUSES =
            EnumSet.of(
                    ApiEnums.PlanJobStatus.OPTIMAL,
                    ApiEnums.PlanJobStatus.FEASIBLE,
                    ApiEnums.PlanJobStatus.INFEASIBLE,
                    ApiEnums.PlanJobStatus.MODEL_INVALID,
                    ApiEnums.PlanJobStatus.UNKNOWN,
                    ApiEnums.PlanJobStatus.CANCELLED,
                    ApiEnums.PlanJobStatus.FAILED);

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.SnapshotPort snapshotPort;
    private final ApplicationPorts.PlanJobPort planJobPort;
    private final ApplicationPorts.AuditEventPort auditEventPort;
    private final ShortTransactionExecutor txExecutor;
    private final IdempotencyService idempotencyService;

    public PlanJobUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.SnapshotPort snapshotPort,
            ApplicationPorts.PlanJobPort planJobPort,
            ApplicationPorts.AuditEventPort auditEventPort,
            ShortTransactionExecutor txExecutor,
            IdempotencyService idempotencyService) {
        this.actorContextPort = actorContextPort;
        this.snapshotPort = snapshotPort;
        this.planJobPort = planJobPort;
        this.auditEventPort = auditEventPort;
        this.txExecutor = txExecutor;
        this.idempotencyService = idempotencyService;
    }

    public IdempotencyService.ExecutionResult<PlanJobDtos.PlanJobResponse> createPlanJob(
            @Nullable String idempotencyKey, PlanJobDtos.PlanJobCreateRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("CORRIDOR_PLANNER", "DEPT_PLANNER");

        SnapshotDtos.PlanningSnapshotDetailResponse snapshot =
                snapshotPort
                        .findSnapshot(request.snapshotId())
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Planning snapshot "
                                                        + request.snapshotId()
                                                        + " was not found."));
        actor.requireCorridorScope(snapshot.corridorCode());

        // Never executes CP-SAT inside the HTTP thread; queues durable job for solve-worker.
        return idempotencyService.executeRequired(
                "POST",
                PLAN_JOBS_PATH,
                idempotencyKey,
                request,
                202,
                ignored -> null,
                PlanJobDtos.PlanJobResponse.class,
                () -> {
                    PlanJobDtos.PlanJobResponse created =
                            planJobPort.queuePlanJob(
                                    request, snapshot.corridorCode(), actor.subjectHash());
                    auditEventPort.record(
                            "PLAN_JOB_QUEUED",
                            actor.subjectHash(),
                            created.jobId().toString(),
                            "Queued plan job for snapshot " + snapshot.snapshotId());
                    return created;
                });
    }

    public PlanJobDtos.PlanJobResponse getPlanJob(UUID jobId) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        PlanJobDtos.PlanJobResponse job =
                planJobPort
                        .findPlanJob(jobId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Plan job " + jobId + " was not found."));
        actor.requireCorridorScope(job.corridorCode());
        return job;
    }

    public PlanJobDtos.PlanJobResponse cancelPlanJob(UUID jobId) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("CORRIDOR_PLANNER", "DEPT_PLANNER");

        return txExecutor.execute(
                () -> {
                    PlanJobDtos.PlanJobResponse existing =
                            planJobPort
                                    .findPlanJob(jobId)
                                    .orElseThrow(
                                            () ->
                                                    new ApiException(
                                                            ApiErrorCode.RESOURCE_NOT_FOUND,
                                                            "Plan job "
                                                                    + jobId
                                                                    + " was not found."));
                    actor.requireCorridorScope(existing.corridorCode());
                    if (existing.status() == ApiEnums.PlanJobStatus.CANCELLED
                            || existing.cancelRequested()) {
                        return existing;
                    }
                    if (TERMINAL_STATUSES.contains(existing.status())) {
                        throw new ApiException(
                                ApiErrorCode.STALE_REVISION,
                                "Plan job "
                                        + jobId
                                        + " has already reached terminal status "
                                        + existing.status()
                                        + ".");
                    }
                    PlanJobDtos.PlanJobResponse updated =
                            planJobPort.requestCancellation(jobId, actor.subjectHash());
                    auditEventPort.record(
                            "PLAN_JOB_CANCEL_REQUESTED",
                            actor.subjectHash(),
                            jobId.toString(),
                            "Requested cooperative cancellation for plan job " + jobId);
                    return updated;
                });
    }
}
