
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

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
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

            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreEmptyLines(true)
                    .get();

            try (CSVParser parser = format.parse(reader)) {

                List<String> headers = parser.getHeaderNames();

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

                for (CSVRecord csvRecord : parser) {

                    int rowNumber = (int) csvRecord.getRecordNumber() + 1;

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
        }

        return records;
    }
}
