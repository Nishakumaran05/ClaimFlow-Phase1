package ClaimFlow.claimflow_backend.payable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public final class PayableCalculator {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal BER_RATE = new BigDecimal("0.70");
    private static final BigDecimal EXECUTIVE_LIMIT = BigDecimal.valueOf(800000);

    public record Line(int number, String type, long quantity, long unitRatePaise, Long labourCapPaise) {}
    public record LineResult(int number, long amountPaise, long payableRupees, String rateReview) {}
    public record Result(String decision, int depreciationPercent, BigDecimal depreciatedValuePaise,
                         BigDecimal thresholdPaise, long estimatePaise, List<LineResult> lines,
                         long repairPayableRupees, long voucherRupees, boolean technicalReviewRequired) {}

    private PayableCalculator() {}

    public static Result calculate(long invoicePaise, long paidPaise, LocalDate invoiceDate,
                                   LocalDate faultDate, List<Line> input) {
        if (invoicePaise < 0 || paidPaise < 0 || paidPaise > invoicePaise || invoiceDate == null
                || faultDate == null || faultDate.isBefore(invoiceDate) || input == null || input.isEmpty()) {
            throw new IllegalArgumentException("Valid invoice, payment history, dates and lines are required");
        }
        int percent = !faultDate.isAfter(invoiceDate.plusMonths(12)) ? 100
                : !faultDate.isAfter(invoiceDate.plusMonths(24)) ? 80
                : !faultDate.isAfter(invoiceDate.plusMonths(36)) ? 65
                : !faultDate.isAfter(invoiceDate.plusMonths(48)) ? 50 : 40;
        BigDecimal depreciated = BigDecimal.valueOf(invoicePaise)
                .multiply(BigDecimal.valueOf(percent)).divide(HUNDRED);
        BigDecimal threshold = depreciated.multiply(BER_RATE);
        var sorted = new ArrayList<>(input);
        var numbers = new HashSet<Integer>();
        long estimate = 0;
        boolean review = false;
        for (Line line : sorted) {
            if (line == null || line.number() <= 0 || !numbers.add(line.number()) || line.quantity() <= 0
                    || line.unitRatePaise() < 0 || (line.labourCapPaise() != null && line.labourCapPaise() < 0)) {
                throw new IllegalArgumentException("Invalid estimate line");
            }
            String type = type(line.type());
            if (type.equals("LABOUR") && (line.labourCapPaise() == null
                    || line.unitRatePaise() > line.labourCapPaise())) review = true;
            estimate = Math.addExact(estimate, Math.multiplyExact(line.quantity(), line.unitRatePaise()));
        }
        sorted.sort(Comparator.comparingInt(Line::number));
        boolean ber = BigDecimal.valueOf(estimate).compareTo(threshold) > 0;
        review |= ber || BigDecimal.valueOf(estimate).compareTo(EXECUTIVE_LIMIT) > 0;
        long remaining = invoicePaise - paidPaise;
        BigDecimal cumulative = BigDecimal.ZERO;
        long roundedCumulative = 0;
        var results = new ArrayList<LineResult>();
        for (Line line : sorted) {
            long amount = Math.multiplyExact(line.quantity(), line.unitRatePaise());
            String rateReview = !type(line.type()).equals("LABOUR") ? "NOT_APPLICABLE"
                    : line.labourCapPaise() == null ? "RATE_CARD_MISSING"
                    : line.unitRatePaise() > line.labourCapPaise() ? "ABOVE_RATE_CARD" : "WITHIN_RATE_CARD";
            long payable = 0;
            if (!ber) {
                cumulative = cumulative.add(BigDecimal.valueOf(amount)).min(BigDecimal.valueOf(remaining));
                long next = Math.min(roundRupees(cumulative), remaining / 100);
                payable = next - roundedCumulative;
                roundedCumulative = next;
            }
            results.add(new LineResult(line.number(), amount, payable, rateReview));
        }
        long voucher = ber ? Math.min(roundRupees(depreciated.subtract(BigDecimal.valueOf(paidPaise))
                .max(BigDecimal.ZERO)), remaining / 100) : 0;
        return new Result(ber ? "REPLACEMENT" : "REPAIR", percent, depreciated, threshold, estimate,
                List.copyOf(results), roundedCumulative, voucher, review);
    }

    private static long roundRupees(BigDecimal paise) {
        return paise.divide(HUNDRED, 0, RoundingMode.HALF_UP).longValueExact();
    }

    private static String type(String value) {
        if (value == null) throw new IllegalArgumentException("Line type is required");
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "PART", "PARTS" -> "PART";
            case "LABOUR", "LABOR" -> "LABOUR";
            default -> throw new IllegalArgumentException("Line type must be PART or LABOUR");
        };
    }
}
