
package ClaimFlow.claimflow_backend.loader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class BackgroundLoader {

    private final ClientFileReader fileReader;
    private final DataCorrections correctionService;
    private final RowValidator rowValidator;

    public BackgroundLoader(
            ClientFileReader fileReader,
            DataCorrections correctionService,
            RowValidator rowValidator) {

        this.fileReader = fileReader;
        this.correctionService = correctionService;
        this.rowValidator = rowValidator;
    }

    public void run(String... args) throws Exception {

        Path filePath;

        if (args.length > 0) {
            filePath = Path.of(args[0]);
        } else {
            Path workingDirectory = Path.of("").toAbsolutePath();

            Path directPath = workingDirectory.resolve(
                    "claimflow_data/SAS_PLANS_19NOV.csv");

            Path parentPath = workingDirectory.resolve(
                    "../claimflow_data/SAS_PLANS_19NOV.csv").normalize();

            filePath = Files.exists(directPath) ? directPath : parentPath;
        }

        List<Map<String, String>> records = fileReader.readCsvFile(filePath);

        List<Map<String, String>> validRecords = new ArrayList<>();
        List<String> errorReport = new ArrayList<>();

        int rowNumber = 1;

        for (Map<String, String> originalRow : records) {

            rowNumber++;

            Map<String, String> correctedRow = correctionService.correctRow(originalRow);

            List<String> errors = rowValidator.validateRow(correctedRow);

            if (errors.isEmpty()) {
                validRecords.add(correctedRow);
            } else {
                errorReport.add(
                        "Row " + rowNumber + " : "
                                + String.join("; ", errors));
            }
        }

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
