package in.railways.blockplanner.service.security;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Component;

@Component
@NullMarked
public class ScopeAuthorizer {

    public void authorizeCorridorAndRole(
            ApplicationPorts.ActorPrincipal actor, String corridorCode, String... requiredRoles) {
        actor.requireAnyRole(requiredRoles);
        actor.requireCorridorScope(corridorCode);
    }

    public void authorizeDivision(ApplicationPorts.ActorPrincipal actor, String divisionCode) {
        if (!actor.allowedDivisions().contains("*")
                && !actor.allowedDivisions().contains(divisionCode)) {
            throw new ApiException(
                    ApiErrorCode.ROLE_NOT_ALLOWED,
                    "Actor is not authorized for division " + divisionCode + ".");
        }
    }

    public void authorizeDepartment(
            ApplicationPorts.ActorPrincipal actor, ApiEnums.Department department) {
        if (!actor.allowedDepartments().contains(department)) {
            throw new ApiException(
                    ApiErrorCode.ROLE_NOT_ALLOWED,
                    "Actor is not authorized for department " + department + ".");
        }
    }
}
