package in.railways.blockplanner.service.application.port;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.CorridorDtos;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanDtos;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ApplicationPorts {

    private ApplicationPorts() {}

    public record PageSlice<T>(
            List<T> items, int page, int size, long totalElements, int totalPages) {

        public static <T> PageSlice<T> fromFullList(List<T> all, int page, int size) {
            int total = all.size();
            int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
            int fromIndex = Math.min(page * size, total);
            int toIndex = Math.min(fromIndex + size, total);
            return new PageSlice<>(all.subList(fromIndex, toIndex), page, size, total, totalPages);
        }
    }

    public record ActorPrincipal(
            String subjectHash,
            Set<String> roles,
            Set<String> allowedDivisions,
            Set<String> allowedCorridors,
            Set<ApiEnums.Department> allowedDepartments) {

        public void requireAnyRole(String... requiredRoles) {
            for (String role : requiredRoles) {
                if (roles.contains(role)) {
                    return;
                }
            }
            throw new ApiException(
                    ApiErrorCode.ROLE_NOT_ALLOWED,
                    "Actor lacks required role for this operation.");
        }

        public void requireCorridorScope(String corridorCode) {
            if (!allowedCorridors.contains("*") && !allowedCorridors.contains(corridorCode)) {
                throw new ApiException(
                        ApiErrorCode.ROLE_NOT_ALLOWED,
                        "Actor is not authorized for corridor " + corridorCode + ".");
            }
        }
    }

    public interface ActorContextPort {
        ActorPrincipal currentActor();
    }

    public interface RuntimeModePort {
        ApiEnums.OperationalMode currentMode();

        default boolean isProduction() {
            return currentMode() == ApiEnums.OperationalMode.PRODUCTION;
        }
    }

    public interface CorridorQueryPort {
        PageSlice<CorridorDtos.CorridorSummary> listCorridors(
                @Nullable String divisionCode,
                @Nullable String corridorCode,
                Set<String> allowedCorridors,
                int page,
                int size);
    }

    public interface PolicyQueryPort {
        PageSlice<PolicyDtos.PolicySummary> listPolicies(
                @Nullable String corridorCode,
                ApiEnums.@Nullable PolicyTier tier,
                boolean includeExpired,
                boolean excludeUnapproved,
                Instant nowUtc,
                int page,
                int size);

        Optional<PolicyDtos.PolicySummary> findPolicy(String policyId, String policyVersion);
    }

    public record SourceFreshnessSnapshot(
            ApiEnums.FreshnessStatus overallFreshness,
            int includedTaskCount,
            int excludedQuarantinedCount,
            List<SnapshotDtos.SnapshotSourceRevision> sourceRevisions) {}

    public interface ImportJobPort {
        ImportDtos.ImportJobResponse queueImportJob(
                ImportDtos.ImportJobCreateRequest request, String actorSubjectHash);

        Optional<ImportDtos.ImportJobResponse> findImportJob(UUID jobId);

        PageSlice<ImportDtos.QuarantinedRecord> listQuarantine(
                UUID jobId,
                ApiEnums.@Nullable QuarantineResolutionStatus resolutionStatus,
                int page,
                int size);

        ImportDtos.MappingResolveResponse resolveMapping(
                ImportDtos.MappingResolveRequest request, String actorSubjectHash);

        Optional<SourceFreshnessSnapshot> getLatestSourceFreshness(String corridorCode);
    }

    public interface SnapshotPort {
        SnapshotDtos.PlanningSnapshotDetailResponse createSnapshot(
                SnapshotDtos.PlanningSnapshotCreateRequest request,
                ApiEnums.PolicyTier policyTier,
                SourceFreshnessSnapshot sourceFreshness,
                String contentHash,
                String actorSubjectHash);

        PageSlice<SnapshotDtos.PlanningSnapshotDetailResponse> listSnapshots(
                @Nullable String corridorCode,
                ApiEnums.@Nullable PlanningHorizon horizon,
                ApiEnums.@Nullable FreshnessStatus freshnessStatus,
                @Nullable Boolean isWhatIf,
                Set<String> allowedCorridors,
                int page,
                int size);

        Optional<SnapshotDtos.PlanningSnapshotDetailResponse> findSnapshot(UUID snapshotId);
    }

    public interface PlanJobPort {
        PlanJobDtos.PlanJobResponse queuePlanJob(
                PlanJobDtos.PlanJobCreateRequest request,
                String corridorCode,
                String actorSubjectHash);

        Optional<PlanJobDtos.PlanJobResponse> findPlanJob(UUID jobId);

        PlanJobDtos.PlanJobResponse requestCancellation(UUID jobId, String actorSubjectHash);
    }

    public interface PlanQueryPort {
        PageSlice<PlanDtos.PlanSummaryResponse> listPlans(
                @Nullable String corridorCode,
                ApiEnums.@Nullable PlanningHorizon horizon,
                ApiEnums.@Nullable ReviewStatus reviewStatus,
                Set<String> allowedCorridors,
                int page,
                int size);

        Optional<PlanDtos.PlanSummaryResponse> findPlanSummary(
                UUID planId, @Nullable Integer revisionNumber);

        PageSlice<PlanDtos.PlanRevisionSummary> listRevisions(UUID planId, int page, int size);

        Optional<PlanDtos.PlanRevisionDetailResponse> findRevisionDetail(
                UUID planId, int revisionNumber);
    }

    public record ReviewTargetContext(
            UUID planId,
            UUID revisionId,
            String corridorCode,
            String revisionCreatorSubjectHash,
            ApiEnums.ValidationStatus validationStatus,
            boolean validationCurrent,
            ApiEnums.ReviewStatus currentReviewStatus,
            String policyId,
            String policyVersion,
            ApiEnums.FreshnessStatus snapshotFreshnessStatus) {}

    public interface ReviewPort {
        Optional<ReviewTargetContext> findReviewTarget(UUID planId, UUID revisionId);

        ReviewDtos.ReviewEventResponse recordReviewDecision(
                UUID planId,
                ReviewDtos.ReviewSubmitRequest request,
                ApiEnums.ReviewStatus resultingStatus,
                String reviewerSubjectHash);
    }

    public record StoredIdempotencyRecord(
            String httpMethod,
            String requestPath,
            String idempotencyKey,
            String requestHash,
            int httpStatus,
            @Nullable String etag,
            String responseJson,
            Instant createdAtUtc) {}

    public interface IdempotencyPort {
        Optional<StoredIdempotencyRecord> find(
                String httpMethod, String requestPath, String idempotencyKey);

        void save(StoredIdempotencyRecord record);
    }

    public interface AuditEventPort {
        void record(
                String eventType,
                String actorSubjectHash,
                String resourceId,
                String summary);
    }
}
