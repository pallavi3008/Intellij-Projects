package in.railways.blockplanner.service.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import in.railways.blockplanner.service.api.rest.CorridorController;
import in.railways.blockplanner.service.api.rest.GlobalExceptionHandler;
import in.railways.blockplanner.service.api.rest.ImportController;
import in.railways.blockplanner.service.api.rest.ReviewController;
import in.railways.blockplanner.service.api.rest.dto.ApiEnums;
import in.railways.blockplanner.service.application.port.ApplicationPorts;
import in.railways.blockplanner.service.application.review.ReviewPlanUseCase;
import in.railways.blockplanner.service.application.review.SeparationOfDutiesGuard;
import in.railways.blockplanner.service.application.usecase.CorridorUseCase;
import in.railways.blockplanner.service.application.usecase.IdempotencyService;
import in.railways.blockplanner.service.application.usecase.ImportJobUseCase;
import in.railways.blockplanner.service.application.usecase.ShortTransactionExecutor;
import in.railways.blockplanner.service.configuration.BlockPlannerProperties;
import in.railways.blockplanner.service.configuration.CanonicalJsonSerializer;
import in.railways.blockplanner.service.observability.CorrelationIdFilter;
import in.railways.blockplanner.service.outbox.HandoffController;
import in.railways.blockplanner.service.outbox.HandoffUseCase;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;

@WebMvcTest(
        controllers = {
            CorridorController.class,
            ImportController.class,
            ReviewController.class,
            HandoffController.class
        })
@Import({
    GlobalExceptionHandler.class,
    CorrelationIdFilter.class,
    CanonicalJsonSerializer.class,
    SecurityConfiguration.class,
    ApiSecurityErrorHandlers.class,
    DevAuthConfig.class,
    SecurityActorContextAdapter.class,
    CorridorUseCase.class,
    ImportJobUseCase.class,
    ReviewPlanUseCase.class,
    SeparationOfDutiesGuard.class,
    HandoffUseCase.class,
    IdempotencyService.class,
    ShortTransactionExecutor.class,
    SecurityWebMvcNegativeTest.TestPropsConfig.class
})
class SecurityWebMvcNegativeTest {

    @TestConfiguration
    static class TestPropsConfig {
        @Bean
        BlockPlannerProperties.HandoffProperties handoffProperties() {
            return new BlockPlannerProperties.HandoffProperties(false, "");
        }
    }

    @Autowired private MockMvc mockMvc;

    private RestTestClient restClient;

    @MockitoBean private ApplicationPorts.RuntimeModePort runtimeModePort;
    @MockitoBean private ApplicationPorts.CorridorQueryPort corridorQueryPort;
    @MockitoBean private ApplicationPorts.ImportJobPort importJobPort;
    @MockitoBean private ApplicationPorts.PolicyQueryPort policyQueryPort;
    @MockitoBean private ApplicationPorts.ReviewPort reviewPort;
    @MockitoBean private ApplicationPorts.IdempotencyPort idempotencyPort;
    @MockitoBean private ApplicationPorts.AuditEventPort auditEventPort;

    @BeforeEach
    void setUp() {
        when(runtimeModePort.currentMode()).thenReturn(ApiEnums.OperationalMode.NON_PRODUCTION_REFERENCE);
        when(idempotencyPort.find(any(), any(), any())).thenReturn(Optional.empty());
        restClient = RestTestClient.bindTo(mockMvc).build();
    }

    @Test
    void unauthenticatedAndInvalidBearerRequestsReturn401ProblemDetail() {
        restClient
                .get()
                .uri("/api/v1/corridors")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .valueEquals("X-BlockPlanner-Mode", "NON_PRODUCTION_REFERENCE")
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("UNAUTHORIZED");

        restClient
                .get()
                .uri("/api/v1/corridors")
                .header("Authorization", "Bearer invalid-token")
                .exchange()
                .expectStatus()
                .isUnauthorized()
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("UNAUTHORIZED");
    }

    @Test
    void wrongRoleAndOutOfScopeCorridorReturn403RoleNotAllowed() {
        String auditorToken = "Bearer dev-ref.auditor1~AUDITOR~DIV-REF~CORR-REF-W1~";
        restClient
                .post()
                .uri("/api/v1/import-jobs")
                .header("Authorization", auditorToken)
                .header("Idempotency-Key", "sec-neg-1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"source_system\":\"TMS\",\"corridor_code\":\"CORR-REF-W1\"}")
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("ROLE_NOT_ALLOWED");

        String scopedPlannerToken =
                "Bearer dev-ref.planner1~CORRIDOR_PLANNER~DIV-REF~CORR-REF-W1~ENGINEERING";
        restClient
                .get()
                .uri("/api/v1/corridors?corridor_code=CORR-OTHER")
                .header("Authorization", scopedPlannerToken)
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("ROLE_NOT_ALLOWED");
    }

    @Test
    void selfApprovalReturns403SeparationOfDutiesAndDisabledHandoffReturns503() {
        UUID planId = UUID.randomUUID();
        UUID revisionId = UUID.randomUUID();
        String creatorSubject = "approver-creator";
        String creatorHash = "sub_" + IdempotencyService.sha256Hex(creatorSubject);

        when(reviewPort.findReviewTarget(planId, revisionId))
                .thenReturn(
                        Optional.of(
                                new ApplicationPorts.ReviewTargetContext(
                                        planId,
                                        revisionId,
                                        "CORR-REF-W1",
                                        creatorHash,
                                        ApiEnums.ValidationStatus.PASSED,
                                        true,
                                        ApiEnums.ReviewStatus.PENDING_REVIEW,
                                        "POL-REF-CORR-W1",
                                        "1.0.0-ref",
                                        ApiEnums.FreshnessStatus.FRESH)));

        String selfApproverToken =
                "Bearer dev-ref." + creatorSubject + "~APPROVER~DIV-REF~CORR-REF-W1~";
        restClient
                .post()
                .uri("/api/v1/plans/{planId}/reviews", planId)
                .header("Authorization", selfApproverToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                        "{\"revision_id\":\""
                                + revisionId
                                + "\",\"decision\":\"APPROVE\",\"rationale\":\"Self approval attempt\"}")
                .exchange()
                .expectStatus()
                .isForbidden()
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("SEPARATION_OF_DUTIES_VIOLATION");

        restClient
                .post()
                .uri("/api/v1/plans/{planId}/handoffs", planId)
                .header("Authorization", selfApproverToken)
                .header("Idempotency-Key", "handoff-neg-1")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"revision_id\":\"" + revisionId + "\",\"target_system\":\"BDMS\"}")
                .exchange()
                .expectStatus()
                .isEqualTo(503)
                .expectHeader()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.error_code")
                .isEqualTo("HANDOFF_DISABLED");
    }
}
