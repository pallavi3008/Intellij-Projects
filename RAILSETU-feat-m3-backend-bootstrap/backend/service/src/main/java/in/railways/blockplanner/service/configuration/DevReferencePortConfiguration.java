package in.railways.blockplanner.service.configuration;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.CorridorDtos;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Strictly non-production reference port implementations so the service context boots cleanly
 * before Phase 2 PostgreSQL persistence and Member 1 domain contracts are wired.
 */
@Configuration
@Profile("!prod")
@NullMarked
public class DevReferencePortConfiguration {

    @Bean
    public ApplicationPorts.RuntimeModePort nonProdRuntimeModePort() {
        return () -> ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE;
    }

    @Bean
    public ApplicationPorts.IdempotencyPort devIdempotencyPort() {
        Map<String, ApplicationPorts.StoredIdempotencyRecord> store = new ConcurrentHashMap<>();
        return new ApplicationPorts.IdempotencyPort() {
            @Override
            public Optional<ApplicationPorts.StoredIdempotencyRecord> find(
                    String httpMethod, String requestPath, String idempotencyKey) {
                return Optional.ofNullable(
                        store.get(httpMethod + "|" + requestPath + "|" + idempotencyKey));
            }

            @Override
            public void save(ApplicationPorts.StoredIdempotencyRecord record) {
                store.put(
                        record.httpMethod()
                                + "|"
                                + record.requestPath()
                                + "|"
                                + record.idempotencyKey(),
                        record);
            }
        };
    }

    @Bean
    public ApplicationPorts.CorridorQueryPort devCorridorQueryPort() {
        CorridorDtos.CorridorSummary referenceCorridor =
                new CorridorDtos.CorridorSummary(
                        "CORR-REF-W1",
                        "DIV-REF",
                        "Reference Corridor Alpha-Gamma (NON_PRODUCTION_REFERENCE)",
                        "2026.12-ref.1",
                        "Asia/Kolkata",
                        List.of(
                                new CorridorDtos.CorridorSectionSummary(
                                        "SEC-REF-01",
                                        "STN-ALPHA",
                                        "STN-BETA",
                                        "UP_MAIN",
                                        0,
                                        12000,
                                        true)),
                        List.of(
                                new CorridorDtos.OheElementarySectionSummary(
                                        "OHE-ES-REF-01", "TSS-REF-01", List.of("SEC-REF-01"))));
        return (divisionCode, corridorCode, allowedCorridors, page, size) -> {
            List<CorridorDtos.CorridorSummary> filtered =
                    List.of(referenceCorridor).stream()
                            .filter(
                                    c ->
                                            allowedCorridors.contains("*")
                                                    || allowedCorridors.contains(c.corridorCode()))
                            .filter(c -> divisionCode == null || c.divisionCode().equals(divisionCode))
                            .filter(c -> corridorCode == null || c.corridorCode().equals(corridorCode))
                            .toList();
            return ApplicationPorts.PageSlice.fromFullList(filtered, page, size);
        };
    }

