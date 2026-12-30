package ClaimFlow.claimflow_backend.payable;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

class ClaimPayableServiceTest {
    private JdbcTemplate jdbc;
    private ClaimPayableService service;
    private final ClaimFlowUserPrincipal actor = new ClaimFlowUserPrincipal(7, "company-a", "test");

    @BeforeEach void setup() {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:payable;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute("CREATE TABLE plan (id BIGINT, company_id VARCHAR(36), invoice_value_paise BIGINT, total_paid_paise BIGINT, historical_paid_paise BIGINT, invoice_date DATE, category VARCHAR(50))");
        jdbc.execute("CREATE TABLE claim (id BIGINT, company_id VARCHAR(36), branch_id BIGINT, plan_id BIGINT, date_of_fault DATE, service_partner_id BIGINT)");
        jdbc.execute("CREATE TABLE user_branch (company_id VARCHAR(36), branch_id BIGINT, user_id BIGINT)");
        jdbc.execute("CREATE TABLE users (id BIGINT, company_id VARCHAR(36), role_id BIGINT, is_active BOOLEAN)");
        jdbc.execute("CREATE TABLE role (id BIGINT, company_id VARCHAR(36), code VARCHAR(50))");
        jdbc.execute("CREATE TABLE service_partner (id BIGINT, company_id VARCHAR(36), primary_user_id BIGINT)");
        jdbc.execute("CREATE TABLE claim_estimate_line (company_id VARCHAR(36), claim_id BIGINT, line_number INT, line_type VARCHAR(20), quantity INT, unit_rate_paise BIGINT, amount_paise BIGINT, item_name VARCHAR(255))");
        jdbc.execute("CREATE TABLE labour_rate_card (id BIGINT, company_id VARCHAR(36), appliance_category VARCHAR(50), labour_item VARCHAR(150), max_rate_paise BIGINT, effective_from DATE, effective_to DATE, is_active BOOLEAN)");
        jdbc.update("INSERT INTO plan VALUES (1, 'company-a', 1000000, 780000, 100000, ?, 'AC')", LocalDate.of(2020, 1, 1));
        jdbc.update("INSERT INTO claim VALUES (12, 'company-a', 4, 1, ?, NULL)", LocalDate.of(2023, 7, 1));
        jdbc.update("INSERT INTO user_branch VALUES ('company-a', 4, 7)");
        jdbc.update("INSERT INTO users VALUES (7, 'company-a', 1, TRUE)");
        jdbc.update("INSERT INTO role VALUES (1, 'company-a', 'CLAIMS_EXECUTIVE')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 12, 1, 'PART', 1, 180050, 180050, 'Part')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 12, 2, 'LABOUR', 1, 119950, 119950, 'Fit')");
        jdbc.update("INSERT INTO labour_rate_card VALUES (1, 'company-a', 'AC', 'Fit', 120000, ?, NULL, TRUE)", LocalDate.of(2020, 1, 1));
        service = new ClaimPayableService(jdbc);
    }

    @Test void calculatesFromStoredLinesAndPlan() {
        var result = service.calculate(12, actor);
        assertEquals("REPAIR", result.decision());
        assertEquals(2200, result.repairPayableRupees());
        assertEquals(1801, result.lines().get(0).payableRupees());
        assertEquals(399, result.lines().get(1).payableRupees());
        assertEquals("WITHIN_RATE_CARD", result.lines().get(1).rateReview());
    }

    @Test void deniesOtherCompaniesAndBranches() {
        for (var other : new ClaimFlowUserPrincipal[]{new ClaimFlowUserPrincipal(7, "company-b", "test"),
                new ClaimFlowUserPrincipal(8, "company-a", "test")}) {
            var ex = assertThrows(ResponseStatusException.class, () -> service.calculate(12, other));
            assertEquals(404, ex.getStatusCode().value());
        }
    }

    @Test void rejectsInconsistentStoredAmountsAndFlagsRateCard() {
        jdbc.update("UPDATE labour_rate_card SET max_rate_paise = 100000");
        assertTrue(service.calculate(12, actor).technicalReviewRequired());
        jdbc.update("UPDATE claim_estimate_line SET amount_paise = 1 WHERE line_number = 1");
        var ex = assertThrows(ResponseStatusException.class, () -> service.calculate(12, actor));
        assertEquals(409, ex.getStatusCode().value());
    }

    @Test void partnerCanOnlyReadAssignedClaims() {
        jdbc.update("UPDATE role SET code = 'SERVICE_PARTNER'");
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> service.calculate(12, actor)).getStatusCode().value());
        jdbc.update("INSERT INTO service_partner VALUES (3, 'company-a', 7)");
        jdbc.update("UPDATE claim SET service_partner_id = 3");
        assertEquals(2200, service.calculate(12, actor).repairPayableRupees());
    }

    @Test void threeReviewCasesThroughHttpUsingIsolatedH2() throws Exception {
        jdbc.update("INSERT INTO plan VALUES (2, 'company-a', 2000000, 0, 0, ?, 'AC')", LocalDate.of(2020, 1, 1));
        jdbc.update("INSERT INTO plan VALUES (3, 'company-a', 1500100, 200000, 0, ?, 'AC')", LocalDate.of(2020, 1, 1));
        jdbc.update("INSERT INTO claim VALUES (13, 'company-a', 4, 2, ?, NULL)", LocalDate.of(2021, 7, 1));
        jdbc.update("INSERT INTO claim VALUES (14, 'company-a', 4, 3, ?, NULL)", LocalDate.of(2022, 7, 1));
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 13, 1, 'PART', 1, 600000, 600000, 'Part')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 13, 2, 'LABOUR', 1, 120000, 120000, 'Fit')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 13, 3, 'LABOUR', 1, 80000, 80000, 'Fit')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 14, 1, 'PART', 1, 600000, 600000, 'Part')");
        jdbc.update("INSERT INTO claim_estimate_line VALUES ('company-a', 14, 2, 'LABOUR', 1, 100000, 100000, 'Fit')");
        var mvc = MockMvcBuilders.standaloneSetup(new ClaimPayableController(service))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver()).build();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(actor, null, java.util.List.of()));
        SecurityContextHolder.setContext(context);
        try {
            mvc.perform(get("/api/claims/13/payable")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.decision").value("REPAIR"))
                    .andExpect(jsonPath("$.repairPayableRupees").value(8000))
                    .andExpect(jsonPath("$.lines[0].payableRupees").value(6000))
                    .andExpect(jsonPath("$.lines[1].payableRupees").value(1200))
                    .andExpect(jsonPath("$.lines[2].payableRupees").value(800));
            mvc.perform(get("/api/claims/14/payable")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.decision").value("REPLACEMENT"))
                    .andExpect(jsonPath("$.voucherRupees").value(7751))
                    .andExpect(jsonPath("$.lines[0].payableRupees").value(0));
            mvc.perform(get("/api/claims/12/payable")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.decision").value("REPAIR"))
                    .andExpect(jsonPath("$.repairPayableRupees").value(2200))
                    .andExpect(jsonPath("$.lines[0].payableRupees").value(1801))
                    .andExpect(jsonPath("$.lines[1].payableRupees").value(399));
            System.out.println("Review case 1 - Ordinary repair: Rs. " + service.calculate(13, actor).repairPayableRupees() + " [PASS]");
            System.out.println("Review case 2 - Replacement voucher: Rs. " + service.calculate(14, actor).voucherRupees() + " [PASS]");
            System.out.println("Review case 3 - Capped repair: Rs. " + service.calculate(12, actor).repairPayableRupees() + " [PASS]");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
