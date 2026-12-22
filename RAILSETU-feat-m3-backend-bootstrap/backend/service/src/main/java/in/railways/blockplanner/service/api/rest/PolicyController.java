package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.application.usecase.PolicyUseCase;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/policies")
@NullMarked
public class PolicyController {

    private final PolicyUseCase policyUseCase;

    public PolicyController(PolicyUseCase policyUseCase) {
        this.policyUseCase = policyUseCase;
    }

    @GetMapping
    public ResponseEntity<PolicyDtos.PolicyPage> listPolicies(
            @RequestParam(name = "corridor_code", required = false) @Nullable String corridorCode,
            @RequestParam(name = "tier", required = false) ApiEnums.@Nullable PolicyTier tier,
            @RequestParam(name = "include_expired", defaultValue = "false") boolean includeExpired,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(
                policyUseCase.listPolicies(corridorCode, tier, includeExpired, page, size));
    }
}
