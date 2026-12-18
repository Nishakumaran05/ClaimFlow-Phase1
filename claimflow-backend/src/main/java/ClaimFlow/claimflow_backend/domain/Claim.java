package ClaimFlow.claimflow_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "claim")
public class Claim extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_number", nullable = false, length = 64)
    private String claimNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_partner_id")
    private ServicePartner servicePartner;

    @Column(name = "fault_type", nullable = false, length = 40)
    private String faultType;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "fault_description", nullable = false, columnDefinition = "text")
    private String faultDescription;

    @Column(name = "date_of_fault", nullable = false)
    private LocalDate dateOfFault;

    @Column(name = "reported_serial_no", length = 100)
    private String reportedSerialNo;

    @Column(name = "current_stage", nullable = false, length = 40)
    private String currentStage;

    @Column(name = "partner_override_reason", length = 500)
    private String partnerOverrideReason;

    @Column(name = "depreciated_value_paise")
    private Long depreciatedValuePaise;

    @Column(name = "estimate_total_paise")
    private Long estimateTotalPaise;

    @Column(name = "approved_amount_paise")
    private Long approvedAmountPaise;

    @Column(name = "voucher_amount_paise")
    private Long voucherAmountPaise;

    @Column(name = "is_ber", nullable = false)
    private Boolean isBer = Boolean.FALSE;

    @Column(name = "is_fourth_claim_in_12m", nullable = false)
    private Boolean isFourthClaimIn12m = Boolean.FALSE;

    @Column(name = "is_above_rate_card", nullable = false)
    private Boolean isAboveRateCard = Boolean.FALSE;

    @Column(name = "customer_confirmation_code", length = 32)
    private String customerConfirmationCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reopened_from_claim_id")
    private Claim reopenedFromClaim;

    @Column(name = "reopen_count", nullable = false)
    private Integer reopenCount = 0;

    @Column(name = "reopen_reason", length = 500)
    private String reopenReason;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "closed_at")
    private OffsetDateTime closedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdByUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "updated_by_user_id", nullable = false)
    private User updatedByUser;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();
}
