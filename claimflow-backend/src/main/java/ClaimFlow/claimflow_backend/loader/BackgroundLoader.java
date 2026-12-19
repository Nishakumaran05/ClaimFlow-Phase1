
package ClaimFlow.claimflow_backend.loader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class BackgroundLoader implements CommandLineRunner {

    private final ClientFileReader fileReader;
    private final DataCorrectionService correctionService;
    private final RowValidator rowValidator;

    public BackgroundLoader(
            ClientFileReader fileReader,
            DataCorrectionService correctionService,
            RowValidator rowValidator) {

        this.fileReader = fileReader;
        this.correctionService = correctionService;
        this.rowValidator = rowValidator;
    }

    @Override
    public void run(String... args) throws Exception {

        System.out.println("\n>>> BACKGROUND LOADER STARTED <<<");

        try {

            Path filePath = Path.of(
                    "D:/CLAIM_FLOW/claimflow_data/SAS_PLANS_19NOV.csv"
            );

            // Step 1: Read CSV file
            System.out.println("\nStep 1: Reading CSV file...");

            List<Map<String, String>> records =
                    fileReader.readCsvFile(filePath);

            System.out.println("CSV file read successfully.");

            List<Map<String, String>> validRecords =
                    new ArrayList<>();

            List<String> errorReport =
                    new ArrayList<>();

            int correctedCount = 0;
            int rowNumber = 1;

            // Step 2: Process records
            System.out.println("\nStep 2: Processing records...");

            for (Map<String, String> originalRow : records) {

                rowNumber++;

                // Step 3: Correct data
                Map<String, String> correctedRow =
                        correctionService.correctRow(originalRow);

                if (!originalRow.equals(correctedRow)) {
                    correctedCount++;
                }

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

            // Step 6: Display summary
            System.out.println("\n========== LOADER SUMMARY ==========");

            System.out.println("Total Records     : " + records.size());
            System.out.println("Valid Records     : " + validRecords.size());
            System.out.println("Corrected Records : " + correctedCount);
            System.out.println("Invalid Records   : " + errorReport.size());

            // Step 7: Display error report
            System.out.println("\n========== ERROR REPORT ==========");

            if (errorReport.isEmpty()) {

                System.out.println("No errors found.");

            } else {

                for (String error : errorReport) {
                    System.out.println(error);
                }
            }

            System.out.println("\nCSV processing completed!");

        } catch (Exception e) {

            System.err.println("\nCSV LOADER FAILED!");
            e.printStackTrace();

        } finally {

            System.out.println("\n>>> BACKGROUND LOADER FINISHED <<<");
        }
    }
}
