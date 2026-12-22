package in.railways.blockplanner.service.application.usecase;

import org.springframework.http.HttpStatus;

public enum ApiErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "Invalid Request Input", "invalid-input"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Authentication Required", "unauthorized"),
    ROLE_NOT_ALLOWED(HttpStatus.FORBIDDEN, "Role or Scope Not Permitted", "role-not-allowed"),
    SEPARATION_OF_DUTIES_VIOLATION(
            HttpStatus.FORBIDDEN,
            "Separation of Duties Violation",
            "separation-of-duties-violation"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Resource Not Found", "resource-not-found"),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Idempotency Key Conflict", "idempotency-conflict"),
    STALE_REVISION(HttpStatus.CONFLICT, "Stale Plan Revision", "stale-revision"),
    STALE_SOURCE(HttpStatus.CONFLICT, "Stale Source Data", "stale-source"),
    APPROVAL_REQUIRED(HttpStatus.CONFLICT, "Plan Approval Required", "approval-required"),
    MAPPING_REQUIRED(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Unresolved External ID Mapping",
            "mapping-required"),
    POLICY_UNAPPROVED(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Policy Bundle Unapproved",
            "policy-unapproved"),
    POLICY_EXPIRED(
            HttpStatus.UNPROCESSABLE_CONTENT, "Policy Bundle Expired", "policy-expired"),
    MODEL_INVALID(
            HttpStatus.UNPROCESSABLE_CONTENT, "Optimization Model Invalid", "model-invalid"),
    INFEASIBLE(HttpStatus.UNPROCESSABLE_CONTENT, "Schedule Infeasible", "infeasible"),
    SOLVER_LIMIT(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Solver Budget Reached Without Proven Solution",
            "solver-limit"),
    VALIDATION_FAILED(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Independent Plan Validation Failed",
            "validation-failed"),
    HANDOFF_REJECTED(HttpStatus.BAD_GATEWAY, "External Handoff Rejected", "handoff-rejected"),
    HANDOFF_DISABLED(
            HttpStatus.SERVICE_UNAVAILABLE, "External Handoff Disabled", "handoff-disabled"),
    SOURCE_UNAVAILABLE(
            HttpStatus.SERVICE_UNAVAILABLE, "Source System Unavailable", "source-unavailable");

    private static final String ERROR_BASE_URI = "https://railsetu.sih26027.example/errors/";

    private final HttpStatus httpStatus;
    private final String title;
    private final String slug;

    ApiErrorCode(HttpStatus httpStatus, String title, String slug) {
        this.httpStatus = httpStatus;
        this.title = title;
        this.slug = slug;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }

    public String title() {
        return title;
    }

    public String typeUri() {
        return ERROR_BASE_URI + slug;
    }
}
