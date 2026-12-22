package in.railways.blockplanner.service.application.usecase;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PaginationValidator {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 200;

    private PaginationValidator() {}

    public static void validate(int page, int size) {
        List<ApiException.FieldErrorDetail> errors = new ArrayList<>();
        if (page < 0) {
            errors.add(new ApiException.FieldErrorDetail("page", "must be >= 0"));
        }
        if (size < 1 || size > MAX_SIZE) {
            errors.add(new ApiException.FieldErrorDetail("size", "must be between 1 and 200"));
        }
        if (!errors.isEmpty()) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT, "Invalid pagination parameters.", errors);
        }
    }
}
