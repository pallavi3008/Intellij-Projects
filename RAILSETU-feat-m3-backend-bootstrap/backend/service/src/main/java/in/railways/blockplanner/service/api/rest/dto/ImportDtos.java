package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public final class ImportDtos {

    private ImportDtos() {}

    public record ImportJobCreateRequest(
            @NotNull @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @NotBlank @Pattern(regexp = "^[A-Z0-9_-]{2,64}$") @JsonProperty("corridor_code")
                    String corridorCode,
            @Nullable @JsonProperty("incremental_since_utc") Instant incrementalSinceUtc) {}

    public record ImportJobResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("job_id") UUID jobId,
            @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("status") ApiEnums.ImportJobStatus status,
            @Nullable @JsonProperty("source_revision") String sourceRevision,
            @JsonProperty("records_read") int recordsRead,
            @JsonProperty("records_accepted") int recordsAccepted,
            @JsonProperty("records_quarantined") int recordsQuarantined,
            @Nullable @JsonProperty("freshness_lag_seconds") Long freshnessLagSeconds,
            @JsonProperty("created_at_utc") Instant createdAtUtc,
            @Nullable @JsonProperty("completed_at_utc") Instant completedAtUtc) {}

    public record QuarantinedRecord(
            @JsonProperty("quarantine_id") UUID quarantineId,
            @JsonProperty("job_id") UUID jobId,
            @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @JsonProperty("source_record_id") String sourceRecordId,
            @JsonProperty("error_code") String errorCode,
            @JsonProperty("field_path") String fieldPath,
            @JsonProperty("message") String message,
            @JsonProperty("resolution_status") ApiEnums.QuarantineResolutionStatus resolutionStatus,
            @JsonProperty("detected_at_utc") Instant detectedAtUtc) {}

    public record QuarantinedRecordPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<QuarantinedRecord> items) {}

    public record MappingResolveRequest(
            @NotNull @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @NotBlank @Pattern(regexp = "^[A-Z0-9_-]{2,64}$") @JsonProperty("corridor_code")
                    String corridorCode,
            @NotBlank @JsonProperty("external_id") String externalId,
            @NotNull @JsonProperty("canonical_entity_type")
                    ApiEnums.CanonicalEntityType canonicalEntityType,
            @NotBlank @JsonProperty("canonical_id") String canonicalId,
            @NotNull @JsonProperty("effective_from_utc") Instant effectiveFromUtc,
            @Nullable @JsonProperty("effective_to_utc") Instant effectiveToUtc,
            @NotBlank @Size(min = 3, max = 500) @JsonProperty("rationale") String rationale) {}

    public record MappingResolveResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("mapping_id") UUID mappingId,
            @JsonProperty("source_system") ApiEnums.SourceSystem sourceSystem,
            @JsonProperty("corridor_code") String corridorCode,
            @JsonProperty("external_id") String externalId,
            @JsonProperty("canonical_entity_type") ApiEnums.CanonicalEntityType canonicalEntityType,
            @JsonProperty("canonical_id") String canonicalId,
            @JsonProperty("effective_from_utc") Instant effectiveFromUtc,
            @Nullable @JsonProperty("effective_to_utc") Instant effectiveToUtc,
            @JsonProperty("recorded_at_utc") Instant recordedAtUtc) {}
}
