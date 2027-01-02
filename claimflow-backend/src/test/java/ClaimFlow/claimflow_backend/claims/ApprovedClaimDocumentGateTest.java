package ClaimFlow.claimflow_backend.claims;

import java.util.EnumMap;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static org.assertj.core.api.Assertions.*;

class ApprovedClaimDocumentGateTest {
    @Test
    void checksEveryConfiguredClaimType() {
        // Example rules for testing only, pending client confirmation.
        var rules = new EnumMap<ClaimDocumentChecklist.ClaimType,
                Set<ClaimDocumentChecklist.DocumentKind>>(ClaimDocumentChecklist.ClaimType.class);
        for (var type : ClaimDocumentChecklist.ClaimType.values()) {
            rules.put(type, Set.of(PURCHASE_INVOICE, SERIAL_PLATE_PHOTO, FAULT_PHOTO));
        }
        rules.put(ADLD, Set.of(PURCHASE_INVOICE, SERIAL_PLATE_PHOTO, DAMAGE_PHOTO));
        var gate = new ApprovedClaimDocumentGate(new ClaimDocumentChecklist(rules));
        for (var type : ClaimDocumentChecklist.ClaimType.values()) {
            assertThatThrownBy(() -> gate.requireCanLeaveApproved(type, Set.of(PURCHASE_INVOICE)))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("missing");
            assertThatCode(() -> gate.requireCanLeaveApproved(type, rules.get(type)))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void unconfirmedRulesRemainPending() {
        var gate = new ApprovedClaimDocumentGate(new ClaimDocumentChecklist(new EnumMap<>(
                ClaimDocumentChecklist.ClaimType.class)));
        assertThatThrownBy(() -> gate.requireCanLeaveApproved(EW, Set.of()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("pending confirmation");
    }
}
