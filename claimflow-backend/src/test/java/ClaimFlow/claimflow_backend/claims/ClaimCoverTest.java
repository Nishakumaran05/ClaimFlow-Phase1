package ClaimFlow.claimflow_backend.claims;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class ClaimCoverTest {
    private final LocalDate invoice = LocalDate.of(2024, 1, 1);
    private final LocalDate end = LocalDate.of(2027, 12, 31);

    @Test
    void televisionUsesConfirmedManufacturerPeriod() {
        assertThatThrownBy(() -> ClaimCover.requireInForce("EXTENDED_WARRANTY", "TV",
                invoice, null, end, LocalDate.of(2026, 1, 1)))
                .hasMessage("Manufacturer warranty period must be confirmed");
        assertThatThrownBy(() -> ClaimCover.requireInForce("EXTENDED_WARRANTY", "TV",
                invoice, 24, end, LocalDate.of(2025, 12, 31)))
                .hasMessage("Plan was not in force on the date of fault");
        assertThatCode(() -> ClaimCover.requireInForce("EXTENDED_WARRANTY", "TV",
                invoice, 24, end, LocalDate.of(2026, 1, 1))).doesNotThrowAnyException();
    }

    @Test
    void damageProtectionIncludesInvoiceDayAndEndsBeforeAnniversary() {
        assertThatCode(() -> ClaimCover.requireInForce("DAMAGE_PROTECTION", "FRIDGE",
                invoice, null, end, invoice)).doesNotThrowAnyException();
        assertThatCode(() -> ClaimCover.requireInForce("DAMAGE_PROTECTION", "FRIDGE",
                invoice, null, end, LocalDate.of(2024, 12, 31))).doesNotThrowAnyException();
        assertThatThrownBy(() -> ClaimCover.requireInForce("DAMAGE_PROTECTION", "FRIDGE",
                invoice, null, end, LocalDate.of(2025, 1, 1)))
                .hasMessage("Plan was not in force on the date of fault");
    }

    @Test
    void extendedWarrantyIncludesLastDay() {
        assertThatCode(() -> ClaimCover.requireInForce("EXTENDED_WARRANTY", "FRIDGE",
                invoice, null, end, end)).doesNotThrowAnyException();
        assertThatThrownBy(() -> ClaimCover.requireInForce("EXTENDED_WARRANTY", "FRIDGE",
                invoice, null, end, end.plusDays(1)))
                .hasMessage("Plan was not in force on the date of fault");
    }
}
