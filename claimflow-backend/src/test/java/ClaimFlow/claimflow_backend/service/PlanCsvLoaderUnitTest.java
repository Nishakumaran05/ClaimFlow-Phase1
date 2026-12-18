package ClaimFlow.claimflow_backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlanCsvLoaderUnitTest {

    @Test
    void seededBcryptHashesMatchExpectedPasswords() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        assertThat(encoder.matches("Naveen@2026",
                "$2a$10$xjVrLmJ5EKq.NGXyLu9cZuPDVfjOgDe3f9pH56RcrY0No/23HmVV2")).isTrue();
        assertThat(encoder.matches("ClaimFlow@2026",
                "$2a$10$vjRWa8oOajzGVuCA.eTJDe8p3RdHGocvgZ37tvRUL60oWkzZDIHom")).isTrue();
    }

    @Test
    void parsesAllObservedCsvDateFormats() {
        assertThat(PlanCsvLoaderService.parseDate("05/02/25")).isEqualTo(LocalDate.of(2025, 2, 5));
        assertThat(PlanCsvLoaderService.parseDate("31-Oct-2025")).isEqualTo(LocalDate.of(2025, 10, 31));
        assertThat(PlanCsvLoaderService.parseDate("10-05-2024")).isEqualTo(LocalDate.of(2024, 5, 10));
        assertThat(PlanCsvLoaderService.parseDate("2026-01-28")).isEqualTo(LocalDate.of(2026, 1, 28));
    }

    @Test
    void parsesInvoiceValuesToWholePaiseWithoutFloatingPoint() {
        List<String> corrections = new ArrayList<>();
        assertThat(PlanCsvLoaderService.parseRupeesToPaise("33265.00", corrections)).isEqualTo(3326500L);
        assertThat(PlanCsvLoaderService.parseRupeesToPaise("14,430", corrections)).isEqualTo(1443000L);
        assertThat(PlanCsvLoaderService.parseRupeesToPaise("Rs.31288", corrections)).isEqualTo(3128800L);
        assertThat(PlanCsvLoaderService.parseRupeesToPaise("0", corrections)).isEqualTo(0L);
        assertThat(corrections).isNotEmpty();
    }

    @Test
    void normalizesCategoryAndPlanTypeAliases() {
        List<String> corrections = new ArrayList<>();
        assertThat(PlanCsvLoaderService.normalizeCategory("FRIDGE", corrections)).isEqualTo("REFRIGERATOR");
        assertThat(PlanCsvLoaderService.normalizeCategory("W/M", corrections)).isEqualTo("WASHING_MACHINE");
        assertThat(PlanCsvLoaderService.normalizeCategory("SPLIT AC", corrections)).isEqualTo("AIR_CONDITIONER");
        assertThat(PlanCsvLoaderService.normalizeCategory("LED TV", corrections)).isEqualTo("TELEVISION");
        assertThat(PlanCsvLoaderService.normalizeCategory("Phone", corrections)).isEqualTo("MOBILE");

        assertThat(PlanCsvLoaderService.normalizePlanType("Extended Warranty 2 Yr", corrections)).isEqualTo("EW2");
        assertThat(PlanCsvLoaderService.normalizePlanType("EW+ADLD", corrections)).isEqualTo("COMBO");
    }
}
