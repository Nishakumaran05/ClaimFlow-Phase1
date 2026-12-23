
package ClaimFlow.claimflow_backend.loader;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class DataCorrections {

    private static final List<String> EXPECTED_HEADERS = List.of(
        "PLAN_NO",
        "CUSTOMER",
        "MOBILE",
        "PINCODE",
        "CATEGORY",
        "BRAND_MODEL",
        "SERIAL_NO",
        "INVOICE_DT",
        "INVOICE_VAL",
        "PLAN_TYPE",
        "PLAN_START",
        "PLAN_END",
        "RETAILER"
    );

    public Map<String, String> correctRow(Map<String, String> row) {
        Map<String, String> correctedRow = new LinkedHashMap<>();

        if (row != null) {
            row.forEach((key, value) ->
                correctedRow.put(
                    key,
                    value == null ? "" : value.trim()
                )
            );
        }

        return correctedRow;
    }

    public List<Map<String, String>> readCsvFile(Path filePath)
            throws IOException {

        List<Map<String, String>> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                filePath, StandardCharsets.UTF_8)) {

            List<List<String>> csvRecords = parseCsv(reader);

            if (csvRecords.isEmpty()) {
                throw new IOException("CSV headers do not match expected format.");
            }

            List<String> headers = csvRecords.get(0);

            List<String> normalizedHeaders = headers.stream()
                .map(h -> h.replace("\uFEFF", "")
                    .trim()
                    .toUpperCase(Locale.ROOT))
                .toList();

            if (!normalizedHeaders.equals(EXPECTED_HEADERS)) {
                throw new IOException(
                    "CSV headers do not match expected format."
                );
            }

            for (int recordIndex = 1;
                    recordIndex < csvRecords.size(); recordIndex++) {

                List<String> csvRecord = csvRecords.get(recordIndex);
                int rowNumber = recordIndex + 1;

                if (csvRecord.size() != EXPECTED_HEADERS.size()) {
                    System.out.println(
                        "Invalid column count at row: " + rowNumber
                    );
                    continue;
                }

                Map<String, String> record = new LinkedHashMap<>();

                for (int i = 0; i < EXPECTED_HEADERS.size(); i++) {
                    String value = csvRecord.get(i);

                    record.put(
                        EXPECTED_HEADERS.get(i),
                        value == null ? "" : value.trim()
                    );
                }

                records.add(record);
            }
        }

        return records;
    }

    private List<List<String>> parseCsv(BufferedReader reader)
            throws IOException {

        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean inQuotes = false;
        boolean recordHasContent = false;
        int character;

        while ((character = reader.read()) != -1) {
            char current = (char) character;

            if (inQuotes) {
                if (current == '"') {
                    reader.mark(1);
                    int next = reader.read();

                    if (next == '"') {
                        field.append('"');
                    } else {
                        inQuotes = false;

                        if (next != -1) {
                            reader.reset();
                        }
                    }
                } else {
                    field.append(current);
                }

            } else if (current == '"' && field.length() == 0) {
                inQuotes = true;
                recordHasContent = true;

            } else if (current == ',') {
                record.add(field.toString());
                field.setLength(0);
                recordHasContent = true;

            } else if (current == '\n' || current == '\r') {

                if (current == '\r') {
                    reader.mark(1);

                    if (reader.read() != '\n') {
                        reader.reset();
                    }
                }

                if (recordHasContent || field.length() > 0
                        || !record.isEmpty()) {

                    record.add(field.toString());
                    records.add(record);
                }

                record = new ArrayList<>();
                field.setLength(0);
                recordHasContent = false;

            } else {
                field.append(current);
                recordHasContent = true;
            }
        }

        if (recordHasContent || field.length() > 0 || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }

        return records;
    }
}
