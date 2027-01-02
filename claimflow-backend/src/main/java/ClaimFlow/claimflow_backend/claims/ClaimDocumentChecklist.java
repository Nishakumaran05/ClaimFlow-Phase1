package ClaimFlow.claimflow_backend.claims;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Business checklist rules. A missing entry means the client has not confirmed it. */
public final class ClaimDocumentChecklist {
    public enum ClaimType { EW, EW2, EW3, ADLD, COMBO }
    public enum DocumentKind { PURCHASE_INVOICE, SERIAL_PLATE_PHOTO, FAULT_PHOTO, DAMAGE_PHOTO }

    private final Map<ClaimType, Set<DocumentKind>> requirements;

    public ClaimDocumentChecklist(Map<ClaimType, Set<DocumentKind>> requirements) {
        var copy = new EnumMap<ClaimType, Set<DocumentKind>>(ClaimType.class);
        requirements.forEach((type, documents) -> {
            if (documents.isEmpty()) {
                throw new IllegalArgumentException("A confirmed checklist must contain documents");
            }
            copy.put(type, Set.copyOf(documents));
        });
        this.requirements = Map.copyOf(copy);
    }

    public Set<DocumentKind> missingDocuments(ClaimType type, Set<DocumentKind> uploaded) {
        Set<DocumentKind> required = requirements.get(type);
        if (required == null) {
            throw new IllegalStateException("Document checklist is pending confirmation for " + type);
        }
        var missing = new HashSet<>(required);
        missing.removeAll(uploaded);
        return Set.copyOf(missing);
    }
}
