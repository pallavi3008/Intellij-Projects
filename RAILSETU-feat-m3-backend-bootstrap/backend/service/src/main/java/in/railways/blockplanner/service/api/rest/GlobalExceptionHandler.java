package in.railways.blockplanner.service.api.rest;

import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import in.railways.blockplanner.service.observability.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@NullMarked
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(
            ApiException ex, HttpServletRequest request) {
        ProblemDetail detail =
                buildProblem(
                        ex.errorCode(),
                        ex.getMessage(),
                        request,
                        ex.fieldErrors());
        ResponseEntity.BodyBuilder builder =
                ResponseEntity.status(ex.errorCode().httpStatus())
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (ex.errorCode() == ApiErrorCode.SOURCE_UNAVAILABLE) {
            builder.header(HttpHeaders.RETRY_AFTER, "15");
        }
        return builder.body(detail);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiException.FieldErrorDetail> fields =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(
                                fe ->
                                        new ApiException.FieldErrorDetail(
                                                toSnakeCase(fe.getField()),
                                                fe.getDefaultMessage() != null
                                                        ? fe.getDefaultMessage()
                                                        : "invalid value"))
                        .toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(
                        buildProblem(
                                ApiErrorCode.INVALID_INPUT,
                                "Request body validation failed.",
                                request,
                                fields));
    }

    @ExceptionHandler({
        HandlerMethodValidationException.class,
        MethodArgumentTypeMismatchException.class,
        MissingRequestHeaderException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ProblemDetail> handleBadRequest(
            Exception ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(
                        buildProblem(
                                ApiErrorCode.INVALID_INPUT,
                                "Invalid request parameters, header, or JSON payload.",
                                request,
                                List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
            Exception ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "An internal service error occurred.");
        problem.setType(URI.create("https://railsetu.sih26027.example/errors/internal-error"));
        problem.setTitle("Internal Server Error");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("error_code", "INTERNAL_ERROR");
        problem.setProperty("correlation_id", resolveCorrelationId(request));
        problem.setProperty("timestamp_utc", Instant.now());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    private static ProblemDetail buildProblem(
            ApiErrorCode code,
            String detailMessage,
            HttpServletRequest request,
            List<ApiException.FieldErrorDetail> fieldErrors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.httpStatus(), detailMessage);
        problem.setType(URI.create(code.typeUri()));
        problem.setTitle(code.title());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("error_code", code.name());
        problem.setProperty("correlation_id", resolveCorrelationId(request));
        problem.setProperty("timestamp_utc", Instant.now());
        if (!fieldErrors.isEmpty()) {
            problem.setProperty("field_errors", fieldErrors);
        }
        return problem;
    }

    private static String resolveCorrelationId(HttpServletRequest request) {
        Object attr = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE);
        if (attr instanceof String correlationId && !correlationId.isBlank()) {
            return correlationId;
        }
        return UUID.randomUUID().toString();
    }

    private static String toSnakeCase(String field) {
        return field.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase();
    }
}
