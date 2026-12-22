package in.railways.blockplanner.service.observability;

import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@NullMarked
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";
    public static final String BLOCK_PLANNER_MODE_HEADER = "X-BlockPlanner-Mode";
    public static final String CORRELATION_ID_ATTRIBUTE = "railsetu.correlationId";

    private final ApplicationPorts.RuntimeModePort runtimeModePort;

    public CorrelationIdFilter(ApplicationPorts.RuntimeModePort runtimeModePort) {
        this.runtimeModePort = runtimeModePort;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String rawHeader = request.getHeader(CORRELATION_ID_HEADER);
        String correlationId = resolveUuidOrGenerate(rawHeader);
        String mode = runtimeModePort.currentMode().name();
        request.setAttribute(CORRELATION_ID_ATTRIBUTE, correlationId);
        response.setHeader(CORRELATION_ID_HEADER, correlationId);
        response.setHeader(BLOCK_PLANNER_MODE_HEADER, mode);
        MDC.put("correlation_id", correlationId);
        MDC.put("runtime_mode", mode);
        MDC.put("actor_subject_hash", resolveSubjectHash());
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove("correlation_id");
            MDC.remove("runtime_mode");
            MDC.remove("actor_subject_hash");
        }
    }

    private static String resolveSubjectHash() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "anonymous";
        }
        return "sub_" + IdempotencyService.sha256Hex(auth.getName());
    }

    private static String resolveUuidOrGenerate(String candidate) {
        if (candidate != null && !candidate.isBlank()) {
            try {
                return UUID.fromString(candidate.trim()).toString();
            } catch (IllegalArgumentException ignored) {
                // Fall back to freshly generated UUID when client header is malformed.
            }
        }
        return UUID.randomUUID().toString();
    }
}
