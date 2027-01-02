package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import ClaimFlow.claimflow_backend.controller.ClaimsController;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.transaction.TransactionalTestExecutionListener;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.EW;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static ClaimFlow.claimflow_backend.claims.ClaimStageWorkflow.Stage.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestExecutionListeners(listeners = {DependencyInjectionTestExecutionListener.class, TransactionalTestExecutionListener.class}, mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class ClaimStageServiceTest {
    @TestConfiguration
    static class ExampleRules {
        @Bean @Primary
        ClaimStageWorkflow testWorkflow() {
            return new ClaimStageWorkflow(new ApprovedClaimDocumentGate(
                    new ClaimDocumentChecklist(Map.of(EW, Set.of(PURCHASE_INVOICE, FAULT_PHOTO)))));
        }
    }

    @Autowired ClaimStageService service;
    @Autowired ClaimsController claimsController;
    @Autowired ClaimDocumentRecordService records;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void prepareClaim() {
        jdbc.update("""
                INSERT INTO customer_plan (id, company_id, plan_type) VALUES (901, 12, 'EW')
                """);
        jdbc.update("""
                INSERT INTO claim (id, claim_number, organisation_id, company_id, submitted_by,
                                   customer_plan_id, status)
                VALUES (901, 'TEST-STAGE-901', 12, 12, 100, 901, 'SUBMITTED')
                """);
    }

    @Test
    void recordsTransitionAndHistoryTogether() {
        service.changeStage(12, 901, 100, PARTNER_ASSIGNED, "Assigned");
        assertThat(jdbc.queryForObject("SELECT status FROM claim WHERE id = 901", String.class))
                .isEqualTo("PARTNER_ASSIGNED");
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM stage_history WHERE claim_id = 901 AND new_stage = 'PARTNER_ASSIGNED'
                """, Integer.class)).isEqualTo(1);
    }

    @Test
    void missingDocumentsLeaveStageUnchanged() {
        jdbc.update("UPDATE claim SET status = 'APPROVED_REPAIR' WHERE id = 901");
        assertThatThrownBy(() -> service.changeStage(12, 901, 100, REPAIRED, null))
                .hasMessageContaining("missing");
        assertThat(jdbc.queryForObject("SELECT status FROM claim WHERE id = 901", String.class))
                .isEqualTo("APPROVED_REPAIR");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stage_history WHERE claim_id = 901", Integer.class))
                .isZero();
    }


    @Test
    void claimListIncludesDocumentProgress() {
        records.record(12, 901, PURCHASE_INVOICE, "test-invoice");
        var claims = claimsController.getClaims(new ClaimFlowUserPrincipal(100, "12", "test@example.invalid"));
        var claim = claims.stream().filter(row -> row.id() == 901).findFirst().orElseThrow();
        assertThat(claim.documentProgress().recordedCount()).isEqualTo(1);
        assertThat(claim.documentProgress().state()).isEqualTo("PENDING_CONFIRMATION");
    }
    @Test
    void recordsOnlyForAnExistingClaim() {
        assertThatThrownBy(() -> records.record(12, 999, PURCHASE_INVOICE, "test-reference"))
                .hasMessageContaining("Claim not found");
        assertThatThrownBy(() -> records.record(12, 901, PURCHASE_INVOICE, " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
    @Test
    void completeDocumentsPermitTransition() {
        jdbc.update("UPDATE claim SET status = 'APPROVED_REPAIR' WHERE id = 901");
        for (String kind : Set.of("PURCHASE_INVOICE", "FAULT_PHOTO")) {
            records.record(12, 901, ClaimDocumentChecklist.DocumentKind.valueOf(kind), "test-" + kind);
        }
        service.changeStage(12, 901, 100, REPAIRED, null);
        assertThat(jdbc.queryForObject("SELECT status FROM claim WHERE id = 901", String.class))
                .isEqualTo("REPAIRED");
    }
}



