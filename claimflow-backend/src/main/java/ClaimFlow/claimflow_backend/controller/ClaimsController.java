package ClaimFlow.claimflow_backend.controller;

import java.time.LocalDateTime;
import java.util.List;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimsController {

    private final JdbcTemplate jdbcTemplate;

    public ClaimsController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public List<ClaimSummary> getClaims(@AuthenticationPrincipal ClaimFlowUserPrincipal user) {
        return jdbcTemplate.query(
                "SELECT id, claim_number, status, submitted_at FROM claim " +
                        "WHERE organisation_id = ? ORDER BY submitted_at DESC",
                (resultSet, rowNumber) -> new ClaimSummary(
                        resultSet.getLong("id"),
                        resultSet.getString("claim_number"),
                        resultSet.getString("status"),
                        resultSet.getTimestamp("submitted_at").toLocalDateTime()),
                user.organisationId());
    }

    public record ClaimSummary(long id, String claimNumber, String status, LocalDateTime submittedAt) {}
}
