package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class SnapshotDtos {

    private SnapshotDtos() {}

    public record PlanningSnapshotCreateRequest(
            @NotBlank @Pattern(regexp = "^[A-Z0-9_-]{2,64}$") @JsonProperty("corridor_code")
                    String corridorCode,
            @NotNull @JsonProperty("horizon") ApiEnums.PlanningHorizon horizon,
            @NotNull @JsonProperty("window_start_utc") Instant windowStartUtc,
            @NotNull @JsonProperty("window_end_utc") Instant windowEndUtc,
            @NotBlank @JsonProperty("source_timezone") String sourceTimezone,
            @NotBlank @JsonProperty("policy_id") String policyId,
            @NotBlank @JsonProperty("policy_version") String policyVersion,
            @Nullable @JsonProperty("allow_stale_sources") Boolean allowStaleSources) {

        public boolean allowStaleSourcesOrDefault() {
            return Boolean.TRUE.equals(allowStaleSources);
        }
    }

    public record SnapshotSourceRevision(
            @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @JsonProperty("source_revision") String sourceRevision,
            @JsonProperty("extracted_at_utc") Instant extractedAtUtc,
            @JsonProperty("freshness_status") ApiEnums.FreshnessStatus freshnessStatus) {}

    public record PlanningSnapshotDetailResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("snapshot_id") UUID snapshotId,
            @Nullable @JsonProperty("parent_snapshot_id") UUID parentSnapshotId,
            @JsonProperty("is_what_if") boolean isWhatIf,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("horizon") ApiEnums.PlanningHorizon horizon,
            @JsonProperty("window_start_utc") Instant windowStartUtc,
            @JsonProperty("window_end_utc") Instant windowEndUtc,
            @JsonProperty("source_timezone") String sourceTimezone,
            @JsonProperty("policy_id") String policyId,
            @JsonProperty("policy_version") String policyVersion,
            @JsonProperty("policy_tier") ApiEnums.PolicyTier policyTier,
            @JsonProperty("content_hash") String contentHash,
            @JsonProperty("freshness_status") ApiEnums.FreshnessStatus freshnessStatus,
            @JsonProperty("included_task_count") int includedTaskCount,
            @JsonProperty("excluded_quarantined_count") int excludedQuarantinedCount,
            @JsonProperty("source_revisions") List<SnapshotSourceRevision> sourceRevisions,
            @JsonProperty("created_at_utc") Instant createdAtUtc) {}

    public record PlanningSnapshotPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<PlanningSnapshotDetailResponse> items) {}

    public record WhatIfTaskOverride(
            @NotBlank @JsonProperty("task_id") String taskId,
            @NotNull @JsonProperty("department") ApiEnums.Department department,
            @NotBlank @JsonProperty("section_id") String sectionId,
            @NotBlank @JsonProperty("line_id") String lineId,
            @Min(1) @JsonProperty("duration_minutes") int durationMinutes,
            @NotNull @JsonProperty("earliest_start_utc") Instant earliestStartUtc,
            @NotNull @JsonProperty("due_at_utc") Instant dueAtUtc) {}

    public record WhatIfOverrides(
            @Nullable @JsonProperty("excluded_task_ids") List<String> excludedTaskIds,
            @Valid @Nullable @JsonProperty("added_tasks") List<WhatIfTaskOverride> addedTasks,
            @Nullable @JsonProperty("freight_forecast_delta_count")
                    Integer freightForecastDeltaCount) {}

    public record WhatIfSnapshotCreateRequest(
            @NotBlank @Size(min = 3, max = 200) @JsonProperty("scenario_label")
                    String scenarioLabel,
            @NotNull @Valid @JsonProperty("what_if_overrides") WhatIfOverrides whatIfOverrides) {}
}
