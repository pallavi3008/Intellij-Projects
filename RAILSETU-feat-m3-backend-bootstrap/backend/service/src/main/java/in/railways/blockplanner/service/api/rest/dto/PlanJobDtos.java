package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlanJobDtos {

    private PlanJobDtos() {}

    public record PlanJobCreateRequest(
            @NotNull @JsonProperty("snapshot_id") UUID snapshotId,
            @Min(5) @Max(3600) @Nullable @JsonProperty("solve_budget_seconds")
                    Integer solveBudgetSeconds,
            @Nullable @JsonProperty("objective_profile_id") String objectiveProfileId,
            @Nullable @JsonProperty("scenario_label") String scenarioLabel,
            @Valid @JsonProperty("what_if_overrides")
                    SnapshotDtos.@Nullable WhatIfOverrides whatIfOverrides) {

        public int solveBudgetSecondsOrDefault() {
            return solveBudgetSeconds != null ? solveBudgetSeconds : 120;
        }
    }

    public record PlanJobResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("job_id") UUID jobId,
            @JsonProperty("snapshot_id") UUID snapshotId,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("status") ApiEnums.PlanJobStatus status,
            @JsonProperty("solver_status") ApiEnums.@Nullable SolverStatus solverStatus,
            @Nullable @JsonProperty("optimality_gap_percent") Double optimalityGapPercent,
            @Nullable @JsonProperty("plan_id") UUID planId,
            @Nullable @JsonProperty("revision_id") UUID revisionId,
            @Nullable @JsonProperty("revision_number") Integer revisionNumber,
            @JsonProperty("cancel_requested") boolean cancelRequested,
            @JsonProperty("created_at_utc") Instant createdAtUtc,
            @Nullable @JsonProperty("started_at_utc") Instant startedAtUtc,
            @Nullable @JsonProperty("completed_at_utc") Instant completedAtUtc) {}
}
