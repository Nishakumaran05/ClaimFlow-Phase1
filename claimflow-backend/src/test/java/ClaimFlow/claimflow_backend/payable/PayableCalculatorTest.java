package ClaimFlow.claimflow_backend.payable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static ClaimFlow.claimflow_backend.payable.PayableCalculator.*;

class PayableCalculatorTest {
    private static final LocalDate INVOICE = LocalDate.of(2020, 1, 1);

    @Test void ordinaryRepairMatchesHandCalculation() {
        var r = calculate(2_000_000, 0, INVOICE, INVOICE.plusMonths(18), List.of(
                new Line(1, "PART", 1, 600_000, null), new Line(2, "LABOUR", 1, 120_000, 120_000L),
                new Line(3, "LABOUR", 1, 80_000, 80_000L)));
        assertEquals("REPAIR", r.decision());
        assertEquals(80, r.depreciationPercent());
        assertEquals(0, r.depreciatedValuePaise().compareTo(new BigDecimal("1600000")));
        assertEquals(0, r.thresholdPaise().compareTo(new BigDecimal("1120000")));
        assertEquals(List.of(6000L, 1200L, 800L), r.lines().stream().map(LineResult::payableRupees).toList());
        assertEquals(8000, r.repairPayableRupees());
        assertFalse(r.technicalReviewRequired());
    }

    @Test void replacementMatchesHandCalculation() {
        var r = calculate(1_500_100, 200_000, INVOICE, INVOICE.plusMonths(30), List.of(
                new Line(1, "PART", 1, 600_000, null), new Line(2, "LABOUR", 1, 100_000, 100_000L)));
        assertEquals("REPLACEMENT", r.decision());
        assertEquals(0, r.depreciatedValuePaise().compareTo(new BigDecimal("975065")));
        assertEquals(0, r.thresholdPaise().compareTo(new BigDecimal("682545.5")));
        assertEquals(List.of(0L, 0L), r.lines().stream().map(LineResult::payableRupees).toList());
        assertEquals(7751, r.voucherRupees());
        assertTrue(r.technicalReviewRequired());
    }

    @Test void cappedRepairMatchesHandCalculation() {
        var r = calculate(1_000_000, 780_000, INVOICE, INVOICE.plusMonths(42), List.of(
                new Line(2, "LABOUR", 1, 119_950, 119_950L), new Line(1, "PART", 1, 180_050, null)));
        assertEquals("REPAIR", r.decision());
        assertEquals(0, r.thresholdPaise().compareTo(new BigDecimal("350000")));
        assertEquals(List.of(1801L, 399L), r.lines().stream().map(LineResult::payableRupees).toList());
        assertEquals(2200, r.repairPayableRupees());
    }

    @Test void anniversaryBandsAndStrictThreshold() {
        int[] months = {12, 24, 36, 48, 49};
        int[] rates = {100, 80, 65, 50, 40};
        for (int i = 0; i < months.length; i++) {
            var r = calculate(100_000, 0, INVOICE, INVOICE.plusMonths(months[i]),
                    List.of(new Line(1, "PART", 1, 1, null)));
            assertEquals(rates[i], r.depreciationPercent());
        }
        var equal = calculate(100_000, 0, INVOICE, INVOICE.plusMonths(12),
                List.of(new Line(1, "PART", 1, 70_000, null)));
        var above = calculate(100_000, 0, INVOICE, INVOICE.plusMonths(12),
                List.of(new Line(1, "PART", 1, 70_001, null)));
        assertEquals("REPAIR", equal.decision());
        assertEquals("REPLACEMENT", above.decision());
        assertEquals(80, calculate(100_000, 0, INVOICE, INVOICE.plusMonths(12).plusDays(1),
                List.of(new Line(1, "PART", 1, 1, null))).depreciationPercent());
    }

    @Test void cumulativeRoundingAndFractionalCapNeverExceedInvoice() {
        var r = calculate(100_049, 99_000, INVOICE, INVOICE.plusMonths(1), List.of(
                new Line(1, "PART", 1, 50, null), new Line(2, "PART", 1, 50, null),
                new Line(3, "PART", 1, 1000, null)));
        assertEquals(List.of(1L, 0L, 9L), r.lines().stream().map(LineResult::payableRupees).toList());
        assertEquals(10, r.repairPayableRupees());
    }

    @Test void rateReviewAndInvalidInputs() {
        var r = calculate(1_000_000, 0, INVOICE, INVOICE, List.of(
                new Line(1, "LABOUR", 2, 100, 99L), new Line(2, "LABOUR", 1, 100, null)));
        assertTrue(r.technicalReviewRequired());
        assertEquals(List.of("ABOVE_RATE_CARD", "RATE_CARD_MISSING"),
                r.lines().stream().map(LineResult::rateReview).toList());
        assertThrows(IllegalArgumentException.class, () -> calculate(100, 101, INVOICE, INVOICE,
                List.of(new Line(1, "PART", 1, 1, null))));
        assertThrows(IllegalArgumentException.class, () -> calculate(100, 0, INVOICE, INVOICE,
                List.of(new Line(1, "PART", 0, 1, null))));
        assertThrows(ArithmeticException.class, () -> calculate(100, 0, INVOICE, INVOICE,
                List.of(new Line(1, "PART", Long.MAX_VALUE, 2, null))));
    }
}
