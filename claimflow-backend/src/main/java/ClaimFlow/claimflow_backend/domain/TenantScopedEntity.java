package ClaimFlow.claimflow_backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Base mapped superclass ensuring every business entity carries company_id
 * for strict multi-company tenant isolation (BRD Annexure A.2).
 */
@Getter
@Setter
@MappedSuperclass
public abstract class TenantScopedEntity {

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "company_id", nullable = false, length = 36, columnDefinition = "char(36)")
    private UUID companyId;
}
