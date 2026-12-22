package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PolicyDtos {

    private PolicyDtos() {}

    public record PolicySummary(
            @JsonProperty("policy_id") String policyId,
            @JsonProperty("policy_version") String policyVersion,
            @JsonProperty("tier") ApiEnums.PolicyTier tier,
            @JsonProperty("corridor_scope") List<String> corridorScope,
            @JsonProperty("effective_from_utc") Instant effectiveFromUtc,
            @JsonProperty("effective_to_utc") Instant effectiveToUtc,
            @JsonProperty("content_sha256") String contentSha256,
            @JsonProperty("source_citations") List<String> sourceCitations) {}

    public record PolicyPage(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("page") int page,
            @JsonProperty("size") int size,
            @JsonProperty("total_elements") long totalElements,
            @JsonProperty("total_pages") int totalPages,
            @JsonProperty("items") List<PolicySummary> items) {}
}
