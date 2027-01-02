
package ClaimFlow.claimflow_backend.loader;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class RowValidator {

    private static final List<String> REQUIRED_FIELDS = List.of(
            "PLAN_NO",
            "CUSTOMER",
            "MOBILE",
            "PINCODE",
            "CATEGORY",
            "INVOICE_DT",
            "INVOICE_VAL",
            "PLAN_TYPE",
            "PLAN_START",
            "PLAN_END"
    );

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/uuuu"),
            DateTimeFormatter.ofPattern("dd/MM/yy")
                    .withLocale(Locale.UK),
            DateTimeFormatter.ofPattern("dd-MM-uuuu"),
            DateTimeFormatter.ofPattern("uuuu-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MMM-uuuu", Locale.ENGLISH)
    );

    public List<String> validateRow(Map<String, String> row) {

        List<String> errors = new ArrayList<>();

        // Required field validation
        for (String field : REQUIRED_FIELDS) {

            String value = row.get(field);

            if (value == null || value.trim().isEmpty()) {
                errors.add(field + " is required");
            }
        }

        // Stop further format validation if required values are missing.
        if (!errors.isEmpty()) {
            return errors;
        }

        // Mobile number validation
        String mobile = row.get("MOBILE");

        if (!mobile.matches("[6-9]\\d{9}")) {
            errors.add("Invalid mobile number");
        }

        // Pincode validation
        String pincode = row.get("PINCODE");

        if (!pincode.matches("[1-9]\\d{5}")) {
            errors.add("Invalid pincode");
        }

        // Invoice value validation
        try {
            BigDecimal invoiceValue =
                    new BigDecimal(row.get("INVOICE_VAL"));

            if (invoiceValue.compareTo(BigDecimal.ZERO) < 0) {
                errors.add("Invoice value cannot be negative");
            }
            invoiceValue.movePointRight(2).longValueExact();

        } catch (NumberFormatException | ArithmeticException exception) {
            errors.add("Invalid invoice value");
        }

        // Date validation
        LocalDate invoiceDate = parseDate(
                row.get("INVOICE_DT"),
                "INVOICE_DT",
                errors
        );

        LocalDate planStart = parseDate(
                row.get("PLAN_START"),
                "PLAN_START",
                errors
        );

        LocalDate planEnd = parseDate(
                row.get("PLAN_END"),
                "PLAN_END",
                errors
        );

        // Plan date order validation
        if (planStart != null && planEnd != null
                && planEnd.isBefore(planStart)) {

            errors.add("PLAN_END cannot be before PLAN_START");
        }

        return errors;
    }

    public LocalDate parseDate(String value) {

        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        for (DateTimeFormatter formatter : DATE_FORMATS) {

            try {
                return LocalDate.parse(value.trim(), formatter);

            } catch (DateTimeParseException ignored) {
                // Try next format.
            }
        }

        return null;
    }

    private LocalDate parseDate(
            String value,
            String field,
            List<String> errors) {

        LocalDate date = parseDate(value);

        if (date == null) {
            errors.add(field + " has an invalid date format");
        }

        return date;
    }
}
