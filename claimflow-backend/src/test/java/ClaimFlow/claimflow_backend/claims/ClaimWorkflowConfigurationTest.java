package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import static ClaimFlow.claimflow_backend.claims.ClaimStageWorkflow.Stage.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static org.assertj.core.api.Assertions.*;

class ClaimWorkflowConfigurationTest {
    @Test
    void bindsExampleRulesWithoutEnablingProductionDefaults() {
        // Example values only. Client confirmation is pending.
        var source = new MapConfigurationPropertySource(Map.of(
                "claim.documents.required.ew[0]", "PURCHASE_INVOICE",
                "claim.documents.required.ew[1]", "FAULT_PHOTO",
                "claim.documents.required.ew2[0]", "SERIAL_PLATE_PHOTO",
                "claim.documents.required.ew3[0]", "FAULT_PHOTO",
                "claim.documents.required.adld[0]", "DAMAGE_PHOTO",
                "claim.documents.required.combo[0]", "PURCHASE_INVOICE"));
        var rules = new Binder(source).bind("claim.documents",
                Bindable.of(ClaimWorkflowConfiguration.Rules.class)).get();
        var workflow = new ClaimWorkflowConfiguration().claimStageWorkflow(rules);

        assertThat(rules.required()).containsKeys(EW, EW2, EW3, ADLD, COMBO);
        assertThatThrownBy(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED,
                EW, java.util.Set.of(PURCHASE_INVOICE))).hasMessageContaining("missing");
        assertThatCode(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED,
                EW, java.util.Set.of(PURCHASE_INVOICE, FAULT_PHOTO))).doesNotThrowAnyException();
    }

    @Test
    void noConfiguredRulesRemainPending() {
        var workflow = new ClaimWorkflowConfiguration().claimStageWorkflow(
                new ClaimWorkflowConfiguration.Rules(null));
        assertThatThrownBy(() -> workflow.requireTransition(APPROVED_REPAIR, REPAIRED,
                EW, java.util.Set.of())).hasMessageContaining("pending confirmation");
    }
}

