package ClaimFlow.claimflow_backend.controller;

import java.util.List;
import java.util.Map;

import ClaimFlow.claimflow_backend.security.ClaimFlowUserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
public class ClaimsController {

    private final JdbcTemplate jdbcTemplate;

    public ClaimsController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/{claimId}")
    public ResponseEntity<?> getClaimById(
            @PathVariable Long claimId,
            @AuthenticationPrincipal ClaimFlowUserPrincipal principal) {

        String sql = """
                SELECT id, claim_number, organisation_id, company_id,
                       status, appliance_name, issue_description, claim_amount
                FROM claim
                WHERE id = ?
                AND company_id = ?
                """;

        List<Map<String, Object>> claims = jdbcTemplate.queryForList(
                sql, claimId, principal.getCompanyId()
        );

        if (claims.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(claims.get(0));
    }
}