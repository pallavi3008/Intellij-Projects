package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.ImportJobUseCase;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@NullMarked
public class ImportController {

    private static final String DEFAULT_RETRY_AFTER_SECONDS = "5";

    private final ImportJobUseCase importJobUseCase;

    public ImportController(ImportJobUseCase importJobUseCase) {
        this.importJobUseCase = importJobUseCase;
    }

    @PostMapping("/import-jobs")
    public ResponseEntity<ImportDtos.ImportJobResponse> createImportJob(
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody ImportDtos.ImportJobCreateRequest request) {
        IdempotencyService.ExecutionResult<ImportDtos.ImportJobResponse> result =
                importJobUseCase.createImportJob(idempotencyKey, request);
        return ResponseEntity.status(result.httpStatus())
                .header(HttpHeaders.RETRY_AFTER, DEFAULT_RETRY_AFTER_SECONDS)
                .body(result.body());
    }

    @GetMapping("/import-jobs/{jobId}")
    public ResponseEntity<ImportDtos.ImportJobResponse> getImportJob(
            @PathVariable("jobId") UUID jobId) {
        ImportDtos.ImportJobResponse job = importJobUseCase.getImportJob(jobId);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (job.status() == ApiEnums.ImportJobStatus.QUEUED
                || job.status() == ApiEnums.ImportJobStatus.RUNNING) {
            response.header(HttpHeaders.RETRY_AFTER, DEFAULT_RETRY_AFTER_SECONDS);
        }
        return response.body(job);
    }

    @GetMapping("/import-jobs/{jobId}/quarantine")
    public ResponseEntity<ImportDtos.QuarantinedRecordPage> listQuarantine(
            @PathVariable("jobId") UUID jobId,
            @RequestParam(name = "resolution_status", required = false)
                    ApiEnums.@Nullable QuarantineResolutionStatus resolutionStatus,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(
                importJobUseCase.listQuarantine(jobId, resolutionStatus, page, size));
    }

    @PostMapping("/mappings/resolve")
    public ResponseEntity<ImportDtos.MappingResolveResponse> resolveMapping(
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody ImportDtos.MappingResolveRequest request) {
        return ResponseEntity.ok(importJobUseCase.resolveMapping(idempotencyKey, request));
    }
}
