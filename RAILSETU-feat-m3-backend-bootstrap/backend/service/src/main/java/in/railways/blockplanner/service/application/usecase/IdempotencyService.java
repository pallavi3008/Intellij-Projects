package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class IdempotencyService {

    private static final int MAX_KEY_LENGTH = 128;

    private final ApplicationPorts.IdempotencyPort idempotencyPort;
    private final ShortTransactionExecutor txExecutor;
    private final CanonicalJsonSerializer canonicalJsonSerializer;

    public IdempotencyService(
            ApplicationPorts.IdempotencyPort idempotencyPort,
            ShortTransactionExecutor txExecutor,
            CanonicalJsonSerializer canonicalJsonSerializer) {
        this.idempotencyPort = idempotencyPort;
        this.txExecutor = txExecutor;
        this.canonicalJsonSerializer = canonicalJsonSerializer;
    }

    public <T> ExecutionResult<T> executeRequired(
            String httpMethod,
            String requestPath,
            @Nullable String idempotencyKey,
            Object requestPayload,
            int createdHttpStatus,
            Function<T, @Nullable String> etagExtractor,
            Class<T> responseType,
            Supplier<T> action) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT,
                    "Missing required Idempotency-Key header.",
                    List.of(
                            new ApiException.FieldErrorDetail(
                                    "Idempotency-Key", "header is required")));
        }
        return executeInternal(
                httpMethod,
                requestPath,
                idempotencyKey.trim(),
                requestPayload,
                createdHttpStatus,
                etagExtractor,
                responseType,
                action);
    }

    public <T> ExecutionResult<T> executeOptional(
            String httpMethod,
            String requestPath,
            @Nullable String idempotencyKey,
            Object requestPayload,
            int createdHttpStatus,
            Function<T, @Nullable String> etagExtractor,
            Class<T> responseType,
            Supplier<T> action) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            T body = txExecutor.execute(action);
            return new ExecutionResult<>(createdHttpStatus, etagExtractor.apply(body), body);
        }
        return executeInternal(
                httpMethod,
                requestPath,
                idempotencyKey.trim(),
                requestPayload,
                createdHttpStatus,
                etagExtractor,
                responseType,
                action);
    }

    private <T> ExecutionResult<T> executeInternal(
            String httpMethod,
            String requestPath,
            String key,
            Object requestPayload,
            int createdHttpStatus,
            Function<T, @Nullable String> etagExtractor,
            Class<T> responseType,
            Supplier<T> action) {
        if (key.length() > MAX_KEY_LENGTH) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT,
                    "Idempotency-Key exceeds maximum length of 128 characters.",
                    List.of(
                            new ApiException.FieldErrorDetail(
                                    "Idempotency-Key", "must be at most 128 characters")));
        }
        String requestHash = sha256Hex(canonicalJsonSerializer.writeValueAsString(requestPayload));
        return txExecutor.execute(
                () -> {
                    Optional<ApplicationPorts.StoredIdempotencyRecord> existing =
                            idempotencyPort.find(httpMethod, requestPath, key);
                    if (existing.isPresent()) {
                        ApplicationPorts.StoredIdempotencyRecord record = existing.get();
                        if (!record.requestHash().equals(requestHash)) {
                            throw new ApiException(
                                    ApiErrorCode.IDEMPOTENCY_CONFLICT,
                                    "Idempotency-Key '"
                                            + key
                                            + "' was already used with a different request payload.");
                        }
                        T replayed =
                                canonicalJsonSerializer.readValue(
                                        record.responseJson(), responseType);
                        return new ExecutionResult<>(record.httpStatus(), record.etag(), replayed);
                    }
                    T created = action.get();
                    String etag = etagExtractor.apply(created);
                    String serialized = canonicalJsonSerializer.writeValueAsString(created);
                    idempotencyPort.save(
                            new ApplicationPorts.StoredIdempotencyRecord(
                                    httpMethod,
                                    requestPath,
                                    key,
                                    requestHash,
                                    createdHttpStatus,
                                    etag,
                                    serialized,
                                    Instant.now()));
                    return new ExecutionResult<>(createdHttpStatus, etag, created);
                });
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", ex);
        }
    }

    public record ExecutionResult<T>(int httpStatus, @Nullable String etag, T body) {}
}
