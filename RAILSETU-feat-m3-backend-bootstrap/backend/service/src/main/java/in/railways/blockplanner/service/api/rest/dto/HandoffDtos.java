package in.railways.blockplanner.service.api.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HandoffDtos {

    private HandoffDtos() {}

    public record HandoffRequest(
            @NotNull @JsonProperty("revision_id") UUID revisionId,
            @NotBlank @Pattern(regexp = "^(BDMS|COA)$") @JsonProperty("target_system")
                    String targetSystem) {}

    public record HandoffResponse(
            @JsonProperty("mode") ApiEnums.OperationalMode mode,
            @JsonProperty("outbox_event_id") UUID outboxEventId,
            @JsonProperty("plan_id") UUID planId,
            @JsonProperty("revision_id") UUID revisionId,
            @JsonProperty("target_system") String targetSystem,
            @JsonProperty("status") String status,
            @JsonProperty("queued_at_utc") Instant queuedAtUtc) {}
}
