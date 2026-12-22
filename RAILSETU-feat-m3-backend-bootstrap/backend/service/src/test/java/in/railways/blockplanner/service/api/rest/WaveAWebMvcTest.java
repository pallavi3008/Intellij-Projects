package in.railways.blockplanner.service.api.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.CorridorDtos;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.review.ReviewPlanUseCase;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.CorridorUseCase;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.ImportJobUseCase;
import in.railways.blockplanner.service.application.usecase.PlanJobUseCase;
import in.railways.blockplanner.service.application.usecase.PlanQueryUseCase;
import in.railways.blockplanner.service.application.usecase.PolicyUseCase;
import in.railways.blockplanner.service.application.usecase.SnapshotUseCase;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import in.railways.blockplanner.service.observability.CorrelationIdFilter;
import in.railways.blockplanner.service.security.ApiSecurityErrorHandlers;
import in.railways.blockplanner.service.security.DevAuthConfig;
import in.railways.blockplanner.service.security.SecurityConfiguration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;

@WebMvcTest(
        controllers = {
            CorridorController.class,
            PolicyController.class,
            ImportController.class,
            SnapshotController.class,
            PlanJobController.class,
            PlanController.class,
            ReviewController.class
        })
@Import({
    GlobalExceptionHandler.class,
    CorrelationIdFilter.class,
    CanonicalJsonSerializer.class,
    SecurityConfiguration.class,
    ApiSecurityErrorHandlers.class,
    DevAuthConfig.class
})
class WaveAWebMvcTest {

    private static final String DEV_BEARER =
            "Bearer dev-ref.ref-user~DATA_STEWARD+CORRIDOR_PLANNER+APPROVER+AUDITOR~DIV-REF~CORR-REF-W1~ENGINEERING+ST+TRD";

    @Autowired private MockMvc mockMvc;

    private RestTestClient restClient;

    @MockitoBean private ApplicationPorts.RuntimeModePort runtimeModePort;
    @MockitoBean private CorridorUseCase corridorUseCase;
    @MockitoBean private PolicyUseCase policyUseCase;
    @MockitoBean private ImportJobUseCase importJobUseCase;
    @MockitoBean private SnapshotUseCase snapshotUseCase;
    @MockitoBean private PlanJobUseCase planJobUseCase;
    @MockitoBean private PlanQueryUseCase planQueryUseCase;
    @MockitoBean private ReviewPlanUseCase reviewPlanUseCase;

    @BeforeEach
    void setUp() {
        when(runtimeModePort.currentMode()).thenReturn(ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE);
        restClient = RestTestClient.bindTo(mockMvc).build();
    }

