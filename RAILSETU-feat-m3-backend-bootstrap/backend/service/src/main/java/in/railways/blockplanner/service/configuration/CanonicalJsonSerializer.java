package in.railways.blockplanner.service.configuration;

import org.springframework.stereotype.Component;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Deterministic Jackson 3 serializer for canonical request/snapshot hashing.
 * Kept separate from Spring MVC's auto-configured HTTP {@link JsonMapper} bean so Spring Boot 4
 * retains {@code ProblemDetail} RFC 9457 serialization mixins.
 */
@Component
public class CanonicalJsonSerializer {

    private final JsonMapper canonicalMapper;

    public CanonicalJsonSerializer() {
        this.canonicalMapper =
                JsonMapper.builder()
                        .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                        .build();
    }

    public String writeValueAsString(Object value) {
        return canonicalMapper.writeValueAsString(value);
    }

    public <T> T readValue(String json, Class<T> type) {
        return canonicalMapper.readValue(json, type);
    }
}
