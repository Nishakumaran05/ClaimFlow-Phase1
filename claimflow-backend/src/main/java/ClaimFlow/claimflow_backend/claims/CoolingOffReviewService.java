package ClaimFlow.claimflow_backend.claims;

import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Internal, company-scoped review and audit operations for authorised staff. */
@Service
public class CoolingOffReviewService {
    public record ReviewItem(String planNumber, String claimNumber, LocalDate registeredOn,
                             String claimType, String stage) {}
    private final JdbcTemplate jdbc;
    private final LocalDate effectiveDate;
    public CoolingOffReviewService(JdbcTemplate jdbc, @Value("${cooling-off.effective-date:2027-01-01}") String effectiveDate) {
        this.jdbc = jdbc;
        this.effectiveDate = LocalDate.parse(effectiveDate);
    }

    private record Held(String plan, String type, String planType, String category, Integer months,
                        LocalDate invoice, LocalDate sale, LocalDate end, LocalDate fault, LocalDate registered) {}

    /** Recheck a held claim after an authorised reviewer has corrected the plan data. */
    @Transactional
    public CoolingOffPolicy.Result resolveHeld(String companyId, String claimNumber, long reviewerId) {
        List<Held> rows = jdbc.query("""
                SELECT p.plan_no, c.claim_type, p.plan_type, p.category, p.manufacturer_warranty_months,
                       p.invoice_date, p.plan_sale_date, p.coverage_end_date, c.date_of_fault, c.registered_on
                FROM claim c JOIN plan p ON p.id = c.plan_id AND p.company_id = c.company_id
                WHERE c.company_id = ? AND c.claim_number = ? AND c.current_stage = 'HELD_FOR_REVIEW' FOR UPDATE
                """, (rs, n) -> new Held(rs.getString("plan_no"), rs.getString("claim_type"), rs.getString("plan_type"),
                rs.getString("category"), rs.getObject("manufacturer_warranty_months", Integer.class),
                rs.getObject("invoice_date", LocalDate.class), rs.getObject("plan_sale_date", LocalDate.class),
                rs.getObject("coverage_end_date", LocalDate.class), rs.getObject("date_of_fault", LocalDate.class),
                rs.getObject("registered_on", LocalDate.class)), companyId, claimNumber);
        if (rows.size() != 1) throw new IllegalArgumentException("Held claim not found");
        Held held = rows.getFirst();
        Integer permitted = jdbc.queryForObject("""
                SELECT COUNT(*) FROM claim c JOIN user_branch ub
                  ON ub.company_id = c.company_id AND ub.branch_id = c.branch_id
                WHERE c.company_id = ? AND c.claim_number = ? AND ub.user_id = ?
                """, Integer.class, companyId, claimNumber, reviewerId);
        if (permitted == null || permitted != 1) throw new IllegalArgumentException("Reviewer cannot access this branch");
        if (held.type() == null || held.registered() == null || held.plan() == null) {
            throw new IllegalStateException("Claim details require manual correction");
        }
        ClaimCover.requireInForce(held.planType(), held.category(), held.invoice(), held.months(), held.end(), held.fault());
        var result = CoolingOffPolicy.evaluate(held.type(), held.planType(), held.invoice(), held.sale(), held.registered(), effectiveDate);
        if (result.decision() != CoolingOffPolicy.Decision.HOLD) {
            String stage = result.decision() == CoolingOffPolicy.Decision.REFUSE ? "REJECTED" : "REGISTERED";
            jdbc.update("UPDATE claim SET current_stage = ?, updated_by_user_id = ? WHERE company_id = ? AND claim_number = ?",
                    stage, reviewerId, companyId, claimNumber);
        }
        recordDecision(companyId, claimNumber, held.registered(), held.plan(), result.decision().name(), result.reason(), Long.toString(reviewerId));
        return result;
    }

    /** Includes unclassified historical claims so they can be checked manually. */
    public List<ReviewItem> listForReview(String companyId, LocalDate from, LocalDate untilExclusive) {
        if (from == null || untilExclusive == null || !from.isBefore(untilExclusive)) {
            throw new IllegalArgumentException("A valid review date range is required");
        }
        return jdbc.query("""
                SELECT p.plan_no, c.claim_number, COALESCE(c.registered_on, DATE(c.created_at)) AS reg_date,
                       c.claim_type, c.current_stage
                FROM claim c LEFT JOIN plan p
                  ON p.id = c.plan_id AND p.company_id = c.company_id
                WHERE c.company_id = ? AND COALESCE(c.registered_on, DATE(c.created_at)) >= ?
                  AND COALESCE(c.registered_on, DATE(c.created_at)) < ?
                  AND (c.claim_type IS NULL OR UPPER(c.claim_type) = 'BREAKDOWN')
                ORDER BY reg_date, c.claim_number
                """, (rs, n) -> new ReviewItem(rs.getString("plan_no"), rs.getString("claim_number"),
                rs.getObject("reg_date", LocalDate.class), rs.getString("claim_type"), rs.getString("current_stage")),
                companyId, from, untilExclusive);
    }

    /** Append an audit entry after an authorised reviewer makes a decision. */
    @Transactional
    public void recordDecision(String companyId, String claimNumber, LocalDate registeredOn,
                               String planNumber, String decision, String reason, String reviewer) {
        if (claimNumber == null || claimNumber.isBlank() || planNumber == null || planNumber.isBlank()
                || registeredOn == null || reviewer == null || reviewer.isBlank() || reviewer.length() > 100
                || reason == null || reason.isBlank() || reason.length() > 500
                || decision == null || !List.of("PASS", "REFUSE", "HOLD").contains(decision)) {
            throw new IllegalArgumentException("Complete review details are required");
        }
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM claim WHERE company_id = ? AND claim_number = ?",
                Integer.class, companyId, claimNumber);
        if (count == null || count != 1) throw new IllegalArgumentException("Claim not found");
        jdbc.update("""
                INSERT INTO cooling_off_audit (company_id, plan_number, claim_number, registered_on, decision, reason, reviewer)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, companyId, planNumber, claimNumber, registeredOn, decision, reason, reviewer);
    }
}
