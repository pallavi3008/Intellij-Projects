package in.railways.blockplanner.service.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.review.ReviewPlanUseCase;
import in.railways.blockplanner.service.application.review.SeparationOfDutiesGuard;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.CorridorUseCase;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.ImportJobUseCase;
import in.railways.blockplanner.service.application.usecase.PlanJobUseCase;
import in.railways.blockplanner.service.application.usecase.PlanQueryUseCase;
import in.railways.blockplanner.service.application.usecase.PolicyUseCase;
import in.railways.blockplanner.service.application.usecase.ShortTransactionExecutor;
import in.railways.blockplanner.service.application.usecase.SnapshotUseCase;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import in.railways.blockplanner.service.configuration.DevReferencePortConfiguration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WaveAUseCasesTest {

    private final DevReferencePortConfiguration devPorts = new DevReferencePortConfiguration();
    private final CanonicalJsonSerializer mapper = new CanonicalJsonSerializer();
    private final ShortTransactionExecutor txExecutor = new ShortTransactionExecutor(null);
    private final ApplicationPorts.AuditEventPort noopAudit =
            (eventType, actorSubjectHash, resourceId, summary) -> {};
    private final ApplicationPorts.ActorContextPort defaultActor =
            () ->
                    new ApplicationPorts.ActorPrincipal(
                            "sub_dev_reference_actor",
                            Set.of("DATA_STEWARD", "CORRIDOR_PLANNER", "APPROVER", "AUDITOR"),
                            Set.of("DIV-REF"),
                            Set.of("CORR-REF-W1"),
                            Set.of(
                                    ApiEnums.Department.ENGINEERING,
                                    ApiEnums.Department.ST,
                                    ApiEnums.Department.TRD));

    @Test
    void policyUseCaseExcludesReferencePoliciesInProductionMode() {
        ApplicationPorts.PolicyQueryPort policyPort = devPorts.devPolicyQueryPort();
        PolicyUseCase prodUseCase =
                new PolicyUseCase(
                        defaultActor, () -> ApiEnums.OperationalMode.PRODUCTION, policyPort);

        PolicyDtos.PolicyPage page = prodUseCase.listPolicies("CORR-REF-W1", null, false, 0, 20);
        assertThat(page.mode()).isEqualTo(ApiEnums.OperationalMode.PRODUCTION);
        assertThat(page.items()).isEmpty();
    }

    @Test
    void corridorUseCaseEnforcesPaginationBoundsAndCorridorScope() {
        CorridorUseCase useCase =
                new CorridorUseCase(
                        defaultActor,
                        devPorts.nonProdRuntimeModePort(),
                        devPorts.devCorridorQueryPort());

        assertThat(useCase.listCorridors(null, "CORR-REF-W1", 0, 20).items()).hasSize(1);
        assertThatThrownBy(() -> useCase.listCorridors(null, "CORR-OTHER", 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.ROLE_NOT_ALLOWED);
        assertThatThrownBy(() -> useCase.listCorridors(null, null, -1, 20))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.INVALID_INPUT);
    }

    @Test
    void importJobUseCaseReplaysIdenticalIdempotencyKeyAndRejectsConflicts() {
        IdempotencyService idempotencyService =
                new IdempotencyService(devPorts.devIdempotencyPort(), txExecutor, mapper);
        ImportJobUseCase useCase =
                new ImportJobUseCase(
                        defaultActor,
                        devPorts.nonProdRuntimeModePort(),
                        devPorts.devImportJobPort(),
                        noopAudit,
                        idempotencyService);

        ImportDtos.ImportJobCreateRequest req1 =
                new ImportDtos.ImportJobCreateRequest(
                        ApiEnums.SourceSystem.TMS, "CORR-REF-W1", null);
        ImportDtos.ImportJobResponse first = useCase.createImportJob("key-imp-1", req1).body();
        ImportDtos.ImportJobResponse replay = useCase.createImportJob("key-imp-1", req1).body();
        assertThat(replay.jobId()).isEqualTo(first.jobId());

        ImportDtos.ImportJobCreateRequest req2 =
                new ImportDtos.ImportJobCreateRequest(
                        ApiEnums.SourceSystem.COA, "CORR-REF-W1", null);
        assertThatThrownBy(() -> useCase.createImportJob("key-imp-1", req2))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.IDEMPOTENCY_CONFLICT);
    }

    @Test
    void snapshotAndPlanJobUseCasesEnforcePolicyFreshnessAndAsyncCancellation() {
        IdempotencyService idempotencyService =
                new IdempotencyService(devPorts.devIdempotencyPort(), txExecutor, mapper);
        ApplicationPorts.SnapshotPort snapshotPort = devPorts.devSnapshotPort();
        SnapshotUseCase snapshotUseCase =
                new SnapshotUseCase(
                        defaultActor,
                        devPorts.nonProdRuntimeModePort(),
                        devPorts.devPolicyQueryPort(),
                        devPorts.devImportJobPort(),
                        snapshotPort,
                        noopAudit,
                        idempotencyService,
                        mapper);

        SnapshotDtos.PlanningSnapshotCreateRequest snapReq =
                new SnapshotDtos.PlanningSnapshotCreateRequest(
                        "CORR-REF-W1",
                        ApiEnums.PlanningHorizon.WEEKLY,
                        Instant.parse("2026-12-08T18:30:00Z"),
                        Instant.parse("2026-12-15T18:30:00Z"),
                        "Asia/Kolkata",
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        false);
        IdempotencyService.ExecutionResult<SnapshotDtos.PlanningSnapshotDetailResponse> snapRes =
                snapshotUseCase.createSnapshot("key-snap-1", snapReq);
        assertThat(snapRes.httpStatus()).isEqualTo(201);
        assertThat(snapRes.etag()).startsWith("\"sha256:");

        SnapshotUseCase prodSnapshotUseCase =
                new SnapshotUseCase(
                        defaultActor,
                        () -> ApiEnums.OperationalMode.PRODUCTION,
                        devPorts.devPolicyQueryPort(),
                        devPorts.devImportJobPort(),
                        snapshotPort,
                        noopAudit,
                        idempotencyService,
                        mapper);
        assertThatThrownBy(() -> prodSnapshotUseCase.createSnapshot("key-snap-prod", snapReq))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.POLICY_UNAPPROVED);

        PlanJobUseCase planJobUseCase =
                new PlanJobUseCase(
                        defaultActor,
                        snapshotPort,
                        devPorts.devPlanJobPort(),
                        noopAudit,
                        txExecutor,
                        idempotencyService);
        PlanJobDtos.PlanJobResponse job =
                planJobUseCase
                        .createPlanJob(
                                "key-job-1",
                                new PlanJobDtos.PlanJobCreateRequest(
                                        snapRes.body().snapshotId(), 60, null, null, null))
                        .body();
        assertThat(job.status()).isEqualTo(ApiEnums.PlanJobStatus.QUEUED);
        assertThat(job.cancelRequested()).isFalse();

        PlanJobDtos.PlanJobResponse cancelled = planJobUseCase.cancelPlanJob(job.jobId());
        assertThat(cancelled.cancelRequested()).isTrue();
    }

    @Test
    void reviewUseCaseEnforcesSeparationOfDutiesAndValidationPassed() {
        UUID planId = UUID.randomUUID();
        UUID revisionId = UUID.randomUUID();
        IdempotencyService idempotencyService =
                new IdempotencyService(devPorts.devIdempotencyPort(), txExecutor, mapper);
        SeparationOfDutiesGuard sodGuard = new SeparationOfDutiesGuard(noopAudit);

        ApplicationPorts.ActorPrincipal approverA =
                new ApplicationPorts.ActorPrincipal(
                        "sub_approver_a",
                        Set.of("APPROVER"),
                        Set.of("DIV-REF"),
                        Set.of("CORR-REF-W1"),
                        Set.of(ApiEnums.Department.ENGINEERING));

        ApplicationPorts.ReviewTargetContext selfOwnedPassedTarget =
                new ApplicationPorts.ReviewTargetContext(
                        planId,
                        revisionId,
                        "CORR-REF-W1",
                        "sub_approver_a",
                        ApiEnums.ValidationStatus.PASSED,
                        true,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.FreshnessStatus.FRESH);

        ReviewPlanUseCase selfApprovalUseCase =
                new ReviewPlanUseCase(
                        () -> approverA,
                        devPorts.nonProdRuntimeModePort(),
                        stubReviewPort(selfOwnedPassedTarget),
                        devPorts.devPolicyQueryPort(),
                        noopAudit,
                        sodGuard,
                        idempotencyService);

        ReviewDtos.ReviewSubmitRequest approveRequest =
                new ReviewDtos.ReviewSubmitRequest(
                        revisionId,
                        ApiEnums.ReviewDecision.APPROVE,
                        "Approved after reviewing.");
        assertThatThrownBy(() -> selfApprovalUseCase.submitReview(planId, null, approveRequest))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.SEPARATION_OF_DUTIES_VIOLATION);

        ApplicationPorts.ReviewTargetContext failedValidationTarget =
                new ApplicationPorts.ReviewTargetContext(
                        planId,
                        revisionId,
                        "CORR-REF-W1",
                        "sub_creator_b",
                        ApiEnums.ValidationStatus.FAILED,
                        true,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.FreshnessStatus.FRESH);
        ReviewPlanUseCase failedValidationUseCase =
                new ReviewPlanUseCase(
                        () -> approverA,
                        devPorts.nonProdRuntimeModePort(),
                        stubReviewPort(failedValidationTarget),
                        devPorts.devPolicyQueryPort(),
                        noopAudit,
                        sodGuard,
                        idempotencyService);
        assertThatThrownBy(() -> failedValidationUseCase.submitReview(planId, null, approveRequest))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.VALIDATION_FAILED);

        ApplicationPorts.ReviewTargetContext validTarget =
                new ApplicationPorts.ReviewTargetContext(
                        planId,
                        revisionId,
                        "CORR-REF-W1",
                        "sub_creator_b",
                        ApiEnums.ValidationStatus.PASSED,
                        true,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.FreshnessStatus.FRESH);
        ReviewPlanUseCase validUseCase =
                new ReviewPlanUseCase(
                        () -> approverA,
                        devPorts.nonProdRuntimeModePort(),
                        stubReviewPort(validTarget),
                        devPorts.devPolicyQueryPort(),
                        noopAudit,
                        sodGuard,
                        idempotencyService);
        ReviewDtos.ReviewEventResponse event =
                validUseCase.submitReview(planId, null, approveRequest);
        assertThat(event.resultingReviewStatus()).isEqualTo(ApiEnums.ReviewStatus.APPROVED);
        assertThat(event.reviewerSubjectHash()).isEqualTo("sub_approver_a");
    }

    @Test
    void planQueryUseCaseRejectsInvalidRevisionNumbers() {
        PlanQueryUseCase useCase =
                new PlanQueryUseCase(
                        defaultActor,
                        devPorts.nonProdRuntimeModePort(),
                        devPorts.devPlanQueryPort());

        assertThatThrownBy(() -> useCase.getRevision(UUID.randomUUID(), 0))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).errorCode())
                .isEqualTo(ApiErrorCode.INVALID_INPUT);
    }

    private static ApplicationPorts.ReviewPort stubReviewPort(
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
                return new ReviewDtos.ReviewEventResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        UUID.randomUUID(),
                        planId,
                        request.revisionId(),
                        request.decision(),
                        resultingStatus,
                        reviewerSubjectHash,
                        Instant.now());
            }
        };
    }
}
