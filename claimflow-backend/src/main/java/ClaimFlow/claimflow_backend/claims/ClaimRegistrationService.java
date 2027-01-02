package ClaimFlow.claimflow_backend.claims;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaimRegistrationService {
    public record RegistrationResult(String claimNumber, CoolingOffPolicy.Decision decision, String reason) {}
    private record Plan(String number, String type, String category, LocalDate invoice,
                        Integer manufacturerMonths, LocalDate end, LocalDate sale) {}
    private record Branch(long organisationId, String code) {}
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final LocalDate effectiveDate;

    public ClaimRegistrationService(JdbcTemplate jdbc, Clock clock,
            @Value("${cooling-off.effective-date:2027-01-01}") String effectiveDate) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.effectiveDate = LocalDate.parse(effectiveDate);
    }

    @Transactional
    public RegistrationResult registerWithType(String companyId, long branchId, long submittedBy,
            long planId, LocalDate faultDate, String claimType, String faultType, String faultDescription) {
        if (companyId == null || companyId.isBlank() || claimType == null || claimType.isBlank()
                || faultType == null || faultType.isBlank() || faultType.length() > 40
                || faultDescription == null || faultDescription.isBlank()) {
            throw new IllegalArgumentException("Company, claim type, fault type and description are required");
        }
        String type = claimType.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        if (!List.of("BREAKDOWN", "DAMAGE", "OTHER").contains(type)) {
            throw new IllegalArgumentException("Claim type must be BREAKDOWN, DAMAGE or OTHER");
        }
        List<Plan> plans = jdbc.query("""
                SELECT plan_no, plan_type, category, invoice_date, manufacturer_warranty_months,
                       coverage_end_date, plan_sale_date
                FROM plan WHERE id = ? AND company_id = ?
                """, (rs, n) -> new Plan(rs.getString("plan_no"), rs.getString("plan_type"), rs.getString("category"),
                rs.getObject("invoice_date", LocalDate.class), rs.getObject("manufacturer_warranty_months", Integer.class),
                rs.getObject("coverage_end_date", LocalDate.class), rs.getObject("plan_sale_date", LocalDate.class)),
                planId, companyId);
        if (plans.size() != 1) throw new IllegalArgumentException("Plan not found");
        Plan plan = plans.getFirst();
        LocalDate registered = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        var cooling = CoolingOffPolicy.evaluate(type, plan.type(), plan.invoice(), plan.sale(), registered, effectiveDate);
        ClaimCover.requireInForce(plan.type(), plan.category(), plan.invoice(), plan.manufacturerMonths(), plan.end(), faultDate);
        List<Branch> branches = jdbc.query("""
                SELECT b.organisation_id, b.code FROM branch b
                JOIN user_branch ub ON ub.company_id = b.company_id AND ub.branch_id = b.id
                WHERE b.id = ? AND b.company_id = ? AND ub.user_id = ?
                """, (rs, n) -> new Branch(rs.getLong("organisation_id"), rs.getString("code")),
                branchId, companyId, submittedBy);
        if (branches.size() != 1 || !branches.getFirst().code().matches("[A-Z0-9_]{1,50}")) {
            throw new IllegalArgumentException("Branch not available to the submitting user");
        }
        Branch branch = branches.getFirst();
        int year = registered.getYear();
        jdbc.update("""
                INSERT INTO claim_number_counter (branch_id, claim_year, last_number) VALUES (?, ?, 0)
                ON DUPLICATE KEY UPDATE last_number = last_number
                """, branchId, year);
        Long last = jdbc.queryForObject("""
                SELECT last_number FROM claim_number_counter WHERE branch_id = ? AND claim_year = ? FOR UPDATE
                """, Long.class, branchId, year);
        long next = Math.addExact(last, 1);
        jdbc.update("UPDATE claim_number_counter SET last_number = ? WHERE branch_id = ? AND claim_year = ?",
                next, branchId, year);
        String number = String.format(Locale.ROOT, "%d-%s-%04d-%06d", branch.organisationId(), branch.code(), year, next);
        String stage = switch (cooling.decision()) {
            case PASS -> "REGISTERED";
            case REFUSE -> "REJECTED";
            case HOLD -> "HELD_FOR_REVIEW";
        };
        jdbc.update("""
                INSERT INTO claim (claim_number, company_id, branch_id, plan_id, fault_type, fault_description,
                    date_of_fault, current_stage, created_by_user_id, updated_by_user_id, claim_type, registered_on)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, number, companyId, branchId, planId, faultType, faultDescription, faultDate, stage,
                submittedBy, submittedBy, type, registered);
        if (cooling.decision() != CoolingOffPolicy.Decision.PASS) {
            jdbc.update("""
                    INSERT INTO cooling_off_audit (company_id, plan_number, claim_number, registered_on, decision, reason, reviewer)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, companyId, plan.number(), number, registered, cooling.decision().name(), cooling.reason(), "SYSTEM");
        }
        return new RegistrationResult(number, cooling.decision(), cooling.reason());
    }
}
