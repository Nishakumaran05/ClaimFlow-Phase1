package ClaimFlow.claimflow_backend.stage;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static ClaimFlow.claimflow_backend.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;

class StageTransitionsTest {
    @Test
    void permitsOnlyTheDocumentedNormalMoves() {
        Set<String> allowed = Set.of(
                "REGISTERED:PARTNER_ASSIGNED", "REGISTERED:CANCELLED",
                "PARTNER_ASSIGNED:DIAGNOSED", "DIAGNOSED:ESTIMATE_SUBMITTED",
                "ESTIMATE_SUBMITTED:APPROVED_FOR_REPAIR",
                "ESTIMATE_SUBMITTED:APPROVED_FOR_REPLACEMENT", "ESTIMATE_SUBMITTED:REJECTED",
                "APPROVED_FOR_REPAIR:REPAIRED", "APPROVED_FOR_REPLACEMENT:VOUCHER_ISSUED",
                "REPAIRED:CUSTOMER_CONFIRMED", "VOUCHER_ISSUED:CUSTOMER_CONFIRMED",
                "CUSTOMER_CONFIRMED:CLOSED");
        for (ClaimStage from : ClaimStage.values()) {
            for (ClaimStage to : ClaimStage.values()) {
                assertEquals(allowed.contains(from + ":" + to), StageTransitions.allows(from, to),
                        from + " -> " + to);
            }
        }
        assertFalse(StageTransitions.allows(null, REGISTERED));
        assertFalse(StageTransitions.allows(REGISTERED, null));
    }
}
