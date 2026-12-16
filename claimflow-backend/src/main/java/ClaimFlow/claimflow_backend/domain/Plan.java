package ClaimFlow.claimflow_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "plan")
public class Plan extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_no", nullable = false, length = 64)
    private String planNo;

    @Column(name = "customer_name", nullable = false, length = 255)
    private String customerName;

    @Column(nullable = false, length = 20)
    private String mobile;

    @Column(length = 10)
    private String pincode;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(name = "raw_category", length = 100)
    private String rawCategory;

    @Column(name = "brand_model", length = 255)
    private String brandModel;

    @Column(name = "serial_no", length = 100)
    private String serialNo;

    @Column(name = "invoice_date")
    private LocalDate invoiceDate;

    @Column(name = "invoice_value_paise", nullable = false)
    private Long invoiceValuePaise = 0L;

    @Column(name = "plan_type", nullable = false, length = 30)
    private String planType;

    @Column(name = "raw_plan_type", length = 100)
    private String rawPlanType;

    @Column(name = "manufacturer_warranty_months", nullable = false)
    private Integer manufacturerWarrantyMonths = 12;

    @Column(name = "raw_plan_start")
    private LocalDate rawPlanStart;

    @Column(name = "raw_plan_end")
    private LocalDate rawPlanEnd;

    @Column(name = "coverage_start_date", nullable = false)
    private LocalDate coverageStartDate;

    @Column(name = "coverage_end_date", nullable = false)
    private LocalDate coverageEndDate;

    @Column(name = "retailer_name", length = 255)
    private String retailerName;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "total_paid_paise", nullable = false)
    private Long totalPaidPaise = 0L;

    @Column(name = "historical_paid_paise", nullable = false)
    private Long historicalPaidPaise = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_batch_id")
    private PlanImportBatch importBatch;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
