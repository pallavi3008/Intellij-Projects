package in.railways.blockplanner.service.security;

import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import in.railways.blockplanner.service.observability.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
@NullMarked
public class ApiSecurityErrorHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final CanonicalJsonSerializer jsonSerializer;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;

    public ApiSecurityErrorHandlers(
            CanonicalJsonSerializer jsonSerializer,
            ApplicationPorts.RuntimeModePort runtimeModePort) {
        this.jsonSerializer = jsonSerializer;
        this.runtimeModePort = runtimeModePort;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException {
        writeProblem(
                request,
                response,
                ApiErrorCode.UNAUTHORIZED,
                "Bearer JWT is missing or failed signature/issuer verification.");
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        writeProblem(
                request,
                response,
                ApiErrorCode.ROLE_NOT_ALLOWED,
                "Actor lacks required role or scope for this resource.");
    }

    private void writeProblem(
            HttpServletRequest request,
            HttpServletResponse response,
            ApiErrorCode code,
            String detail)
            throws IOException {
        String correlationId = resolveCorrelationId(request);
        response.setStatus(code.httpStatus().value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        response.setHeader(
                CorrelationIdFilter.BLOCK_PLANNER_MODE_HEADER,
                runtimeModePort.currentMode().name());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", code.typeUri());
        body.put("title", code.title());
        body.put("status", code.httpStatus().value());
        body.put("detail", detail);
        body.put("instance", request.getRequestURI());
        body.put("error_code", code.name());
        body.put("correlation_id", correlationId);
        body.put("timestamp_utc", Instant.now().toString());
        response.getWriter().write(jsonSerializer.writeValueAsString(body));
    }

    private static String resolveCorrelationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE);
        if (attr instanceof String id && !id.isBlank()) {
            return id;
        }
        return UUID.randomUUID().toString();
    }
}