    @Bean
    public ApplicationPorts.PolicyQueryPort devPolicyQueryPort() {
        PolicyDtos.PolicySummary referencePolicy =
                new PolicyDtos.PolicySummary(
                        "POL-REF-CORR-W1",
                        "1.0.0-ref",
                        ApiEnums.PolicyTier.REFERENCE_UNAPPROVED,
                        List.of("CORR-REF-W1"),
                        Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2030-12-31T23:59:59Z"),
                        "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                        List.of("Reference fixture bundle — NON_PRODUCTION_REFERENCE"));
        return new ApplicationPorts.PolicyQueryPort() {
            @Override
            public ApplicationPorts.PageSlice<PolicyDtos.PolicySummary> listPolicies(
                    @Nullable String corridorCode,
                    ApiEnums.@Nullable PolicyTier tier,
                    boolean includeExpired,
                    boolean excludeUnapproved,
                    Instant nowUtc,
                    int page,
                    int size) {
                List<PolicyDtos.PolicySummary> filtered =
                        List.of(referencePolicy).stream()
                                .filter(
                                        p ->
                                                !excludeUnapproved
                                                        || p.tier() == ApiEnums.PolicyTier.APPROVED)
                                .filter(p -> tier == null || p.tier() == tier)
                                .filter(
                                        p ->
                                                corridorCode == null
                                                        || p.corridorScope().contains(corridorCode))
                                .filter(
                                        p ->
                                                includeExpired
                                                        || (!nowUtc.isBefore(p.effectiveFromUtc())
                                                                && !nowUtc.isAfter(
                                                                        p.effectiveToUtc())))
                                .toList();
                return ApplicationPorts.PageSlice.fromFullList(filtered, page, size);
            }

            @Override
            public Optional<PolicyDtos.PolicySummary> findPolicy(
                    String policyId, String policyVersion) {
                if (referencePolicy.policyId().equals(policyId)
                        && referencePolicy.policyVersion().equals(policyVersion)) {
                    return Optional.of(referencePolicy);
                }
                return Optional.empty();
            }
        };
    }

    @Bean
    public ApplicationPorts.ImportJobPort devImportJobPort() {
        Map<UUID, ImportDtos.ImportJobResponse> jobs = new ConcurrentHashMap<>();
        return new ApplicationPorts.ImportJobPort() {
            @Override
            public ImportDtos.ImportJobResponse queueImportJob(
                    ImportDtos.ImportJobCreateRequest request, String actorSubjectHash) {
                UUID id = UUID.randomUUID();
                ImportDtos.ImportJobResponse job =
                        new ImportDtos.ImportJobResponse(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                id,
                                request.sourceSystem(),
                                request.corridorCode(),
                                ApiEnums.ImportJobStatus.QUEUED,
                                null,
                                0,
                                0,
                                0,
                                null,
                                Instant.now(),
                                null);
                jobs.put(id, job);
                return job;
            }

            @Override
            public Optional<ImportDtos.ImportJobResponse> findImportJob(UUID jobId) {
                return Optional.ofNullable(jobs.get(jobId));
            }

            @Override
            public ApplicationPorts.PageSlice<ImportDtos.QuarantinedRecord> listQuarantine(
                    UUID jobId,
                    ApiEnums.@Nullable QuarantineResolutionStatus resolutionStatus,
                    int page,
                    int size) {
                return ApplicationPorts.PageSlice.fromFullList(List.of(), page, size);
            }

            @Override
            public ImportDtos.MappingResolveResponse resolveMapping(
                    ImportDtos.MappingResolveRequest request, String actorSubjectHash) {
                return new ImportDtos.MappingResolveResponse(
                        ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                        UUID.randomUUID(),
                        request.sourceSystem(),
                        request.corridorCode(),
                        request.externalId(),
                        request.canonicalEntityType(),
                        request.canonicalId(),
                        request.effectiveFromUtc(),
                        request.effectiveToUtc(),
                        Instant.now());
            }

            @Override
            public Optional<ApplicationPorts.SourceFreshnessSnapshot> getLatestSourceFreshness(
                    String corridorCode) {
                return Optional.of(
                        new ApplicationPorts.SourceFreshnessSnapshot(
                                ApiEnums.FreshnessStatus.FRESH,
                                0,
                                0,
                                List.of(
                                        new SnapshotDtos.SnapshotSourceRevision(
                                                ApiEnums.SourceSystem.TMS,
                                                "tms-ref-rev-1",
                                                Instant.now(),
                                                ApiEnums.FreshnessStatus.FRESH))));
            }
        };
    }

    @Bean
    public ApplicationPorts.SnapshotPort devSnapshotPort() {
        Map<UUID, SnapshotDtos.PlanningSnapshotDetailResponse> snapshots = new ConcurrentHashMap<>();
        return new ApplicationPorts.SnapshotPort() {
            @Override
            public SnapshotDtos.PlanningSnapshotDetailResponse createSnapshot(
                    SnapshotDtos.PlanningSnapshotCreateRequest request,
                    ApiEnums.PolicyTier policyTier,
                    ApplicationPorts.SourceFreshnessSnapshot sourceFreshness,
                    String contentHash,
                    String actorSubjectHash) {
                UUID id = UUID.randomUUID();
                SnapshotDtos.PlanningSnapshotDetailResponse snapshot =
                        new SnapshotDtos.PlanningSnapshotDetailResponse(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                id,
                                null,
                                false,
                                request.corridorCode(),
                                request.horizon(),
                                request.windowStartUtc(),
                                request.windowEndUtc(),
                                request.sourceTimezone(),
                                request.policyId(),
                                request.policyVersion(),
                                policyTier,
                                contentHash,
                                sourceFreshness.overallFreshness(),
                                sourceFreshness.includedTaskCount(),
                                sourceFreshness.excludedQuarantinedCount(),
                                sourceFreshness.sourceRevisions(),
                                Instant.now());
                snapshots.put(id, snapshot);
                return snapshot;
            }

            @Override
            public ApplicationPorts.PageSlice<SnapshotDtos.PlanningSnapshotDetailResponse>
                    listSnapshots(
                            @Nullable String corridorCode,
                            ApiEnums.@Nullable PlanningHorizon horizon,
                            ApiEnums.@Nullable FreshnessStatus freshnessStatus,
                            @Nullable Boolean isWhatIf,
                            Set<String> allowedCorridors,
                            int page,
                            int size) {
                List<SnapshotDtos.PlanningSnapshotDetailResponse> filtered =
                        snapshots.values().stream()
                                .filter(
                                        s ->
                                                allowedCorridors.contains("*")
                                                        || allowedCorridors.contains(
                                                                s.corridorCode()))
                                .filter(
                                        s ->
                                                corridorCode == null
                                                        || s.corridorCode().equals(corridorCode))
                                .filter(s -> horizon == null || s.horizon() == horizon)
                                .filter(
                                        s ->
                                                freshnessStatus == null
                                                        || s.freshnessStatus() == freshnessStatus)
                                .filter(s -> isWhatIf == null || s.isWhatIf() == isWhatIf)
                                .toList();
                return ApplicationPorts.PageSlice.fromFullList(filtered, page, size);
            }

            @Override
            public Optional<SnapshotDtos.PlanningSnapshotDetailResponse> findSnapshot(
                    UUID snapshotId) {
                return Optional.ofNullable(snapshots.get(snapshotId));
            }
        };
    }

    @Bean
    public ApplicationPorts.PlanJobPort devPlanJobPort() {
        Map<UUID, PlanJobDtos.PlanJobResponse> jobs = new ConcurrentHashMap<>();
        return new ApplicationPorts.PlanJobPort() {
            @Override
            public PlanJobDtos.PlanJobResponse queuePlanJob(
                    PlanJobDtos.PlanJobCreateRequest request,
                    String corridorCode,
                    String actorSubjectHash) {
                UUID id = UUID.randomUUID();
                PlanJobDtos.PlanJobResponse job =
                        new PlanJobDtos.PlanJobResponse(
                                ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE,
                                id,
                                request.snapshotId(),
                                corridorCode,
                                ApiEnums.PlanJobStatus.QUEUED,
                                null,
                                null,
                                null,
                                null,
                                null,
                                false,
                                Instant.now(),
                                null,
                                null);
                jobs.put(id, job);
                return job;
            }

            @Override
            public Optional<PlanJobDtos.PlanJobResponse> findPlanJob(UUID jobId) {
                return Optional.ofNullable(jobs.get(jobId));
            }

            @Override
            public PlanJobDtos.PlanJobResponse requestCancellation(
                    UUID jobId, String actorSubjectHash) {
                PlanJobDtos.PlanJobResponse existing = jobs.get(jobId);
                PlanJobDtos.PlanJobResponse updated =
                        new PlanJobDtos.PlanJobResponse(
                                existing.mode(),
                                existing.jobId(),
                                existing.snapshotId(),
                                existing.corridorCode(),
                                existing.status(),
                                existing.solverStatus(),
                                existing.optimalityGapPercent(),
                                existing.planId(),
                                existing.revisionId(),
                                existing.revisionNumber(),
                                true,
                                existing.createdAtUtc(),
                                existing.startedAtUtc(),
                                existing.completedAtUtc());
                jobs.put(jobId, updated);
                return updated;
            }
        };
    }

    @Bean
    public ApplicationPorts.PlanQueryPort devPlanQueryPort() {
        return new ApplicationPorts.PlanQueryPort() {
            @Override
            public ApplicationPorts.PageSlice<PlanDtos.PlanSummaryResponse> listPlans(
                    @Nullable String corridorCode,
                    ApiEnums.@Nullable PlanningHorizon horizon,
                    ApiEnums.@Nullable ReviewStatus reviewStatus,
                    Set<String> allowedCorridors,
                    int page,
                    int size) {
                return ApplicationPorts.PageSlice.fromFullList(List.of(), page, size);
            }

            @Override
            public Optional<PlanDtos.PlanSummaryResponse> findPlanSummary(
                    UUID planId, @Nullable Integer revisionNumber) {
                return Optional.empty();
            }

            @Override
            public ApplicationPorts.PageSlice<PlanDtos.PlanRevisionSummary> listRevisions(
                    UUID planId, int page, int size) {
                return ApplicationPorts.PageSlice.fromFullList(List.of(), page, size);
            }

            @Override
            public Optional<PlanDtos.PlanRevisionDetailResponse> findRevisionDetail(
                    UUID planId, int revisionNumber) {
                return Optional.empty();
            }
        };
    }

    @Bean
    public ApplicationPorts.ReviewPort devReviewPort() {
        return new ApplicationPorts.ReviewPort() {
            @Override
            public Optional<ApplicationPorts.ReviewTargetContext> findReviewTarget(
                    UUID planId, UUID revisionId) {
                return Optional.empty();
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
