package ClaimFlow.claimflow_backend.claims;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType.*;
import static ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind.*;
import static org.assertj.core.api.Assertions.*;

class ClaimDocumentChecklistTest {
    @Test
    void reportsOnlyMissingDocuments() {
        var checklist = new ClaimDocumentChecklist(Map.of(EW,
                Set.of(PURCHASE_INVOICE, SERIAL_PLATE_PHOTO, FAULT_PHOTO)));
        assertThat(checklist.missingDocuments(EW, Set.of(PURCHASE_INVOICE, SERIAL_PLATE_PHOTO)))
                .containsExactly(FAULT_PHOTO);
        assertThat(checklist.missingDocuments(EW,
                Set.of(PURCHASE_INVOICE, SERIAL_PLATE_PHOTO, FAULT_PHOTO))).isEmpty();
    }

    @Test
    void unconfirmedTypesCannotBeTreatedAsComplete() {
        var checklist = new ClaimDocumentChecklist(Map.of());
        for (var type : valuesOfClaimTypes()) {
            assertThatThrownBy(() -> checklist.missingDocuments(type, Set.of()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Test
    void requirementsCanBeChangedWithoutChangingTheRule() {
        var checklist = new ClaimDocumentChecklist(Map.of(ADLD, Set.of(DAMAGE_PHOTO)));
        assertThat(checklist.missingDocuments(ADLD, Set.of())).containsExactly(DAMAGE_PHOTO);
    }

    private ClaimDocumentChecklist.ClaimType[] valuesOfClaimTypes() {
        return ClaimDocumentChecklist.ClaimType.values();
    }
}
