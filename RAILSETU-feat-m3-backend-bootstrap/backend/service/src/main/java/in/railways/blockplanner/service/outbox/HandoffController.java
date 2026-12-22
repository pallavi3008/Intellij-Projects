package in.railways.blockplanner.service.outbox;

import in.railways.blockplanner.service.api.rest.dto.HandoffDtos;
import jakarta.validation.Valid;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans/{planId}/handoffs")
@NullMarked
public class HandoffController {

    private final HandoffUseCase handoffUseCase;

    public HandoffController(HandoffUseCase handoffUseCase) {
        this.handoffUseCase = handoffUseCase;
    }

    @PostMapping
    public ResponseEntity<HandoffDtos.HandoffResponse> requestHandoff(
            @PathVariable("planId") UUID planId,
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody HandoffDtos.HandoffRequest request) {
        return ResponseEntity.accepted()
                .body(handoffUseCase.requestHandoff(planId, idempotencyKey, request));
    }
}
