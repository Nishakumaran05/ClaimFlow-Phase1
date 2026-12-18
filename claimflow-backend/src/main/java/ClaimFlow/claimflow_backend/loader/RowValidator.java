
package ClaimFlow.claimflow_backend.loader;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class RowValidator {

    private static final DateTimeFormatter FOUR_DIGIT_YEAR =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter TWO_DIGIT_YEAR =
            new DateTimeFormatterBuilder()
                    .appendPattern("dd/MM/")
                    .appendValueReduced(
                            ChronoField.YEAR,
                            2,
                            2,
                            2000
                    )
                    .toFormatter(Locale.ENGLISH)
                    .withResolverStyle(ResolverStyle.STRICT);

    public List<String> validateRow(Map<String, String> row) {

        List<String> errors = new ArrayList<>();

        // 1. Required field validation
        String[] requiredFields = {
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
        };

        for (String field : requiredFields) {

            String value = row.get(field);

            if (value == null || value.isBlank()) {
                errors.add(field + " is required");
            }
        }

        // 2. Mobile number validation
        String mobile = row.get("MOBILE");

        if (mobile != null && !mobile.isBlank()) {

            if (!mobile.matches("\\d{10}")) {
                errors.add("Invalid mobile number");
            }
        }

        // 3. PIN code validation
        String pincode = row.get("PINCODE");

        if (pincode != null && !pincode.isBlank()) {

            if (!pincode.matches("\\d{6}")) {
                errors.add("Invalid PIN code");
            }
        }

        // 4. Invoice value validation
        String invoiceValue = row.get("INVOICE_VAL");

        if (invoiceValue != null && !invoiceValue.isBlank()) {

            try {
                BigDecimal amount = new BigDecimal(invoiceValue);

                if (amount.compareTo(BigDecimal.ZERO) < 0) {
                    errors.add("Invoice value cannot be negative");
                }

            } catch (NumberFormatException e) {
                errors.add("Invalid invoice value");
            }
        }

        // 5. Date validation
        validateDate(row, "INVOICE_DT", errors);
        validateDate(row, "PLAN_START", errors);
        validateDate(row, "PLAN_END", errors);

        // 6. Compare plan start and end dates
        LocalDate startDate = parseDate(row.get("PLAN_START"));
        LocalDate endDate = parseDate(row.get("PLAN_END"));

        if (startDate != null && endDate != null) {

            if (endDate.isBefore(startDate)) {
                errors.add(
                    "PLAN_END cannot be before PLAN_START"
                );
            }
        }

        return errors;
    }

    private void validateDate(
            Map<String, String> row,
            String field,
            List<String> errors) {

        String value = row.get(field);

        if (value == null || value.isBlank()) {
            return;
        }

        if (parseDate(value) == null) {
            errors.add(
                field + " must be in DD/MM/YY or DD/MM/YYYY format"
            );
        }
    }

    private LocalDate parseDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String date = value.trim();

        // Try DD/MM/YYYY first
        try {
            return LocalDate.parse(date, FOUR_DIGIT_YEAR);

        } catch (DateTimeParseException e) {
            // Try DD/MM/YY
        }

        try {
            return LocalDate.parse(date, TWO_DIGIT_YEAR);

        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
