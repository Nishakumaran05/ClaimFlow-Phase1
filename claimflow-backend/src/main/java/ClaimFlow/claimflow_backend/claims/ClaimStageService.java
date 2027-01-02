package ClaimFlow.claimflow_backend.claims;

import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;
import ClaimFlow.claimflow_backend.claims.ClaimStageWorkflow.Stage;

/** Internal business operation for recording a validated stage change. */
@Service
public class ClaimStageService {
    private final JdbcTemplate jdbc;
    private final ClaimStageWorkflow workflow;

    public ClaimStageService(JdbcTemplate jdbc, ClaimStageWorkflow workflow) {
        this.jdbc = jdbc;
        this.workflow = workflow;
    }

    @Transactional
    public void changeStage(long companyId, long claimId, long changedBy, Stage next, String remarks) {
        var rows = jdbc.query("""
                SELECT c.status, p.plan_type FROM claim c
                LEFT JOIN customer_plan p ON p.id = c.customer_plan_id
                WHERE c.id = ? AND c.company_id = ? FOR UPDATE
                """, (rs, row) -> new ClaimRow(rs.getString("status"), rs.getString("plan_type")),
                claimId, companyId);
        if (rows.size() != 1) throw new IllegalArgumentException("Claim not found");
        var row = rows.getFirst();
        Stage current = "SUBMITTED".equals(row.status()) ? Stage.REGISTERED : Stage.valueOf(row.status());
        ClaimType type = null;
        Set<DocumentKind> documents = Set.of();
        if (current == Stage.APPROVED_REPAIR || current == Stage.APPROVED_REPLACEMENT) {
            try {
                type = ClaimType.valueOf(row.planType());
            } catch (IllegalArgumentException | NullPointerException ex) {
                throw new IllegalStateException("Claim type needs confirmation before advancing", ex);
            }
            documents = jdbc.queryForList("""
                    SELECT document_type FROM claim_document_record WHERE claim_id = ?
                    """, String.class, claimId).stream()
                    .map(DocumentKind::valueOf).collect(Collectors.toSet());
        }
        workflow.requireTransition(current, next, type, documents);
        jdbc.update("UPDATE claim SET status = ? WHERE id = ? AND company_id = ?",
                next.name(), claimId, companyId);
        jdbc.update("""
                INSERT INTO stage_history (claim_id, company_id, previous_stage, new_stage, changed_by, remarks)
                VALUES (?, ?, ?, ?, ?, ?)
                """, claimId, companyId, row.status(), next.name(), changedBy, remarks);
    }

    private record ClaimRow(String status, String planType) {}
}