    @Test
    void corridorsAndPoliciesEndpointsReturnSnakeCasePagesAndModeHeader() {
        when(corridorUseCase.listCorridors(null, "CORR-REF-W1", 0, 20))
                .thenReturn(
                        new CorridorDtos.CorridorPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                1,
                                1,
                                List.of()));
        when(policyUseCase.listPolicies("CORR-REF-W1", null, false, 0, 20))
                .thenReturn(
                        new PolicyDtos.PolicyPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                1,
                                1,
                                List.of()));

        restClient
                .get()
                .uri("/api/v1/corridors?corridor_code=CORR-REF-W1")
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .valueEquals("X-BlockPlanner-Mode", "NON_PRODUCTION_REFERENCE")
                .expectHeader()
                .exists("X-Correlation-Id")
                .expectBody()
                .jsonPath("$.total_elements")
                .isEqualTo(1);

        restClient
                .get()
                .uri("/api/v1/policies?corridor_code=CORR-REF-W1")
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.mode")
                .isEqualTo("NON_PRODUCTION_REFERENCE");
    }

    @Test
    void importEndpointsSupportAsyncCreationPollingQuarantineAndMappingResolution() {
        UUID jobId = UUID.randomUUID();
        ImportDtos.ImportJobResponse queued =
                new ImportDtos.ImportJobResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        jobId,
                        ApiEnums.SourceSystem.TMS,
                        "CORR-REF-W1",
                        ApiEnums.ImportJobStatus.QUEUED,
                        null,
                        0,
                        0,
                        0,
                        null,
                        Instant.parse("2026-12-08T09:30:00Z"),
                        null);

        when(importJobUseCase.createImportJob(eq("key-1"), any()))
                .thenReturn(new IdempotencyService.ExecutionResult<>(202, null, queued));
        when(importJobUseCase.getImportJob(jobId)).thenReturn(queued);
        when(importJobUseCase.listQuarantine(jobId, ApiEnums.QuarantineResolutionStatus.OPEN, 0, 20))
                .thenReturn(
                        new ImportDtos.QuarantinedRecordPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                0,
                                0,
                                List.of()));
        when(importJobUseCase.resolveMapping(any(), any()))
                .thenReturn(
                        new ImportDtos.MappingResolveResponse(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                UUID.randomUUID(),
                                ApiEnums.SourceSystem.TMS,
                                "CORR-REF-W1",
                                "EXT-SEC-REF-99",
                                ApiEnums.CanonicalEntityType.CORRIDOR_SECTION,
                                "SEC-REF-01",
                                Instant.parse("2026-12-01T00:00:00Z"),
                                null,
                                Instant.parse("2026-12-08T09:32:00Z")));

        restClient
                .post()
                .uri("/api/v1/import-jobs")
                .header("Authorization", DEV_BEARER)
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"source_system\":\"TMS\",\"corridor_code\":\"CORR-REF-W1\"}")
                .exchange()
                .expectStatus()
                .isAccepted()
                .expectHeader()
                .valueEquals("Retry-After", "5")
                .expectBody()
                .jsonPath("$.job_id")
                .isEqualTo(jobId.toString());

        restClient
                .get()
                .uri("/api/v1/import-jobs/{jobId}", jobId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .valueEquals("Retry-After", "5");

        restClient
                .get()
                .uri("/api/v1/import-jobs/{jobId}/quarantine?resolution_status=OPEN", jobId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.total_elements")
                .isEqualTo(0);

        restClient
                .post()
                .uri("/api/v1/mappings/resolve")
                .header("Authorization", DEV_BEARER)
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                        """
                        {
                          "source_system": "TMS",
                          "corridor_code": "CORR-REF-W1",
                          "external_id": "EXT-SEC-REF-99",
                          "canonical_entity_type": "CORRIDOR_SECTION",
                          "canonical_id": "SEC-REF-01",
                          "effective_from_utc": "2026-12-01T00:00:00Z",
                          "rationale": "Map reference external section"
                        }
                        """)
                .exchange()
                .expectStatus()
                .isOk()
                .expectBody()
                .jsonPath("$.canonical_id")
                .isEqualTo("SEC-REF-01");
    }

    @Test
    void snapshotAndPlanEndpointsReturnEtagAndSupportIfNoneMatch304() {
        UUID snapshotId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID revisionId = UUID.randomUUID();
        String hash = "sha256:abc123";
        String etag = "\"" + hash + "\"";

        SnapshotDtos.PlanningSnapshotDetailResponse snapshot =
                new SnapshotDtos.PlanningSnapshotDetailResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        snapshotId,
                        null,
                        false,
                        "CORR-REF-W1",
                        ApiEnums.PlanningHorizon.WEEKLY,
                        Instant.parse("2026-12-08T18:30:00Z"),
                        Instant.parse("2026-12-15T18:30:00Z"),
                        "Asia/Kolkata",
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.PolicyTier.REFERENCE_UNAPPROVED,
                        hash,
                        ApiEnums.FreshnessStatus.FRESH,
                        10,
                        0,
                        List.of(),
                        Instant.parse("2026-12-08T09:35:00Z"));
        when(snapshotUseCase.createSnapshot(eq("snap-key"), any()))
                .thenReturn(new IdempotencyService.ExecutionResult<>(201, etag, snapshot));
        when(snapshotUseCase.listSnapshots(null, null, null, null, 0, 20))
                .thenReturn(
                        new SnapshotDtos.PlanningSnapshotPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                1,
                                1,
                                List.of(snapshot)));
        when(snapshotUseCase.getSnapshot(snapshotId)).thenReturn(snapshot);

        restClient
                .post()
                .uri("/api/v1/planning-snapshots")
                .header("Authorization", DEV_BEARER)
                .header("Idempotency-Key", "snap-key")
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                        """
                        {
                          "corridor_code": "CORR-REF-W1",
                          "horizon": "WEEKLY",
                          "window_start_utc": "2026-12-08T18:30:00Z",
                          "window_end_utc": "2026-12-15T18:30:00Z",
                          "source_timezone": "Asia/Kolkata",
                          "policy_id": "POL-REF-CORR-W1",
                          "policy_version": "1.0.0-ref"
                        }
                        """)
                .exchange()
                .expectStatus()
                .isCreated()
                .expectHeader()
                .valueEquals("ETag", etag);

        restClient
                .get()
                .uri("/api/v1/planning-snapshots")
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk();

        restClient
                .get()
                .uri("/api/v1/planning-snapshots/{id}", snapshotId)
                .header("Authorization", DEV_BEARER)
                .header("If-None-Match", etag)
                .exchange()
                .expectStatus()
                .isNotModified();

        PlanDtos.PlanSummaryResponse planSummary =
                new PlanDtos.PlanSummaryResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        planId,
                        "CORR-REF-W1",
                        ApiEnums.PlanningHorizon.WEEKLY,
                        snapshotId,
                        revisionId,
                        1,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        ApiEnums.ValidationStatus.PASSED,
                        Instant.parse("2026-12-08T09:36:45Z"));
        PlanDtos.PlanRevisionDetailResponse revisionDetail =
                new PlanDtos.PlanRevisionDetailResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        planId,
                        revisionId,
                        1,
                        null,
                        snapshotId,
                        "CORR-REF-W1",
                        "Asia/Kolkata",
                        ApiEnums.RevisionOrigin.SOLVER,
                        ApiEnums.SolverStatus.FEASIBLE,
                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                        hash,
                        "sub_ref_planner",
                        Instant.parse("2026-12-08T09:36:45Z"),
                        List.of(),
                        List.of(),
                        new PlanDtos.ValidationReport(
                                UUID.randomUUID(),
                                ApiEnums.ValidationStatus.PASSED,
                                "POL-REF-CORR-W1",
                                "1.0.0-ref",
                                "1.0.0-SNAPSHOT",
                                Instant.parse("2026-12-08T09:36:44Z"),
                                List.of()),
                        new PlanDtos.BaselineComparisonSummary(
                                false, "Baseline Unavailable", null, null));

        when(planQueryUseCase.listPlans(null, null, null, 0, 20))
                .thenReturn(
                        new PlanDtos.PlanPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                1,
                                1,
                                List.of(planSummary)));
        when(planQueryUseCase.getPlan(planId, null)).thenReturn(planSummary);
        when(planQueryUseCase.listRevisions(planId, 0, 20))
                .thenReturn(
                        new PlanDtos.PlanRevisionSummaryPage(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                0,
                                20,
                                1,
                                1,
                                List.of()));
        when(planQueryUseCase.getRevision(planId, 1)).thenReturn(revisionDetail);

        restClient
                .get()
                .uri("/api/v1/plans")
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk();
        restClient
                .get()
                .uri("/api/v1/plans/{planId}", planId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk();
        restClient
                .get()
                .uri("/api/v1/plans/{planId}/revisions", planId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk();
        restClient
                .get()
                .uri("/api/v1/plans/{planId}/revisions/1", planId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .valueEquals("ETag", etag)
                .expectBody()
                .jsonPath("$.baseline_comparison.label")
                .isEqualTo("Baseline Unavailable");
    }

    @Test
    void planJobReviewAndRfc9457ErrorHandlingWorkEndToEnd() {
        UUID snapshotId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID revisionId = UUID.randomUUID();

        PlanJobDtos.PlanJobResponse queuedJob =
                new PlanJobDtos.PlanJobResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        jobId,
                        snapshotId,
                        "CORR-REF-W1",
                        ApiEnums.PlanJobStatus.QUEUED,
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        Instant.parse("2026-12-08T09:36:00Z"),
                        null,
                        null);
        PlanJobDtos.PlanJobResponse cancelledJob =
                new PlanJobDtos.PlanJobResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        jobId,
                        snapshotId,
                        "CORR-REF-W1",
                        ApiEnums.PlanJobStatus.QUEUED,
                        null,
                        null,
                        null,
                        null,
                        null,
                        true,
                        Instant.parse("2026-12-08T09:36:00Z"),
                        null,
                        null);

        when(planJobUseCase.createPlanJob(eq("pj-1"), any()))
                .thenReturn(new IdempotencyService.ExecutionResult<>(202, null, queuedJob));
        when(planJobUseCase.getPlanJob(jobId)).thenReturn(queuedJob);
        when(planJobUseCase.cancelPlanJob(jobId)).thenReturn(cancelledJob);

        restClient
                .post()
                .uri("/api/v1/plan-jobs")
                .header("Authorization", DEV_BEARER)
                .header("Idempotency-Key", "pj-1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"snapshot_id\":\"" + snapshotId + "\",\"solve_budget_seconds\":60}")
                .exchange()
                .expectStatus()
                .isAccepted()
                .expectHeader()
                .valueEquals("Retry-After", "5");

        restClient
                .get()
                .uri("/api/v1/plan-jobs/{jobId}", jobId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isOk()
                .expectHeader()
                .valueEquals("Retry-After", "5");

        restClient
                .post()
                .uri("/api/v1/plan-jobs/{jobId}/cancel", jobId)
                .header("Authorization", DEV_BEARER)
                .exchange()
                .expectStatus()
                .isAccepted()
                .expectBody()
                .jsonPath("$.cancel_requested")
                .isEqualTo(true);

        // Invalid bean validation payload returns RFC 9457 ProblemDetail with INVALID_INPUT.
        restClient
                .post()
                .uri("/api/v1/import-jobs")
                .header("Authorization", DEV_BEARER)
                .header("Idempotency-Key", "bad-1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"source_system\":\"TMS\",\"corridor_code\":\"bad\"}")
                .exchange()
                .expectStatus()
                .isBadRequest()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("INVALID_INPUT")
                .jsonPath("$.field_errors[0].field")
                .isEqualTo("corridor_code");

        // Separation of duties failure maps cleanly to 403 SEPARATION_OF_DUTIES_VIOLATION.
        when(reviewPlanUseCase.submitReview(eq(planId), any(), any()))
                .thenThrow(
                        new ApiException(
                                ApiErrorCode.SEPARATION_OF_DUTIES_VIOLATION,
                                "Self-approval forbidden."));

        restClient
                .post()
                .uri("/api/v1/plans/{planId}/reviews", planId)
                .header("Authorization", DEV_BEARER)
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                        "{\"revision_id\":\""
                                + revisionId
                                + "\",\"decision\":\"APPROVE\",\"rationale\":\"Attempt self approve\"}")
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("SEPARATION_OF_DUTIES_VIOLATION");

        // Valid review returns 201 Created.
        when(reviewPlanUseCase.submitReview(eq(planId), any(), any()))
                .thenReturn(
                        new ReviewDtos.ReviewEventResponse(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                UUID.randomUUID(),
                                planId,
                                revisionId,
                                ApiEnums.ReviewDecision.APPROVE,
                                ApiEnums.ReviewStatus.APPROVED,
                                "sub_approver",
                                Instant.parse("2026-12-08T09:40:00Z")));

        restClient
                .post()
                .uri("/api/v1/plans/{planId}/reviews", planId)
                .header("Authorization", DEV_BEARER)
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                        "{\"revision_id\":\""
                                + revisionId
                                + "\",\"decision\":\"APPROVE\",\"rationale\":\"Approved after validation\"}")
                .exchange()
                .expectStatus()
                .isCreated()
                .expectBody()
                .jsonPath("$.resulting_review_status")
                .isEqualTo("APPROVED");
    }
}
