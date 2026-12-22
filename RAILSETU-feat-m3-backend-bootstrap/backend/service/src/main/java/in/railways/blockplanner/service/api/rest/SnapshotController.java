package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.SnapshotUseCase;
import jakarta.validation.Valid;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/planning-snapshots")
@NullMarked
public class SnapshotController {

    private static final String IMMUTABLE_CACHE_CONTROL = "private, max-age=300, immutable";

    private final SnapshotUseCase snapshotUseCase;

    public SnapshotController(SnapshotUseCase snapshotUseCase) {
        this.snapshotUseCase = snapshotUseCase;
    }

    @PostMapping
    public ResponseEntity<SnapshotDtos.PlanningSnapshotDetailResponse> createSnapshot(
            @RequestHeader(name = "Idempotency-Key", required = false) @Nullable
                    String idempotencyKey,
            @Valid @RequestBody SnapshotDtos.PlanningSnapshotCreateRequest request) {
        IdempotencyService.ExecutionResult<SnapshotDtos.PlanningSnapshotDetailResponse> result =
                snapshotUseCase.createSnapshot(idempotencyKey, request);
        ResponseEntity.BodyBuilder response = ResponseEntity.status(result.httpStatus());
        if (result.etag() != null) {
            response.eTag(result.etag());
        }
        return response.body(result.body());
    }

    @GetMapping
    public ResponseEntity<SnapshotDtos.PlanningSnapshotPage> listSnapshots(
            @RequestParam(name = "corridor_code", required = false) @Nullable String corridorCode,
            @RequestParam(name = "horizon", required = false)
                    ApiEnums.@Nullable PlanningHorizon horizon,
            @RequestParam(name = "freshness_status", required = false)
                    ApiEnums.@Nullable FreshnessStatus freshnessStatus,
            @RequestParam(name = "is_what_if", required = false) @Nullable Boolean isWhatIf,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(
                snapshotUseCase.listSnapshots(
                        corridorCode, horizon, freshnessStatus, isWhatIf, page, size));
    }

    @GetMapping("/{snapshotId}")
    public ResponseEntity<SnapshotDtos.PlanningSnapshotDetailResponse> getSnapshot(
            @PathVariable("snapshotId") UUID snapshotId,
            @RequestHeader(name = HttpHeaders.IF_NONE_MATCH, required = false) @Nullable
                    String ifNoneMatch) {
        SnapshotDtos.PlanningSnapshotDetailResponse snapshot =
                snapshotUseCase.getSnapshot(snapshotId);
        String etag = "\"" + snapshot.contentHash() + "\"";
        if (ifNoneMatch != null && ifNoneMatch.trim().equals(etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).build();
        }
        return ResponseEntity.ok()
                .eTag(etag)
                .header(HttpHeaders.CACHE_CONTROL, IMMUTABLE_CACHE_CONTROL)
                .body(snapshot);
    }
}
