package ClaimFlow.claimflow_backend.stage;

import java.util.Map;
import java.util.Set;

import static ClaimFlow.claimflow_backend.stage.ClaimStage.*;

public final class StageTransitions {
    private static final Map<ClaimStage, Set<ClaimStage>> NEXT = Map.of(
            REGISTERED, Set.of(PARTNER_ASSIGNED, CANCELLED),
            PARTNER_ASSIGNED, Set.of(DIAGNOSED),
            DIAGNOSED, Set.of(ESTIMATE_SUBMITTED),
            ESTIMATE_SUBMITTED, Set.of(APPROVED_FOR_REPAIR, APPROVED_FOR_REPLACEMENT, REJECTED),
            APPROVED_FOR_REPAIR, Set.of(REPAIRED),
            APPROVED_FOR_REPLACEMENT, Set.of(VOUCHER_ISSUED),
            REPAIRED, Set.of(CUSTOMER_CONFIRMED),
            VOUCHER_ISSUED, Set.of(CUSTOMER_CONFIRMED),
            CUSTOMER_CONFIRMED, Set.of(CLOSED));

    private StageTransitions() {}

    public static boolean allows(ClaimStage from, ClaimStage to) {
        return from != null && to != null && NEXT.getOrDefault(from, Set.of()).contains(to);
    }
}
