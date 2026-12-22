package in.railways.blockplanner.service.application.review;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.usecase.ApiErrorCode;
import in.railways.blockplanner.service.application.usecase.ApiException;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Component;

@Component
@NullMarked
public class SeparationOfDutiesGuard {

    private final ApplicationPorts.AuditEventPort auditEventPort;

    public SeparationOfDutiesGuard(ApplicationPorts.AuditEventPort auditEventPort) {
        this.auditEventPort = auditEventPort;
    }

    public void verifyApprovalAllowed(
            UUID revisionId,
            ApiEnums.ReviewDecision decision,
            String actorSubjectHash,
            String revisionCreatorSubjectHash) {
        if (decision == ApiEnums.ReviewDecision.APPROVE
                && actorSubjectHash.equals(revisionCreatorSubjectHash)) {
            auditEventPort.record(
                    "REVIEW_SOD_VIOLATION",
                    actorSubjectHash,
                    revisionId.toString(),
                    "Blocked self-approval attempt on revision " + revisionId);
            throw new ApiException(
                    ApiErrorCode.SEPARATION_OF_DUTIES_VIOLATION,
                    "Actor subject matches revision creator; independent approver signature is required.");
        }
    }
}
