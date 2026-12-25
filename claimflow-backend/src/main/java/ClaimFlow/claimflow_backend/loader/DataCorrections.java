
package ClaimFlow.claimflow_backend.loader;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class DataCorrections {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/uuuu"),
            DateTimeFormatter.ofPattern("dd/MM/yy")
                    .withLocale(Locale.UK),
            DateTimeFormatter.ofPattern("dd-MM-uuuu"),
            DateTimeFormatter.ofPattern("uuuu-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MMM-uuuu", Locale.ENGLISH)
    );

    private static final List<String> DATE_FIELDS = List.of(
            "INVOICE_DT",
            "PLAN_START",
            "PLAN_END"
    );

    public CorrectionResult correctRow(Map<String, String> originalRow) {

        Map<String, String> correctedRow = new LinkedHashMap<>();
        List<String> correctionDetails = new ArrayList<>();

        for (Map.Entry<String, String> entry : originalRow.entrySet()) {

            String field = entry.getKey();
            String originalValue = entry.getValue();

            String correctedValue =
                    originalValue == null ? "" : originalValue.trim();

            if (originalValue == null) {
                correctionDetails.add(field + ": null converted to empty");
            } else if (!originalValue.equals(correctedValue)) {
                correctionDetails.add(field + ": whitespace trimmed");
            }

            if (DATE_FIELDS.contains(field)
                    && !correctedValue.isEmpty()) {

                String normalizedDate = normalizeDate(correctedValue);

                if (normalizedDate != null
                        && !normalizedDate.equals(correctedValue)) {

                    correctionDetails.add(
                            field + ": date format normalized"
                    );

                    correctedValue = normalizedDate;
                }
            }

            correctedRow.put(field, correctedValue);
        }

        return new CorrectionResult(
                correctedRow,
                correctionDetails
        );
    }

    private String normalizeDate(String value) {

        for (DateTimeFormatter formatter : DATE_FORMATS) {

            try {
                LocalDate date = LocalDate.parse(value, formatter);

                return date.format(
                        DateTimeFormatter.ofPattern("dd/MM/uuuu")
                );

            } catch (DateTimeParseException ignored) {
                // Try the next supported format.
            }
        }

        return null;
    }

    public record CorrectionResult(
            Map<String, String> correctedRow,
            List<String> correctionDetails
    ) {
        public boolean wasCorrected() {
            return !correctionDetails.isEmpty();
        }
    }
}
