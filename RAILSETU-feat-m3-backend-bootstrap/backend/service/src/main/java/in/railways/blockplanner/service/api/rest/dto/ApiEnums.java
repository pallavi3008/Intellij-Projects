package in.railways.blockplanner.service.api.rest.dto;

public final class ApiEnums {

    private ApiEnums() {}

    public enum OperationalMode {
        NON_PRODUCTION_REFERENCE,
        PRODUCTION
    }

    public enum SourceSystem {
        TMS,
        SMMS,
        TDMS,
        COA,
        BDMS
    }

    public enum Department {
        ENGINEERING,
        ST,
        TRD
    }

    public enum PlanningHorizon {
        WEEKLY,
        MONTHLY
    }

    public enum PolicyTier {
        APPROVED,
        REFERENCE_UNAPPROVED
    }

    public enum FreshnessStatus {
        FRESH,
        STALE,
        UNAVAILABLE
    }

    public enum ImportJobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        COMPLETED_WITH_QUARANTINE,
        FAILED
    }

    public enum QuarantineResolutionStatus {
        OPEN,
        RESOLVED,
        SUPPRESSED
    }

    public enum CanonicalEntityType {
        CORRIDOR_SECTION,
        OHE_ELEMENTARY_SECTION,
        INTERLOCKING_ZONE,
        ASSET,
        MAINTENANCE_TASK
    }

    public enum PlanJobStatus {
        QUEUED,
        RUNNING,
        OPTIMAL,
        FEASIBLE,
        INFEASIBLE,
        MODEL_INVALID,
        UNKNOWN,
        CANCELLED,
        FAILED
    }

    public enum SolverStatus {
        OPTIMAL,
        FEASIBLE,
        INFEASIBLE,
        MODEL_INVALID,
        UNKNOWN
    }

    public enum ValidationStatus {
        PASSED,
        FAILED,
        UNKNOWN
    }

    public enum ReviewStatus {
        PENDING_REVIEW,
        APPROVED,
        REJECTED,
        REVISION_REQUESTED
    }

    public enum ReviewDecision {
        APPROVE,
        REJECT,
        REQUEST_REVISION
    }

    public enum RevisionOrigin {
        SOLVER,
        MANUAL_EDIT
    }
}
