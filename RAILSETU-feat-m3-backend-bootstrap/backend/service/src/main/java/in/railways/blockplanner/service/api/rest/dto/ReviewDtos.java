package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReviewDtos {

    private ReviewDtos() {}

    public record ReviewSubmitRequest(
            @NotNull @JsonProperty("revision_id") UUID revisionId,
            @NotNull @JsonProperty("decision") ApiEnums.ReviewDecision decision,
            @NotBlank @Size(min = 3, max = 1000) @JsonProperty("rationale") String rationale) {}

    public record ReviewEventResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("review_id") UUID reviewId,
            @JsonProperty("plan_id") UUID planId,
            @JsonProperty("revision_id") UUID revisionId,
            @JsonProperty("decision") ApiEnums.ReviewDecision decision,
            @JsonProperty("resulting_review_status") ApiEnums.ReviewStatus resultingReviewStatus,
            @JsonProperty("reviewer_subject_hash") String reviewerSubjectHash,
            @JsonProperty("recorded_at_utc") Instant recordedAtUtc) {}
}
