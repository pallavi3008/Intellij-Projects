package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.CorridorDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class CorridorUseCase {

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.CorridorQueryPort corridorQueryPort;

    public CorridorUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.CorridorQueryPort corridorQueryPort) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.corridorQueryPort = corridorQueryPort;
    }

    public CorridorDtos.CorridorPage listCorridors(
            @Nullable String divisionCode, @Nullable String corridorCode, int page, int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        if (corridorCode != null) {
            actor.requireCorridorScope(corridorCode);
        }
        ApplicationPorts.PageSlice<CorridorDtos.CorridorSummary> slice =
                corridorQueryPort.listCorridors(
                        divisionCode, corridorCode, actor.allowedCorridors(), page, size);
        return new CorridorDtos.CorridorPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }
}
