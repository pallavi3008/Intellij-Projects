package in.railways.blockplanner.service.security;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@NullMarked
public class SecurityActorContextAdapter implements ApplicationPorts.ActorContextPort {

    @Override
    public ApplicationPorts.ActorPrincipal currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ApiException(
                    ApiErrorCode.UNAUTHORIZED,
                    "Authentication is required to access this resource.");
        }

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String rawSubject = jwt.getSubject() != null ? jwt.getSubject() : jwtAuth.getName();
            String subjectHash = "sub_" + IdempotencyService.sha256Hex(rawSubject);
            Set<String> roles = extractRoles(jwt, jwtAuth.getAuthorities());
            Set<String> divisions = extractStringClaimSet(jwt.getClaim("allowed_divisions"));
            Set<String> corridors = extractStringClaimSet(jwt.getClaim("allowed_corridors"));
            Set<ApiEnums.Department> departments =
                    extractDepartmentClaims(jwt.getClaim("allowed_departments"));
            return new ApplicationPorts.ActorPrincipal(
                    subjectHash, roles, divisions, corridors, departments);
        }

        String subjectHash = "sub_" + IdempotencyService.sha256Hex(authentication.getName());
        Set<String> roles = new LinkedHashSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                roles.add(name.substring("ROLE_".length()));
            }
        }
        return new ApplicationPorts.ActorPrincipal(
                subjectHash, roles, Set.of(), Set.of(), Set.of());
    }

    private static Set<String> extractRoles(
            Jwt jwt, Collection<? extends GrantedAuthority> authorities) {
        Set<String> roles = new LinkedHashSet<>(extractStringClaimSet(jwt.getClaim("roles")));
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof Map<?, ?> realmMap) {
            roles.addAll(extractStringClaimSet(realmMap.get("roles")));
        }
        for (GrantedAuthority authority : authorities) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                roles.add(name.substring("ROLE_".length()));
            }
        }
        return Set.copyOf(roles);
    }

    private static Set<String> extractStringClaimSet(Object claim) {
        if (claim instanceof Collection<?> values) {
            Set<String> out = new LinkedHashSet<>();
            for (Object value : values) {
                if (value != null && !value.toString().isBlank()) {
                    out.add(value.toString().trim());
                }
            }
            return Set.copyOf(out);
        }
        return Set.of();
    }

    private static Set<ApiEnums.Department> extractDepartmentClaims(Object claim) {
        Set<ApiEnums.Department> departments = new LinkedHashSet<>();
        for (String raw : extractStringClaimSet(claim)) {
            try {
                departments.add(ApiEnums.Department.valueOf(raw));
            } catch (IllegalArgumentException ignored) {
                // Unknown department claims are ignored rather than granting access.
            }
        }
        return Set.copyOf(departments);
    }
}
