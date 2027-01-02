package ClaimFlow.claimflow_backend.claims;

import java.time.LocalDate;

final class ClaimCover {
    private ClaimCover() {}

    static void requireInForce(String type, String category, LocalDate invoice,
                               Integer manufacturerMonths, LocalDate planEnd, LocalDate fault) {
        if (type == null || invoice == null || planEnd == null || fault == null) {
            throw new IllegalArgumentException("Plan coverage and date of fault are required");
        }
        String normalized = type.trim().toUpperCase(java.util.Locale.ROOT)
                .replace(' ', '_').replace('-', '_');
        LocalDate start;
        LocalDate end;
        switch (normalized) {
            case "EXTENDED_WARRANTY" -> {
                boolean television = category != null && (category.equalsIgnoreCase("TV")
                        || category.equalsIgnoreCase("TELEVISION"));
                Integer months = manufacturerMonths;
                if (months == null && !television) months = 12;
                if (months == null || (months != 12 && months != 24)
                        || (!television && months != 12)) {
                    throw new IllegalArgumentException("Manufacturer warranty period must be confirmed");
                }
                start = invoice.plusMonths(months);
                end = planEnd;
            }
            case "DAMAGE_PROTECTION" -> {
                start = invoice;
                end = invoice.plusYears(1).minusDays(1);
                if (planEnd.isBefore(end)) end = planEnd;
            }
            case "COMBINED" -> {
                // Combined covers damage during the invoice year and breakdown during
                // the extended period. Its end is the stored plan expiry.
                start = invoice;
                end = planEnd;
            }
            default -> throw new IllegalArgumentException("Unknown plan type");
        }
        if (fault.isBefore(start) || fault.isAfter(end)) {
            throw new IllegalArgumentException("Plan was not in force on the date of fault");
        }
    }
}
