package ClaimFlow.claimflow_backend.claims;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ClaimFlow.claimflow_backend.claims.ClaimDocumentChecklist.DocumentKind;

/** Records a reference supplied by the document workflow. Does not upload files. */
@Service
public class ClaimDocumentRecordService {
    private final JdbcTemplate jdbc;

    public ClaimDocumentRecordService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void record(long companyId, long claimId, DocumentKind kind, String reference) {
        if (kind == null || reference == null || reference.isBlank() || reference.length() > 500) {
            throw new IllegalArgumentException("Document kind and a reference of up to 500 characters are required");
        }
        int inserted = jdbc.update("""
                INSERT INTO claim_document_record (claim_id, document_type, document_reference)
                SELECT id, ?, ? FROM claim WHERE id = ? AND company_id = ?
                """, kind.name(), reference, claimId, companyId);
        if (inserted != 1) throw new IllegalArgumentException("Claim not found");
    }
}
