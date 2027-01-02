package ClaimFlow.claimflow_backend.claims;

import ClaimFlow.claimflow_backend.loader.PlanSaleDateImporter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class CoolingOffIntegrationTest {
    @TestConfiguration static class FixedTime {
        @Bean @Primary Clock testClock() { return Clock.fixed(Instant.parse("2027-01-20T12:00:00Z"), ZoneOffset.UTC); }
    }
    @Autowired JdbcTemplate jdbc;
    @Autowired ClaimRegistrationService registration;
    @Autowired PlanSaleDateImporter importer;
    @Autowired CoolingOffReviewService reviews;
    @TempDir Path temp;
    private final String company = "company-a";

    @BeforeEach void setup() {
        jdbc.update("DELETE FROM cooling_off_audit");
        jdbc.update("DELETE FROM claim");
        jdbc.update("DELETE FROM claim_number_counter");
        jdbc.update("DELETE FROM plan");
        jdbc.update("DELETE FROM user_branch");
        jdbc.update("DELETE FROM branch");
        jdbc.update("INSERT INTO branch VALUES (1, 12, 'company-a', 'CHN')");
        jdbc.update("INSERT INTO user_branch VALUES ('company-a', 100, 1)");
        jdbc.update("""
                INSERT INTO plan (id, company_id, plan_no, plan_type, category, invoice_date, coverage_end_date, plan_sale_date)
                VALUES (10, 'company-a', 'P1', 'EXTENDED_WARRANTY', 'FRIDGE', DATE '2024-01-01', DATE '2028-01-01', DATE '2027-01-10')
                """);
    }

    private ClaimRegistrationService.RegistrationResult register(String type) {
        return registration.registerWithType(company, 1, 100, 10, LocalDate.of(2027, 1, 19), type, "TEST", "Test fault");
    }

    @Test void refusesHoldsAndPassesWithoutAffectingOtherTypes() {
        assertThat(register("BREAKDOWN").decision()).isEqualTo(CoolingOffPolicy.Decision.REFUSE);
        assertThat(register("DAMAGE").decision()).isEqualTo(CoolingOffPolicy.Decision.PASS);
        jdbc.update("UPDATE plan SET plan_sale_date = NULL WHERE id = 10");
        assertThat(register("BREAKDOWN").decision()).isEqualTo(CoolingOffPolicy.Decision.HOLD);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cooling_off_audit", Integer.class)).isEqualTo(2);
        assertThat(reviews.listForReview(company, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1))).hasSize(2);
        assertThatThrownBy(() -> registration.registerWithType(company, 1, 100, 10, LocalDate.now(), "", "TEST", "Fault"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test void importsOnlyMatchingPlansAndFlagsInvalidDates() throws Exception {
        Path file = temp.resolve("sales.csv");
        Files.writeString(file, "PLAN_NO,INVOICE_DT,PLAN_SALE_DATE\nP1,2024-01-01,invalid\nP2,2024-01-01,2027-01-10\n");
        var result = importer.importFile(company, file);
        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.reviewRequired()).hasSize(2);
        assertThat(jdbc.queryForObject("SELECT plan_sale_date FROM plan WHERE id = 10", LocalDate.class)).isNull();
    }

    @Test void rechecksHeldClaimAfterSaleDateIsCorrected() {
        jdbc.update("UPDATE plan SET plan_sale_date = NULL WHERE id = 10");
        var held = register("BREAKDOWN");
        jdbc.update("UPDATE plan SET plan_sale_date = DATE '2027-01-10' WHERE id = 10");
        assertThat(reviews.resolveHeld(company, held.claimNumber(), 100).decision()).isEqualTo(CoolingOffPolicy.Decision.REFUSE);
        assertThat(jdbc.queryForObject("SELECT current_stage FROM claim WHERE claim_number = ?", String.class, held.claimNumber()))
                .isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM cooling_off_audit WHERE reviewer = '100'", Integer.class)).isEqualTo(1);
    }
}
