package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.api.rest.dto.CorridorDtos;
import in.railways.blockplanner.service.application.usecase.CorridorUseCase;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/corridors")
@NullMarked
public class CorridorController {

    private final CorridorUseCase corridorUseCase;

    public CorridorController(CorridorUseCase corridorUseCase) {
        this.corridorUseCase = corridorUseCase;
    }

    @GetMapping
    public ResponseEntity<CorridorDtos.CorridorPage> listCorridors(
            @RequestParam(name = "division_code", required = false) @Nullable String divisionCode,
            @RequestParam(name = "corridor_code", required = false) @Nullable String corridorCode,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(
                corridorUseCase.listCorridors(divisionCode, corridorCode, page, size));
    }
}
