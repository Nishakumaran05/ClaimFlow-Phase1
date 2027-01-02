package ClaimFlow.claimflow_backend.claims;

import java.util.Set;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

/** Checks the normal claim progression before a transition is recorded. */
public final class ClaimStageWorkflow {
    public enum Stage {
        REGISTERED, PARTNER_ASSIGNED, DIAGNOSED, ESTIMATE_SUBMITTED,
        APPROVED_REPAIR, APPROVED_REPLACEMENT, REJECTED,
        REPAIRED, VOUCHER_ISSUED, CUSTOMER_CONFIRMED, CLOSED
    }

    private final ApprovedClaimDocumentGate documents;

    public ClaimStageWorkflow(ApprovedClaimDocumentGate documents) {
        this.documents = documents;
    }

    public void requireTransition(Stage from, Stage to, ClaimType type, Set<DocumentKind> uploaded) {
        boolean allowed = switch (from) {
            case REGISTERED -> to == Stage.PARTNER_ASSIGNED;
            case PARTNER_ASSIGNED -> to == Stage.DIAGNOSED;
            case DIAGNOSED -> to == Stage.ESTIMATE_SUBMITTED;
            case ESTIMATE_SUBMITTED -> to == Stage.APPROVED_REPAIR
                    || to == Stage.APPROVED_REPLACEMENT || to == Stage.REJECTED;
            case APPROVED_REPAIR -> to == Stage.REPAIRED;
            case APPROVED_REPLACEMENT -> to == Stage.VOUCHER_ISSUED;
            case REPAIRED, VOUCHER_ISSUED -> to == Stage.CUSTOMER_CONFIRMED;
            case CUSTOMER_CONFIRMED -> to == Stage.CLOSED;
            case REJECTED, CLOSED -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("Claim cannot move from " + from + " to " + to);
        }
        if (from == Stage.APPROVED_REPAIR || from == Stage.APPROVED_REPLACEMENT) {
            documents.requireCanLeaveApproved(type, uploaded);
        }
    }
}
