
package ClaimFlow.claimflow_backend.loader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BackgroundLoader {

    @FunctionalInterface
    public interface DataCorrectionService {
        Map<String, String> correctRow(Map<String, String> row);
    }

    @FunctionalInterface
    public interface ClientFileReader {
        List<Map<String, String>> readCsvFile(Path filePath) throws Exception;
    }

    private final ClientFileReader fileReader;
    private final DataCorrectionService correctionService;
    private final RowValidator rowValidator;

    // Constructor injection
    public BackgroundLoader(
            ClientFileReader fileReader,
            DataCorrectionService correctionService,
            RowValidator rowValidator) {

        this.fileReader = fileReader;
        this.correctionService = correctionService;
        this.rowValidator = rowValidator;
    }

    public void run(String... args) throws Exception {

        Path filePath = Path.of(
            "D:/CLAIM_FLOW/claimflow_data/SAS_PLANS_19NOV.csv"
        );

        // Step 1: Read CSV file
        List<Map<String, String>> records =
                fileReader.readCsvFile(filePath);

        List<Map<String, String>> validRecords =
                new ArrayList<>();

        List<String> errorReport =
                new ArrayList<>();

        int rowNumber = 1;

        // Step 2: Process each record
        for (Map<String, String> originalRow : records) {

            rowNumber++;

            // Step 3: Correct data
            Map<String, String> correctedRow =
                    correctionService.correctRow(originalRow);

            // Step 4: Validate data
            List<String> errors =
                    rowValidator.validateRow(correctedRow);

            // Step 5: Separate valid and invalid records
            if (errors.isEmpty()) {

                validRecords.add(correctedRow);

            } else {

                errorReport.add(
                    "Row " + rowNumber + " : "
                    + String.join("; ", errors)
                );
            }
        }

        // Step 6: Display processing summary
        System.out.println("========== LOADER SUMMARY ==========");
        System.out.println("Total Records: " + records.size());
        System.out.println("Valid Records: " + validRecords.size());
        System.out.println("Invalid Records: " + errorReport.size());

        System.out.println("\n========== ERROR REPORT ==========");

        for (String error : errorReport) {
            System.out.println(error);
        }

        System.out.println("\nCSV processing completed!");
    }
}

@FunctionalInterface
interface DataCorrectionService {
    Map<String, String> correctRow(Map<String, String> row);
}
