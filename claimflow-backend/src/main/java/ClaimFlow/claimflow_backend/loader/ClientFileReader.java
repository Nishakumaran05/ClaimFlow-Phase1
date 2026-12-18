


package ClaimFlow.claimflow_backend.loader;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class ClientFileReader {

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

    public List<Map<String, String>> readCsvFile(Path filePath)
            throws IOException {

        List<Map<String, String>> records = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(
                filePath, StandardCharsets.UTF_8)) {

            String headerLine = reader.readLine();

            if (headerLine == null) {
                throw new IOException("CSV file is empty.");
            }

            // Remove UTF-8 BOM if present
            headerLine = headerLine.replace("\uFEFF", "");

            List<String> headers = parseCsvLine(headerLine);

            if (!headers.equals(EXPECTED_HEADERS)) {
                throw new IOException("CSV headers do not match expected format.");
            }

            String line;
            int rowNumber = 1;

            while ((line = reader.readLine()) != null) {

                rowNumber++;

                if (line.isBlank()) {
                    continue;
                }

                List<String> values = parseCsvLine(line);

                if (values.size() != headers.size()) {
                    System.out.println(
                        "Invalid column count at row: " + rowNumber
                    );
                    continue;
                }

                Map<String, String> record = new LinkedHashMap<>();

                for (int i = 0; i < headers.size(); i++) {
                    record.put(headers.get(i), values.get(i).trim());
                }

                records.add(record);
            }
        }

        return records;
    }

    private List<String> parseCsvLine(String line) {

        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean insideQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char ch = line.charAt(i);

            if (ch == '"') {

                if (insideQuotes
                        && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {

                    value.append('"');
                    i++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (ch == ',' && !insideQuotes) {

                values.add(value.toString());
                value.setLength(0);

            } else {
                value.append(ch);
            }
        }

        values.add(value.toString());

        return values;
    }
}

    

