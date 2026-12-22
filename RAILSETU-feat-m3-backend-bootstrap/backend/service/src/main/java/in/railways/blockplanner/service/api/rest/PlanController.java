package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PlanDtos;
import in.railways.blockplanner.service.application.usecase.PlanQueryUseCase;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/plans")
@NullMarked
public class PlanController {

    private static final String IMMUTABLE_CACHE_CONTROL = "private, max-age=300, immutable";

    private final PlanQueryUseCase planQueryUseCase;

    public PlanController(PlanQueryUseCase planQueryUseCase) {
        this.planQueryUseCase = planQueryUseCase;
    }

    @GetMapping
    public ResponseEntity<PlanDtos.PlanPage> listPlans(
            @RequestParam(name = "corridor_code", required = false) @Nullable String corridorCode,
            @RequestParam(name = "horizon", required = false)
                    ApiEnums.@Nullable PlanningHorizon horizon,
            @RequestParam(name = "review_status", required = false)
                    ApiEnums.@Nullable ReviewStatus reviewStatus,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(
                planQueryUseCase.listPlans(corridorCode, horizon, reviewStatus, page, size));
    }

    @GetMapping("/{planId}")
    public ResponseEntity<PlanDtos.PlanSummaryResponse> getPlan(
            @PathVariable("planId") UUID planId,
            @RequestParam(name = "revisionNumber", required = false) @Nullable
                    Integer revisionNumber) {
        return ResponseEntity.ok(planQueryUseCase.getPlan(planId, revisionNumber));
    }

    @GetMapping("/{planId}/revisions")
    public ResponseEntity<PlanDtos.PlanRevisionSummaryPage> listRevisions(
            @PathVariable("planId") UUID planId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(planQueryUseCase.listRevisions(planId, page, size));
    }

    @GetMapping("/{planId}/revisions/{revisionNumber}")
    public ResponseEntity<PlanDtos.PlanRevisionDetailResponse> getRevision(
            @PathVariable("planId") UUID planId,
            @PathVariable("revisionNumber") int revisionNumber,
            @RequestHeader(name = HttpHeaders.IF_NONE_MATCH, required = false) @Nullable
                    String ifNoneMatch) {
        PlanDtos.PlanRevisionDetailResponse revision =
                planQueryUseCase.getRevision(planId, revisionNumber);
        String etag = "\"" + revision.contentHash() + "\"";
        if (ifNoneMatch != null && ifNoneMatch.trim().equals(etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).build();
        }
        return ResponseEntity.ok()
                .eTag(etag)
                .header(HttpHeaders.CACHE_CONTROL, IMMUTABLE_CACHE_CONTROL)
                .body(revision);
    }
}
