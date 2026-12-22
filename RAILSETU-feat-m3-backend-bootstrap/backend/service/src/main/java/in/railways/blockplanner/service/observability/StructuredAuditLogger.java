package in.railways.blockplanner.service.observability;

import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.util.regex.Pattern;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

@Component
@NullMarked
public class StructuredAuditLogger implements ApplicationPorts.AuditEventPort {

    private static final Logger log = LoggerFactory.getLogger(StructuredAuditLogger.class);
    private static final Pattern BEARER_PATTERN =
            Pattern.compile("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+");
    private static final Pattern SECRET_KV_PATTERN =
            Pattern.compile("(?i)(password|secret|token|authorization)\\s*[:=]\\s*\\S+");

    @Override
    public void record(
            String eventType, String actorSubjectHash, String resourceId, String summary) {
        String correlationId = MDC.get("correlation_id");
        String safeSummary = redact(summary);
        log.info(
                "audit_event event_type={} actor_subject_hash={} resource_id={} correlation_id={} outcome=\"{}\"",
                eventType,
                actorSubjectHash,
                resourceId,
                correlationId != null ? correlationId : "none",
                safeSummary);
    }

    public static String redact(String raw) {
        if (raw == null) {
            return "";
        }
        String step1 = BEARER_PATTERN.matcher(raw).replaceAll("$1[REDACTED]");
        return SECRET_KV_PATTERN.matcher(step1).replaceAll("$1=[REDACTED]");
    }
}
