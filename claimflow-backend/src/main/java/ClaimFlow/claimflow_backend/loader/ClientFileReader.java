package ClaimFlow.claimflow_backend.loader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class ClientFileReader {

    private static final List<String> EXPECTED_HEADERS = Arrays.asList(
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

    public List<CsvRecord> readCsvFile(Path filePath) throws IOException {

        String content = Files.readString(
                filePath,
                StandardCharsets.UTF_8
        );

        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }

        List<List<String>> parsedRows = parseCsv(content);

        if (parsedRows.isEmpty()) {
            throw new IOException("CSV file is empty.");
        }

        List<String> headers = parsedRows.get(0)
                .stream()
                .map(value -> value.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toList());

        if (!headers.equals(EXPECTED_HEADERS)) {
            throw new IOException(
                    "CSV headers do not match the expected 13 columns. Found: "
                            + headers
            );
        }

        List<CsvRecord> records = new ArrayList<>();

        // CSV line 1 contains the header.
        for (int i = 1; i < parsedRows.size(); i++) {

            List<String> columns = parsedRows.get(i);

            int csvRowNumber = i + 1;

            if (columns.size() != EXPECTED_HEADERS.size()) {

                records.add(new CsvRecord(
                        csvRowNumber,
                        new LinkedHashMap<>(),
                        "Expected 13 columns but found " + columns.size()
                ));

                continue;
            }

            Map<String, String> row = new LinkedHashMap<>();

            for (int j = 0; j < EXPECTED_HEADERS.size(); j++) {
                row.put(
                        EXPECTED_HEADERS.get(j),
                        columns.get(j).trim()
                );
            }

            records.add(new CsvRecord(
                    csvRowNumber,
                    row,
                    null
            ));
        }

        return records;
    }

    private List<List<String>> parseCsv(String content)
            throws IOException {

        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0; i < content.length(); i++) {

            char current = content.charAt(i);

            if (current == '"') {

                if (insideQuotes
                        && i + 1 < content.length()
                        && content.charAt(i + 1) == '"') {

                    field.append('"');
                    i++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (current == ',' && !insideQuotes) {

                currentRow.add(field.toString());
                field.setLength(0);

            } else if ((current == '\n' || current == '\r')
                    && !insideQuotes) {

                currentRow.add(field.toString());
                field.setLength(0);

                if (currentRow.stream().anyMatch(
                        value -> !value.isEmpty())) {
                    rows.add(currentRow);
                }

                currentRow = new ArrayList<>();

                if (current == '\r'
                        && i + 1 < content.length()
                        && content.charAt(i + 1) == '\n') {
                    i++;
                }

            } else {
                field.append(current);
            }
        }

        if (insideQuotes) {
            throw new IOException(
                    "CSV contains an unclosed quoted field."
            );
        }

        if (field.length() > 0 || !currentRow.isEmpty()) {

            currentRow.add(field.toString());

            if (currentRow.stream().anyMatch(
                    value -> !value.isEmpty())) {
                rows.add(currentRow);
            }
        }

        return rows;
    }

    public static final class CsvRecord {
        private final int rowNumber;
        private final Map<String, String> data;
        private final String readError;

        public CsvRecord(int rowNumber, Map<String, String> data, String readError) {
            this.rowNumber = rowNumber;
            this.data = data;
            this.readError = readError;
        }

        public int rowNumber() {
            return rowNumber;
        }

        public Map<String, String> data() {
            return data;
        }

        public String readError() {
            return readError;
        }
    }
}
