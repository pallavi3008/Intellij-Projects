package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.PolicyDtos;
import in.railways.blockplanner.service.api.rest.dto.SnapshotDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class SnapshotUseCase {

    private static final String SNAPSHOTS_PATH = "/api/v1/planning-snapshots";

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.PolicyQueryPort policyQueryPort;
    private final ApplicationPorts.ImportJobPort importJobPort;
    private final ApplicationPorts.SnapshotPort snapshotPort;
    private final ApplicationPorts.AuditEventPort auditEventPort;
    private final IdempotencyService idempotencyService;
    private final CanonicalJsonSerializer canonicalJsonSerializer;

    public SnapshotUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.PolicyQueryPort policyQueryPort,
            ApplicationPorts.ImportJobPort importJobPort,
            ApplicationPorts.SnapshotPort snapshotPort,
            ApplicationPorts.AuditEventPort auditEventPort,
            IdempotencyService idempotencyService,
            CanonicalJsonSerializer canonicalJsonSerializer) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.policyQueryPort = policyQueryPort;
        this.importJobPort = importJobPort;
        this.snapshotPort = snapshotPort;
        this.auditEventPort = auditEventPort;
        this.idempotencyService = idempotencyService;
        this.canonicalJsonSerializer = canonicalJsonSerializer;
    }

    public IdempotencyService.ExecutionResult<SnapshotDtos.PlanningSnapshotDetailResponse>
            createSnapshot(
                    @Nullable String idempotencyKey,
                    SnapshotDtos.PlanningSnapshotCreateRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("CORRIDOR_PLANNER", "DEPT_PLANNER");
        actor.requireCorridorScope(request.corridorCode());

        validateWindowAndTimezone(request);

        PolicyDtos.PolicySummary policy =
                policyQueryPort
                        .findPolicy(request.policyId(), request.policyVersion())
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Policy "
                                                        + request.policyId()
                                                        + " version "
                                                        + request.policyVersion()
                                                        + " was not found."));
        Instant now = Instant.now();
        if (runtimeModePort.isProduction()
                && policy.tier() != ApiEnums.PolicyTier.APPROVED) {
            throw new ApiException(
                    ApiErrorCode.POLICY_UNAPPROVED,
                    "Policy '"
                            + policy.policyId()
                            + "' has tier "
                            + policy.tier()
                            + " and cannot be used in prod.");
        }
        if (now.isBefore(policy.effectiveFromUtc()) || now.isAfter(policy.effectiveToUtc())) {
            throw new ApiException(
                    ApiErrorCode.POLICY_EXPIRED,
                    "Policy '"
                            + policy.policyId()
                            + "' is outside its effective validity window.");
        }

        ApplicationPorts.SourceFreshnessSnapshot freshness =
                importJobPort
                        .getLatestSourceFreshness(request.corridorCode())
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.SOURCE_UNAVAILABLE,
                                                "No source revisions available for corridor "
                                                        + request.corridorCode()
                                                        + "."));
        if (freshness.overallFreshness() == ApiEnums.FreshnessStatus.UNAVAILABLE) {
            throw new ApiException(
                    ApiErrorCode.SOURCE_UNAVAILABLE,
                    "Required source systems are unavailable for corridor "
                            + request.corridorCode()
                            + ".");
        }
        if (freshness.overallFreshness() == ApiEnums.FreshnessStatus.STALE
                && !request.allowStaleSourcesOrDefault()) {
            throw new ApiException(
                    ApiErrorCode.STALE_SOURCE,
                    "One or more source systems exceed freshness SLA for corridor "
                            + request.corridorCode()
                            + ".");
        }

        String contentHash =
                "sha256:"
                        + IdempotencyService.sha256Hex(
                                canonicalJsonSerializer.writeValueAsString(request)
                                        + "|"
                                        + canonicalJsonSerializer.writeValueAsString(freshness));

        return idempotencyService.executeRequired(
                "POST",
                SNAPSHOTS_PATH,
                idempotencyKey,
                request,
                201,
                snapshot -> "\"" + snapshot.contentHash() + "\"",
                SnapshotDtos.PlanningSnapshotDetailResponse.class,
                () -> {
                    SnapshotDtos.PlanningSnapshotDetailResponse created =
                            snapshotPort.createSnapshot(
                                    request,
                                    policy.tier(),
                                    freshness,
                                    contentHash,
                                    actor.subjectHash());
                    auditEventPort.record(
                            "SNAPSHOT_CREATED",
                            actor.subjectHash(),
                            created.snapshotId().toString(),
                            "Froze planning snapshot for "
                                    + request.corridorCode()
                                    + " ("
                                    + request.horizon()
                                    + ")");
                    return created;
                });
    }

    public SnapshotDtos.PlanningSnapshotPage listSnapshots(
            @Nullable String corridorCode,
            ApiEnums.@Nullable PlanningHorizon horizon,
            ApiEnums.@Nullable FreshnessStatus freshnessStatus,
            @Nullable Boolean isWhatIf,
            int page,
            int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        if (corridorCode != null) {
            actor.requireCorridorScope(corridorCode);
        }
        ApplicationPorts.PageSlice<SnapshotDtos.PlanningSnapshotDetailResponse> slice =
                snapshotPort.listSnapshots(
                        corridorCode,
                        horizon,
                        freshnessStatus,
                        isWhatIf,
                        actor.allowedCorridors(),
                        page,
                        size);
        return new SnapshotDtos.PlanningSnapshotPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }

    public SnapshotDtos.PlanningSnapshotDetailResponse getSnapshot(UUID snapshotId) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        SnapshotDtos.PlanningSnapshotDetailResponse snapshot =
                snapshotPort
                        .findSnapshot(snapshotId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Planning snapshot "
                                                        + snapshotId
                                                        + " was not found."));
        actor.requireCorridorScope(snapshot.corridorCode());
        return snapshot;
    }

    private static void validateWindowAndTimezone(
            SnapshotDtos.PlanningSnapshotCreateRequest request) {
        if (!request.windowEndUtc().isAfter(request.windowStartUtc())) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT,
                    "window_end_utc must be strictly after window_start_utc.",
                    List.of(
                            new ApiException.FieldErrorDetail(
                                    "window_end_utc", "must be strictly after window_start_utc")));
        }
        try {
            ZoneId.of(request.sourceTimezone());
        } catch (DateTimeException ex) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT,
                    "Invalid IANA source_timezone: " + request.sourceTimezone(),
                    List.of(
                            new ApiException.FieldErrorDetail(
                                    "source_timezone", "must be a valid IANA zone ID")));
        }
    }
}
