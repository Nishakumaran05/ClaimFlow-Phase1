package ClaimFlow.claimflow_backend.claims;

import java.util.Set;
import org.springframework.stereotype.Component;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.ClaimType;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

@Component
public class ClaimDocumentProgress {
    private final ClaimWorkflowConfiguration.Rules rules;

    public ClaimDocumentProgress(ClaimWorkflowConfiguration.Rules rules) {
        this.rules = rules;
    }

    public record Progress(String state, int recordedCount, Set<DocumentKind> missing) {}

    public Progress evaluate(String planType, int recordedCount, Set<DocumentKind> recorded) {
        ClaimType type;
        try {
            type = ClaimType.valueOf(planType);
        } catch (IllegalArgumentException | NullPointerException ex) {
            return new Progress("PENDING_CONFIRMATION", recordedCount, Set.of());
        }
        if (rules.required() == null || !rules.required().containsKey(type)) {
            return new Progress("PENDING_CONFIRMATION", recordedCount, Set.of());
        }
        var missing = new ClaimDocumentChecklist(rules.required()).missingDocuments(type, recorded);
        return new Progress(missing.isEmpty() ? "COMPLETE" : "MISSING_DOCUMENTS", recordedCount, missing);
    }
}
