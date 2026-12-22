package in.railways.blockplanner.service.security;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.NullMarked;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Strictly non-production local development OIDC token decoder fallback.
 * Hard-excluded from the {@code prod} profile.
 */
@Configuration
@Profile("!prod")
@NullMarked
public class DevAuthConfig {

    private static final String DEV_TOKEN_PREFIX = "dev-ref.";

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder devJwtDecoder() {
        return token -> {
            if (token == null || !token.startsWith(DEV_TOKEN_PREFIX)) {
                throw new BadJwtException(
                        "Invalid non-production bearer token. Expected OIDC JWT or dev-ref token.");
            }
            String[] parts = token.substring(DEV_TOKEN_PREFIX.length()).split("~", -1);
            if (parts.length < 5) {
                throw new BadJwtException("Malformed dev-ref token.");
            }
            String subject = parts[0];
            List<String> roles = splitList(parts[1]);
            List<String> divisions = splitList(parts[2]);
            List<String> corridors = splitList(parts[3]);
            List<String> departments = splitList(parts[4]);

            Instant now = Instant.now();
            return Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .subject(subject)
                    .issuer("urn:railsetu:nonprod-dev-oidc")
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(3600))
                    .claim("roles", roles)
                    .claim("allowed_divisions", divisions)
                    .claim("allowed_corridors", corridors)
                    .claim("allowed_departments", departments)
                    .build();
        };
    }

    private static List<String> splitList(String raw) {
        if (raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split("\\+"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
