package ClaimFlow.claimflow_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "plan_import_row_report")
public class PlanImportRowReport extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private PlanImportBatch batch;

    @Column(name = "csv_row_number", nullable = false)
    private Integer rowNumber;

    @Column(name = "plan_no", length = 64)
    private String planNo;

    @Column(nullable = false, length = 40)
    private String outcome;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "reason_or_correction", columnDefinition = "text")
    private String reasonOrCorrection;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
