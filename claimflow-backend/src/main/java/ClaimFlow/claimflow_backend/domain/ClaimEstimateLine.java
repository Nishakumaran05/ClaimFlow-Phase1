package ClaimFlow.claimflow_backend.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "claim_estimate_line")
public class ClaimEstimateLine extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;

    @Column(name = "item_name", nullable = false, length = 255)
    private String itemName;

    @Column(name = "line_type", nullable = false, length = 20)
    private String lineType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_rate_paise", nullable = false)
    private Long unitRatePaise;

    @Column(name = "amount_paise", nullable = false)
    private Long amountPaise;

    @Column(name = "approved_amount_paise")
    private Long approvedAmountPaise;

    @Column(name = "exceeds_rate_card", nullable = false)
    private Boolean exceedsRateCard = Boolean.FALSE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdByUser;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}
