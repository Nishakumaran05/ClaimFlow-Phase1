package ClaimFlow.claimflow_backend.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentProgress;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;


@RestController
@RequestMapping("/api/claims")
public class ClaimsController {

    private final JdbcTemplate jdbcTemplate;

    private final ClaimDocumentProgress documentProgress;

    public ClaimsController(JdbcTemplate jdbcTemplate, ClaimDocumentProgress documentProgress) {
        this.jdbcTemplate = jdbcTemplate;
        this.documentProgress = documentProgress;
    }

    @GetMapping
    public List<ClaimSummary> getClaims(
            @AuthenticationPrincipal ClaimFlowUserPrincipal user) {

        return jdbcTemplate.query("""
                SELECT c.id, c.claim_number, c.status, c.submitted_at, p.plan_type,
                       d.id AS document_id, d.document_type
                FROM claim c
                LEFT JOIN customer_plan p ON p.id = c.customer_plan_id
                LEFT JOIN claim_document_record d ON d.claim_id = c.id
                WHERE c.company_id = ?
                ORDER BY c.submitted_at DESC, c.id DESC
                """, rs -> {
            var rows = new LinkedHashMap<Long, ClaimRow>();
            while (rs.next()) {
                long id = rs.getLong("id");
                var row = rows.get(id);
                if (row == null) {
                    row = new ClaimRow(id, rs.getString("claim_number"), rs.getString("status"),
                            rs.getTimestamp("submitted_at").toLocalDateTime(), rs.getString("plan_type"));
                    rows.put(id, row);
                }
                if (rs.getObject("document_id") != null) {
                    row.documentCount++;
                    row.documents.add(DocumentKind.valueOf(rs.getString("document_type")));
                }
            }
            return rows.values().stream().map(row -> new ClaimSummary(row.id, row.number, row.status,
                    row.submittedAt, documentProgress.evaluate(row.planType, row.documentCount, row.documents)))
                    .toList();
        }, user.companyId());
    }

    private static final class ClaimRow {
        final long id;
        final String number;
        final String status;
        final LocalDateTime submittedAt;
        final String planType;
        final Set<DocumentKind> documents = new HashSet<>();
        int documentCount;

        ClaimRow(long id, String number, String status, LocalDateTime submittedAt, String planType) {
            this.id = id;
            this.number = number;
            this.status = status;
            this.submittedAt = submittedAt;
            this.planType = planType;
        }
    }
    public record ClaimSummary(
            long id,
            String claimNumber,
            String status,
            LocalDateTime submittedAt,
            ClaimDocumentProgress.Progress documentProgress) {}
}

