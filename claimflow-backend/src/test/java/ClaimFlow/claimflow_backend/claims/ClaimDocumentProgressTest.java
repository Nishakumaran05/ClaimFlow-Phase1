package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static org.assertj.core.api.Assertions.*;

class ClaimDocumentProgressTest {
    @Test
    void pendingRulesDoNotShowACompleteChecklist() {
        var progress = new ClaimDocumentProgress(new ClaimWorkflowConfiguration.Rules(null));
        assertThat(progress.evaluate("EW", 2, Set.of(PURCHASE_INVOICE, FAULT_PHOTO)).state())
                .isEqualTo("PENDING_CONFIRMATION");
        assertThat(progress.evaluate(null, 0, Set.of()).state()).isEqualTo("PENDING_CONFIRMATION");
    }

    @Test
    void reportsMissingAndCompleteDocumentsForConfiguredRules() {
        var progress = new ClaimDocumentProgress(new ClaimWorkflowConfiguration.Rules(
                Map.of(EW, Set.of(PURCHASE_INVOICE, FAULT_PHOTO))));
        var missing = progress.evaluate("EW", 1, Set.of(PURCHASE_INVOICE));
        assertThat(missing.state()).isEqualTo("MISSING_DOCUMENTS");
        assertThat(missing.missing()).containsExactly(FAULT_PHOTO);
        assertThat(progress.evaluate("EW", 2, Set.of(PURCHASE_INVOICE, FAULT_PHOTO)).state())
                .isEqualTo("COMPLETE");
        assertThat(progress.evaluate("ADLD", 0, Set.of()).state()).isEqualTo("PENDING_CONFIRMATION");
    }
}
