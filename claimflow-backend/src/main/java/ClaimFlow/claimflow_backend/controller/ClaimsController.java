
package ClaimFlow.claimflow_backend.controller;

import java.time.LocalDateTime;
import java.util.List;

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

    public ClaimsController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public List<ClaimSummary> getClaims(
            @AuthenticationPrincipal ClaimFlowUserPrincipal user) {

        return jdbcTemplate.query(
                "SELECT id, claim_number, current_stage, created_at " +
                        "FROM claim WHERE company_id = ? " +
                        "ORDER BY created_at DESC",

                (rs, rowNumber) -> new ClaimSummary(
                        rs.getLong("id"),
                        rs.getString("claim_number"),
                        rs.getString("current_stage"),
                        rs.getTimestamp("created_at").toLocalDateTime()),

                user.companyId());
    }

    public record ClaimSummary(
            long id,
            String claimNumber,
            String status,
            LocalDateTime submittedAt) {}
}
