package ClaimFlow.claimflow_backend.claims;

import java.util.Locale;

public final class PlanTypes {
    private PlanTypes() {}

    public static String normalize(String value) {
        if (value == null) return "";
        String type = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        return switch (type) {
            case "EW", "EW2", "EW3", "EW_3YR", "EXTENDED_WARRANTY_1_YR",
                 "EXTENDED_WARRANTY_2_YR", "EXTENDED_WARRANTY_3_YR" -> "EXTENDED_WARRANTY";
            case "ADLD", "DAMAGE_PROTECTION" -> "DAMAGE_PROTECTION";
            case "COMBO", "EW+ADLD", "COMBINED" -> "COMBINED";
            default -> type;
        };
    }
}
