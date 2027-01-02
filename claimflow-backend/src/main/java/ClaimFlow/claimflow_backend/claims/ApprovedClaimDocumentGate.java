package ClaimFlow.claimflow_backend.claims;

import java.util.Set;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

/** Business rule for leaving the approved stage (BRD R16). */
public final class ApprovedClaimDocumentGate {
    private final ClaimDocumentChecklist checklist;

    public ApprovedClaimDocumentGate(ClaimDocumentChecklist checklist) {
        this.checklist = checklist;
    }

    public void requireCanLeaveApproved(ClaimType type, Set<DocumentKind> uploaded) {
        var missing = checklist.missingDocuments(type, uploaded);
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Required documents are missing: " + missing);
        }
    }
}
