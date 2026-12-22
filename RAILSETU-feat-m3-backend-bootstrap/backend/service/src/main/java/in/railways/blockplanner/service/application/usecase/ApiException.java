package in.railways.blockplanner.service.application.usecase;

import java.util.List;

public class ApiException extends RuntimeException {

    private final ApiErrorCode errorCode;
    private final List<FieldErrorDetail> fieldErrors;

    public ApiException(ApiErrorCode errorCode, String detail) {
        this(errorCode, detail, List.of());
    }

    public ApiException(
            ApiErrorCode errorCode, String detail, List<FieldErrorDetail> fieldErrors) {
        super(detail);
        this.errorCode = errorCode;
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public ApiErrorCode errorCode() {
        return errorCode;
    }

    public List<FieldErrorDetail> fieldErrors() {
        return fieldErrors;
    }

    public record FieldErrorDetail(String field, String message) {}
}
