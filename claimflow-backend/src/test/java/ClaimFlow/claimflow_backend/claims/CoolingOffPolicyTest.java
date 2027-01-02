package ClaimFlow.claimflow_backend.claims;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static ClaimFlow.claimflow_backend.claims.CoolingOffPolicy.Decision.*;

class CoolingOffPolicyTest {
    private final LocalDate invoice = LocalDate.of(2026, 12, 1);
    private final LocalDate sale = LocalDate.of(2026, 12, 10);
    private final LocalDate effective = LocalDate.of(2027, 1, 1);

    @Test void checksBoundaryByRegistrationDate() {
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", sale, LocalDate.of(2026, 12, 31))).isEqualTo(PASS);
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", sale, sale.plusDays(29))).isEqualTo(REFUSE);
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", sale, sale.plusDays(30))).isEqualTo(PASS);
    }

    @Test void excludesOtherClaimsAndPlansPurchasedWithAppliance() {
        assertThat(check("DAMAGE", "EXTENDED_WARRANTY", null, effective)).isEqualTo(PASS);
        assertThat(check("BREAKDOWN", "DAMAGE_PROTECTION", null, effective)).isEqualTo(PASS);
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", invoice, effective)).isEqualTo(PASS);
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", invoice.minusDays(1), effective)).isEqualTo(PASS);
    }

    @Test void holdsMissingOrFutureDates() {
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", null, effective)).isEqualTo(HOLD);
        assertThat(check("BREAKDOWN", "EXTENDED_WARRANTY", effective.plusDays(1), effective)).isEqualTo(HOLD);
    }

    @Test void recognizesStoredExtendedWarrantyCodes() {
        for (String code : new String[]{"EW", "EW2", "EW3", "EW 3YR", "Extended Warranty 1 Yr", "Extended Warranty 2 Yr"}) {
            assertThat(check("BREAKDOWN", code, sale, effective)).isEqualTo(REFUSE);
        }
    }

    private CoolingOffPolicy.Decision check(String type, String plan, LocalDate saleDate, LocalDate registered) {
        return CoolingOffPolicy.evaluate(type, plan, invoice, saleDate, registered, effective).decision();
    }
}
