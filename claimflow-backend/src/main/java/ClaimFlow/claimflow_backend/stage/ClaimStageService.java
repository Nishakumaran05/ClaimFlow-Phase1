package ClaimFlow.claimflow_backend.stage;

import java.util.List;
import java.util.Map;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static ClaimFlow.claimflow_backend.stage.ClaimStage.*;

@Service
public class ClaimStageService {
    private final JdbcTemplate jdbc;

    public ClaimStageService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record MoveRequest(ClaimStage stage, String reason, boolean sameFault) {}
    public record MoveResult(long claimId, ClaimStage stage) {}

    @Transactional
    public MoveResult move(long claimId, ClaimFlowUserPrincipal actor, MoveRequest request) {
        if (actor == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (request == null || request.stage() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A stage is required.");
        }
        String reason = request.reason() == null ? null : request.reason().trim();
        if (reason != null && reason.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reason exceeds 500 characters.");
        }

        // Lock the claim until both the update and history insert have committed.
        // Membership is checked using the authenticated user and company.
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.current_stage, c.branch_id,
                       CASE WHEN c.closed_at BETWEEN CURRENT_TIMESTAMP(6) - INTERVAL 30 DAY
                            AND CURRENT_TIMESTAMP(6) THEN 1 ELSE 0 END AS can_reopen
                FROM claim c
                WHERE c.company_id = ? AND c.id = ?
                  AND EXISTS (SELECT 1 FROM user_branch ub
                              WHERE ub.company_id = c.company_id
                                AND ub.branch_id = c.branch_id AND ub.user_id = ?)
                FOR UPDATE
                """, actor.companyId(), claimId, actor.userId());
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found.");
        }
        Map<String, Object> claim = rows.get(0);
        ClaimStage from;
        try {
            from = ClaimStage.valueOf((String) claim.get("current_stage"));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unknown current stage.");
        }
        ClaimStage to = request.stage();
        boolean reopening = from == CLOSED && to == REGISTERED;
        if (reopening) {
            if (((Number) claim.get("can_reopen")).intValue() != 1 || !request.sameFault()
                    || reason == null || reason.isBlank()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Reopening requires the same fault, a reason and closure within 30 days.");
            }
        } else if (!StageTransitions.allows(from, to)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stage move is not allowed.");
        }
        if ((to == REJECTED || to == CANCELLED) && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is required.");
        }

        long branchId = ((Number) claim.get("branch_id")).longValue();
        jdbc.update("""
                UPDATE claim SET current_stage = ?, updated_by_user_id = ?,
                    closed_at = CASE WHEN ? = 'CLOSED' THEN CURRENT_TIMESTAMP(6)
                                     WHEN ? = 'REGISTERED' THEN NULL ELSE closed_at END,
                    reopen_count = reopen_count + ?,
                    reopen_reason = CASE WHEN ? = 1 THEN ? ELSE reopen_reason END,
                    cancellation_reason = CASE WHEN ? = 'CANCELLED' THEN ? ELSE cancellation_reason END
                WHERE company_id = ? AND id = ?
                """, to.name(), actor.userId(), to.name(), to.name(), reopening ? 1 : 0,
                reopening ? 1 : 0, reason, to.name(), reason, actor.companyId(), claimId);
        jdbc.update("""
                INSERT INTO claim_stage_history
                    (company_id, claim_id, from_stage, to_stage, action_type,
                     changed_by_user_id, branch_id, changed_at, reason)
                VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP(6), ?)
                """, actor.companyId(), claimId, from.name(), to.name(),
                reopening ? "REOPEN" : "TRANSITION", actor.userId(), branchId, reason);
        return new MoveResult(claimId, to);
    }
}
