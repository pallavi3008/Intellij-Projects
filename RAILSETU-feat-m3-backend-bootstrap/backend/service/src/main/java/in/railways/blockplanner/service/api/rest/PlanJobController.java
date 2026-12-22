package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PlanJobDtos;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.PlanJobUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plan-jobs")
@NullMarked
public class PlanJobController {

    private static final String DEFAULT_RETRY_AFTER_SECONDS = "5";

    private final PlanJobUseCase planJobUseCase;

    public PlanJobController(PlanJobUseCase planJobUseCase) {
        this.planJobUseCase = planJobUseCase;
    }

    @PostMapping
    public ResponseEntity<PlanJobDtos.PlanJobResponse> createPlanJob(
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody PlanJobDtos.PlanJobCreateRequest request) {
        IdempotencyService.ExecutionResult<PlanJobDtos.PlanJobResponse> result =
                planJobUseCase.createPlanJob(idempotencyKey, request);
        return ResponseEntity.status(result.httpStatus())
                .header(HttpHeaders.RETRY_AFTER, DEFAULT_RETRY_AFTER_SECONDS)
                .body(result.body());
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<PlanJobDtos.PlanJobResponse> getPlanJob(@PathVariable("jobId") UUID jobId) {
        PlanJobDtos.PlanJobResponse job = planJobUseCase.getPlanJob(jobId);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (job.status() == ApiEnums.PlanJobStatus.QUEUED
                || job.status() == ApiEnums.PlanJobStatus.RUNNING) {
            response.header(HttpHeaders.RETRY_AFTER, DEFAULT_RETRY_AFTER_SECONDS);
        }
        return response.body(job);
    }

    @PostMapping("/{jobId}/cancel")
    public ResponseEntity<PlanJobDtos.PlanJobResponse> cancelPlanJob(
            @PathVariable("jobId") UUID jobId) {
        return ResponseEntity.accepted().body(planJobUseCase.cancelPlanJob(jobId));
    }
}
