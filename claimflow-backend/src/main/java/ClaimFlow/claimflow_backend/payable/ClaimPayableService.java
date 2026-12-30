package ClaimFlow.claimflow_backend.payable;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClaimPayableService {
    private final JdbcTemplate jdbc;

    public ClaimPayableService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private record Plan(long invoice, long paid, long historical, LocalDate invoiceDate,
                        LocalDate faultDate, String category) {}
    private record StoredLine(PayableCalculator.Line line, long storedAmount) {}

    @Transactional(readOnly = true)
    public PayableCalculator.Result calculate(long claimId, ClaimFlowUserPrincipal actor) {
        if (actor == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        List<Plan> plans = jdbc.query("""
                SELECT p.invoice_value_paise, p.total_paid_paise, p.historical_paid_paise,
                       p.invoice_date, c.date_of_fault, p.category
                FROM claim c JOIN plan p ON p.company_id = c.company_id AND p.id = c.plan_id
                WHERE c.company_id = ? AND c.id = ?
                  AND EXISTS (SELECT 1 FROM user_branch ub WHERE ub.company_id = c.company_id
                      AND ub.branch_id = c.branch_id AND ub.user_id = ?)
                  AND EXISTS (SELECT 1 FROM users u JOIN role r ON r.company_id = u.company_id AND r.id = u.role_id
                      WHERE u.company_id = c.company_id AND u.id = ? AND u.is_active = 1
                        AND (r.code <> 'SERVICE_PARTNER' OR EXISTS (
                            SELECT 1 FROM service_partner sp WHERE sp.company_id = c.company_id
                              AND sp.id = c.service_partner_id AND sp.primary_user_id = u.id)))
                """, (rs, n) -> new Plan(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                rs.getObject(4, LocalDate.class), rs.getObject(5, LocalDate.class), rs.getString(6)),
                actor.companyId(), claimId, actor.userId(), actor.userId());
        if (plans.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found.");
        Plan plan = plans.getFirst();
        if (plan.historical() < 0 || plan.paid() < plan.historical()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Plan payment history is inconsistent.");
        }
        if (plan.faultDate() == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Fault date is missing.");
        List<StoredLine> lines = jdbc.query("""
                SELECT l.line_number, l.line_type, l.quantity, l.unit_rate_paise, l.amount_paise,
                       (SELECT r.max_rate_paise FROM labour_rate_card r
                        WHERE r.company_id = l.company_id AND r.appliance_category = ?
                          AND r.labour_item = l.item_name AND r.is_active = 1
                          AND r.effective_from <= ? AND (r.effective_to IS NULL OR r.effective_to >= ?)
                        ORDER BY r.effective_from DESC, r.id DESC LIMIT 1) AS rate_cap
                FROM claim_estimate_line l WHERE l.company_id = ? AND l.claim_id = ?
                ORDER BY l.line_number
                """, (rs, n) -> new StoredLine(new PayableCalculator.Line(rs.getInt("line_number"),
                rs.getString("line_type"), rs.getLong("quantity"), rs.getLong("unit_rate_paise"),
                rs.getObject("rate_cap", Long.class)), rs.getLong("amount_paise")),
                plan.category(), plan.faultDate(), plan.faultDate(), actor.companyId(), claimId);
        try {
            for (StoredLine stored : lines) {
                if (Math.multiplyExact(stored.line().quantity(), stored.line().unitRatePaise()) != stored.storedAmount()) {
                    throw new IllegalArgumentException("Stored line amount does not match quantity times rate");
                }
            }
            return PayableCalculator.calculate(plan.invoice(), plan.paid(), plan.invoiceDate(), plan.faultDate(),
                    lines.stream().map(StoredLine::line).toList());
        } catch (IllegalArgumentException | ArithmeticException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Claim calculation data is invalid.", ex);
        }
    }
}
