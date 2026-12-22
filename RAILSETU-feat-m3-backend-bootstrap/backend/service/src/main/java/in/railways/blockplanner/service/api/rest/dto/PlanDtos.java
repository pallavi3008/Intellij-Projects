package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlanDtos {

    private PlanDtos() {}

    public record PlanSummaryResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("plan_id") UUID planId,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("horizon") ApiEnums.PlanningHorizon horizon,
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("revision_id") UUID revisionId,
            @JsonProperty("revision_number") int revisionNumber,
            @JsonProperty("review_status") ApiEnums.ReviewStatus reviewStatus,
            @JsonProperty("validation_status") ApiEnums.ValidationStatus validationStatus,
            @JsonProperty("created_at_utc") Instant createdAtUtc) {}

    public record PlanPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<PlanSummaryResponse> items) {}

    public record PlanRevisionSummary(
            @JsonProperty("revision_id") UUID revisionId,
            @JsonProperty("revision_number") int revisionNumber,
            @Nullable @JsonProperty("parent_revision_id") UUID parentRevisionId,
            @JsonProperty("origin") ApiEnums.RevisionOrigin origin,
            @JsonProperty("validation_status") ApiEnums.ValidationStatus validationStatus,
            @JsonProperty("review_status") ApiEnums.ReviewStatus reviewStatus,
            @JsonProperty("content_hash") String contentHash,
            @JsonProperty("created_at_utc") Instant createdAtUtc) {}

    public record PlanRevisionSummaryPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<PlanRevisionSummary> items) {}

    public record PlanAssignment(
            @JsonProperty("task_id") String taskId,
            @JsonProperty("department") ApiEnums.Department department,
            @JsonProperty("section_id") String sectionId,
            @JsonProperty("line_id") String lineId,
            @JsonProperty("from_meter") int fromMeter,
            @JsonProperty("to_meter") int toMeter,
            @JsonProperty("start_utc") Instant startUtc,
            @JsonProperty("end_utc") Instant endUtc,
            @Nullable @JsonProperty("bundle_group_id") String bundleGroupId,
            @JsonProperty("is_shadow_block") boolean isShadowBlock,
            @JsonProperty("affected_ohe_elementary_sections")
                    List<String> affectedOheElementarySections,
            @JsonProperty("affected_interlocking_zones") List<String> affectedInterlockingZones,
            @Nullable @JsonProperty("priority_score") Double priorityScore,
            @JsonProperty("applied_policy_rule_ids") List<String> appliedPolicyRuleIds) {}

    public record UnassignedTaskEvidence(
            @JsonProperty("task_id") String taskId,
            @JsonProperty("department") ApiEnums.Department department,
            @JsonProperty("reason_code") String reasonCode,
            @JsonProperty("detail") String detail) {}

    public record ValidationFinding(
            @JsonProperty("rule_id") String ruleId,
            @JsonProperty("severity") String severity,
            @JsonProperty("status") String status,
            @JsonProperty("message") String message,
            @JsonProperty("task_ids") List<String> taskIds) {}

    public record ValidationReport(
            @JsonProperty("validation_run_id") UUID validationRunId,
            @JsonProperty("status") ApiEnums.ValidationStatus status,
            @JsonProperty("policy_id") String policyId,
            @JsonProperty("policy_version") String policyVersion,
            @JsonProperty("validator_build_version") String validatorBuildVersion,
            @JsonProperty("evaluated_at_utc") Instant evaluatedAtUtc,
            @JsonProperty("findings") List<ValidationFinding> findings) {}

    public record BaselineComparisonSummary(
            @JsonProperty("baseline_available") boolean baselineAvailable,
            @JsonProperty("label") String label,
            @Nullable @JsonProperty("delta_critical_asset_availability_percent")
                    Double deltaCriticalAssetAvailabilityPercent,
            @Nullable @JsonProperty("delta_unique_occupation_minutes")
                    Integer deltaUniqueOccupationMinutes) {}

    public record PlanRevisionDetailResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("plan_id") UUID planId,
            @JsonProperty("revision_id") UUID revisionId,
            @JsonProperty("revision_number") int revisionNumber,
            @Nullable @JsonProperty("parent_revision_id") UUID parentRevisionId,
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("source_timezone") String sourceTimezone,
            @JsonProperty("origin") ApiEnums.RevisionOrigin origin,
            @JsonProperty("solver_status") ApiEnums.@Nullable SolverStatus solverStatus,
            @JsonProperty("review_status") ApiEnums.ReviewStatus reviewStatus,
            @JsonProperty("content_hash") String contentHash,
            @JsonProperty("created_by_subject_hash") String createdBySubjectHash,
            @JsonProperty("created_at_utc") Instant createdAtUtc,
            @JsonProperty("assignments") List<PlanAssignment> assignments,
            @JsonProperty("unassigned_tasks") List<UnassignedTaskEvidence> unassignedTasks,
            @JsonProperty("validation_report") ValidationReport validationReport,
            @JsonProperty("baseline_comparison") BaselineComparisonSummary baselineComparison) {}
}
