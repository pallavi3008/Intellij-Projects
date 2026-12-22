package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ReviewDtos;
import in.railways.blockplanner.service.application.review.ReviewPlanUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans/{planId}/reviews")
@NullMarked
public class ReviewController {

    private final ReviewPlanUseCase reviewPlanUseCase;

    public ReviewController(ReviewPlanUseCase reviewPlanUseCase) {
        this.reviewPlanUseCase = reviewPlanUseCase;
    }

    @PostMapping
    public ResponseEntity<ReviewDtos.ReviewEventResponse> submitReview(
            @PathVariable("planId") UUID planId,
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody ReviewDtos.ReviewSubmitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewPlanUseCase.submitReview(planId, idempotencyKey, request));
    }
}
