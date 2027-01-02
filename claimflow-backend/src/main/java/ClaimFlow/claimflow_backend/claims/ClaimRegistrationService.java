package ClaimFlow.claimflow_backend.claims;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimRegistrationService {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public ClaimRegistrationService(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional
    public String register(long companyId, long branchId, long submittedBy,
                           long planId, LocalDate faultDate) {
        List<Plan> plans = jdbc.query("""
                SELECT id, plan_type, category, invoice_dt, manufacturer_warranty_months, plan_end
                FROM customer_plan WHERE id = ? AND company_id = ?
                """, (rs, row) -> new Plan(rs.getString("plan_type"), rs.getString("category"),
                rs.getObject("invoice_dt", LocalDate.class),
                rs.getObject("manufacturer_warranty_months", Integer.class),
                rs.getObject("plan_end", LocalDate.class)), planId, companyId);
        if (plans.size() != 1) {
            throw new IllegalArgumentException("Plan not found");
        }
        Plan plan = plans.getFirst();
        ClaimCover.requireInForce(plan.type(), plan.category(), plan.invoice(),
                plan.manufacturerMonths(), plan.end(), faultDate);
        Branch branch = jdbc.queryForObject("""
                SELECT organisation_id, code FROM branch
                WHERE id = ? AND company_id = ?
                """, (rs, row) -> new Branch(rs.getLong("organisation_id"), rs.getString("code")),
                branchId, companyId);
        if (branch == null || !branch.code().matches("[A-Z0-9]{1,50}")) {
            throw new IllegalArgumentException("Branch code must contain 1 to 50 uppercase letters or digits");
        }
        int year = Year.now(clock.withZone(ZoneOffset.UTC)).getValue();
        jdbc.update("""
                INSERT INTO claim_number_counter (branch_id, claim_year, last_number)
                VALUES (?, ?, 0)
                ON DUPLICATE KEY UPDATE last_number = last_number
                """, branchId, year);
        Long last = jdbc.queryForObject("""
                SELECT last_number FROM claim_number_counter
                WHERE branch_id = ? AND claim_year = ? FOR UPDATE
                """, Long.class, branchId, year);
        long next = Math.addExact(last, 1);
        jdbc.update("""
                UPDATE claim_number_counter SET last_number = ?
                WHERE branch_id = ? AND claim_year = ?
                """, next, branchId, year);
        String number = String.format(Locale.ROOT, "%d-%s-%04d-%06d", branch.organisationId(), branch.code(), year, next);
        jdbc.update("""
                INSERT INTO claim (claim_number, organisation_id, company_id, branch_id, submitted_by, customer_plan_id, fault_date)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, number, branch.organisationId(), companyId, branchId, submittedBy, planId, faultDate);
        return number;
    }

    private record Plan(String type, String category, LocalDate invoice, Integer manufacturerMonths, LocalDate end) {}

    private record Branch(long organisationId, String code) {}
}

