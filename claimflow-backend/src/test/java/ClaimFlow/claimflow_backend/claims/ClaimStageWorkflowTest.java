package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static ClaimFlow.claimflow_backend.claims.ClaimStageWorkflow.Stage.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static org.assertj.core.api.Assertions.*;

class ClaimStageWorkflowTest {
    private final ClaimStageWorkflow workflow = new ClaimStageWorkflow(
            new ApprovedClaimDocumentGate(new ClaimDocumentChecklist(
                    Map.of(EW, Set.of(PURCHASE_INVOICE, FAULT_PHOTO)))));

    @Test
    void blocksSkippingStages() {
        assertThatThrownBy(() -> workflow.requireTransition(REGISTERED, CLOSED, EW, Set.of()))
                .hasMessageContaining("cannot move");
    }

    @Test
    void requiresDocumentsAfterApproval() {
        assertThatThrownBy(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED,
                EW, Set.of(PURCHASE_INVOICE))).hasMessageContaining("missing");
        assertThatCode(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED,
                EW, Set.of(PURCHASE_INVOICE, FAULT_PHOTO))).doesNotThrowAnyException();
    }

    @Test
    void replacementAlsoChecksDocuments() {
        assertThatThrownBy(() -> workflow.requireTransition(APPROVED_REPLACEMENT, VOUCHER_ISSUED,
                EW, Set.of())).hasMessageContaining("missing");
    }

    @Test
    void pendingChecklistCannotAdvance() {
        assertThatThrownBy(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED, ADLD, Set.of()))
                .hasMessageContaining("pending confirmation");
    }

    @Test
    void permitsNormalEarlierStages() {
        assertThatCode(() -> workflow.requireTransition(REGISTERED, PARTNER_ASSIGNED, EW, Set.of()))
                .doesNotThrowAnyException();
    }
}
