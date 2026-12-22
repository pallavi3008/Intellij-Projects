package in.railways.blockplanner.service.application.usecase;

import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.api.rest.dto.ImportDtos;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@NullMarked
public class ImportJobUseCase {

    private static final String IMPORT_JOBS_PATH = "/api/v1/import-jobs";
    private static final String MAPPINGS_RESOLVE_PATH = "/api/v1/mappings/resolve";

    private final ApplicationPorts.ActorContextPort actorContextPort;
    private final ApplicationPorts.RuntimeModePort runtimeModePort;
    private final ApplicationPorts.ImportJobPort importJobPort;
    private final ApplicationPorts.AuditEventPort auditEventPort;
    private final IdempotencyService idempotencyService;

    public ImportJobUseCase(
            ApplicationPorts.ActorContextPort actorContextPort,
            ApplicationPorts.RuntimeModePort runtimeModePort,
            ApplicationPorts.ImportJobPort importJobPort,
            ApplicationPorts.AuditEventPort auditEventPort,
            IdempotencyService idempotencyService) {
        this.actorContextPort = actorContextPort;
        this.runtimeModePort = runtimeModePort;
        this.importJobPort = importJobPort;
        this.auditEventPort = auditEventPort;
        this.idempotencyService = idempotencyService;
    }

    public IdempotencyService.ExecutionResult<ImportDtos.ImportJobResponse> createImportJob(
            @Nullable String idempotencyKey, ImportDtos.ImportJobCreateRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("DATA_STEWARD", "CORRIDOR_PLANNER");
        actor.requireCorridorScope(request.corridorCode());

        return idempotencyService.executeRequired(
                "POST",
                IMPORT_JOBS_PATH,
                idempotencyKey,
                request,
                202,
                ignored -> null,
                ImportDtos.ImportJobResponse.class,
                () -> {
                    ImportDtos.ImportJobResponse created =
                            importJobPort.queueImportJob(request, actor.subjectHash());
                    auditEventPort.record(
                            "IMPORT_JOB_QUEUED",
                            actor.subjectHash(),
                            created.jobId().toString(),
                            "Queued import job for "
                                    + request.sourceSystem()
                                    + " on "
                                    + request.corridorCode());
                    return created;
                });
    }

    public ImportDtos.ImportJobResponse getImportJob(UUID jobId) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        ImportDtos.ImportJobResponse job =
                importJobPort
                        .findImportJob(jobId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Import job " + jobId + " was not found."));
        actor.requireCorridorScope(job.corridorCode());
        return job;
    }

    public ImportDtos.QuarantinedRecordPage listQuarantine(
            UUID jobId,
            ApiEnums.@Nullable QuarantineResolutionStatus resolutionStatus,
            int page,
            int size) {
        PaginationValidator.validate(page, size);
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("DATA_STEWARD", "CORRIDOR_PLANNER", "DEPT_PLANNER", "AUDITOR");

        ImportDtos.ImportJobResponse job =
                importJobPort
                        .findImportJob(jobId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ApiErrorCode.RESOURCE_NOT_FOUND,
                                                "Import job " + jobId + " was not found."));
        actor.requireCorridorScope(job.corridorCode());

        ApplicationPorts.PageSlice<ImportDtos.QuarantinedRecord> slice =
                importJobPort.listQuarantine(jobId, resolutionStatus, page, size);
        return new ImportDtos.QuarantinedRecordPage(
                runtimeModePort.currentMode(),
                slice.page(),
                slice.size(),
                slice.totalElements(),
                slice.totalPages(),
                slice.items());
    }

    public ImportDtos.MappingResolveResponse resolveMapping(
            @Nullable String idempotencyKey, ImportDtos.MappingResolveRequest request) {
        ApplicationPorts.ActorPrincipal actor = actorContextPort.currentActor();
        actor.requireAnyRole("DATA_STEWARD");
        actor.requireCorridorScope(request.corridorCode());

        if (request.effectiveToUtc() != null
                && !request.effectiveToUtc().isAfter(request.effectiveFromUtc())) {
            throw new ApiException(
                    ApiErrorCode.INVALID_INPUT,
                    "effective_to_utc must be strictly after effective_from_utc.",
                    List.of(
                            new ApiException.FieldErrorDetail(
                                    "effective_to_utc",
                                    "must be strictly after effective_from_utc")));
        }

        return idempotencyService
                .executeOptional(
                        "POST",
                        MAPPINGS_RESOLVE_PATH,
                        idempotencyKey,
                        request,
                        200,
                        ignored -> null,
                        ImportDtos.MappingResolveResponse.class,
                        () -> {
                            ImportDtos.MappingResolveResponse response =
                                    importJobPort.resolveMapping(request, actor.subjectHash());
                            auditEventPort.record(
                                    "MAPPING_RESOLVED",
                                    actor.subjectHash(),
                                    response.mappingId().toString(),
                                    "Resolved mapping "
                                            + request.externalId()
                                            + " -> "
                                            + request.canonicalId());
                            return response;
                        })
                .body();
    }
}
