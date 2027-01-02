package ClaimFlow.claimflow_backend.claims;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Calendar-day rule. The sale date is day one; day 31 is eligible. */
public final class CoolingOffPolicy {
    public enum Decision { PASS, REFUSE, HOLD }
    public record Result(Decision decision, String reason) {}

    private CoolingOffPolicy() {}

    public static Result evaluate(String claimType, String planType, LocalDate invoice,
                                  LocalDate sale, LocalDate registered, LocalDate effective) {
        if (registered == null || effective == null) throw new IllegalArgumentException("Registration and effective dates are required");
        if (registered.isBefore(effective) || !"BREAKDOWN".equals(normalize(claimType))
                || !"EXTENDED_WARRANTY".equals(PlanTypes.normalize(planType))) {
            return new Result(Decision.PASS, "Cooling-off rule does not apply");
        }
        if (invoice == null || sale == null || sale.isAfter(registered)) {
            return new Result(Decision.HOLD, "Missing or invalid invoice or plan sale date");
        }
        if (!sale.isAfter(invoice)) return new Result(Decision.PASS, "Plan purchased with or before appliance");
        if (ChronoUnit.DAYS.between(sale, registered) < 30) {
            return new Result(Decision.REFUSE, "Breakdown registered within 30 days of plan sale");
        }
        return new Result(Decision.PASS, "Cooling-off period complete");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
    }
}
