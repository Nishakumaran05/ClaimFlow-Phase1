
package ClaimFlow.claimflow_backend.loader;

import ClaimFlow.claimflow_backend.claims.PlanTypes;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BackgroundLoader {

    private final ClientFileReader fileReader;
    private final DataCorrections correctionService;
    private final RowValidator rowValidator;
    private final JdbcTemplate jdbcTemplate;
    private final PlanSaleDateImporter saleDateImporter;

    private final String companyCode;

    private static final Path REPORT_DIRECTORY =
            Path.of("loader-reports");

    private static final Path HASH_FILE =
            REPORT_DIRECTORY.resolve("imported_files.csv");

    public BackgroundLoader(
            ClientFileReader fileReader,
            DataCorrections correctionService,
            RowValidator rowValidator,
            JdbcTemplate jdbcTemplate, PlanSaleDateImporter saleDateImporter,
            @Value("${claimflow.loader.company-code:SAS}") String companyCode) {

        this.fileReader = fileReader;
        this.correctionService = correctionService;
        this.rowValidator = rowValidator;
        this.jdbcTemplate = jdbcTemplate;
        this.saleDateImporter = saleDateImporter;
        this.companyCode = companyCode;
    }

    public record ImportSummary(String fileName, int total, int loaded,
            int corrected, int skipped, String status) {}

    public long countPlans(String companyCode) {
        Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM plan p
                JOIN organisation o ON o.company_id = p.company_id
                WHERE o.code = ?
                """, Long.class, companyCode);
        return count == null ? 0L : count;
    }

    // Read the live import history without importing the file again.
    public Optional<ImportSummary> latestCompletedImport(String companyCode) {
        List<ImportSummary> batches = jdbcTemplate.query("""
                SELECT b.file_name, b.total_rows, b.loaded_as_is_count,
                       b.loaded_with_correction_count, b.skipped_count, b.status
                FROM plan_import_batch b
                JOIN organisation o ON o.company_id = b.company_id
                WHERE o.code = ? AND b.status = 'COMPLETED'
                ORDER BY b.id DESC LIMIT 1
                """, (rs, rowNum) -> new ImportSummary(
                        rs.getString("file_name"), rs.getInt("total_rows"),
                        rs.getInt("loaded_as_is_count"), rs.getInt("loaded_with_correction_count"),
                        rs.getInt("skipped_count"), rs.getString("status")), companyCode);
        return batches.stream().findFirst();
    }

    public void run(String... args) throws Exception {

        Path csvPath = args.length > 0
                ? Path.of(args[0])
                : Path.of("claimflow_data", "SAS_PLANS_19NOV.csv");

        if (!Files.exists(csvPath)) {
            throw new IOException(
                    "CSV file not found: " + csvPath.toAbsolutePath()
            );
        }

        try (var reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            if (header != null && header.replace("\uFEFF", "").trim().equalsIgnoreCase("PLAN_NO,INVOICE_DT,PLAN_SALE_DATE")) {
                String companyId = findCompanyId();
                var result = saleDateImporter.importFile(companyId, csvPath);
                System.out.println("Sale dates updated: " + result.updated());
                result.reviewRequired().forEach(System.out::println);
                return;
            }
        }

        Files.createDirectories(REPORT_DIRECTORY);

        String fileHash = calculateSHA256(csvPath);

        List<String> importedHashes = readImportedHashes();

        List<ClientFileReader.CsvRecord> records =
                fileReader.readCsvFile(csvPath);

        String companyId = findCompanyId();

        String timestamp = LocalDateTime.now().toString();

        List<String[]> rowReports = new ArrayList<>();

        Map<String, Integer> planNumberCounts = new HashMap<>();

        for (ClientFileReader.CsvRecord record : records) {

            if (record.readError() != null) {
                continue;
            }

            String planNo = record.data().get("PLAN_NO");

            if (planNo != null && !planNo.isBlank()) {
                planNumberCounts.merge(planNo, 1, Integer::sum);
            }
        }

        boolean repeatedPlanNumbers = false;

        for (ClientFileReader.CsvRecord record : records) {

            if (record.readError() != null) {
                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        "",
                        "LEFT_OUT",
                        record.readError()
                });

                continue;
            }

            String planNo = record.data().get("PLAN_NO");

            if (planNo != null
                    && planNumberCounts.getOrDefault(planNo, 0) > 1) {

                repeatedPlanNumbers = true;

                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        planNo,
                        "REVIEW_REQUIRED",
                        "Repeated PLAN_NO in source CSV"
                });
            }
        }

        if (repeatedPlanNumbers) {

            writeRowReport(timestamp, rowReports);

            writeBatchReport(
                    timestamp,
                    csvPath.getFileName().toString(),
                    fileHash,
                    records.size(),
                    0,
                    0,
                    records.size(),
                    "REVIEW_REQUIRED"
            );

            System.out.println(
                    "Import stopped: repeated PLAN_NO values found."
            );

            System.out.println(
                    "Check loader-reports for the row-level report."
            );

            return;
        }

        if (importedHashes.contains(fileHash)) {

            for (ClientFileReader.CsvRecord record : records) {
                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        record.data().getOrDefault("PLAN_NO", ""),
                        "LEFT_OUT",
                        "Identical file hash was already imported"
                });
            }

            writeRowReport(timestamp, rowReports);

            writeBatchReport(
                    timestamp,
                    csvPath.getFileName().toString(),
                    fileHash,
                    records.size(),
                    0,
                    0,
                    records.size(),
                    "DUPLICATE_FILE"
            );

            System.out.println("This file was already imported.");

            return;
        }

        int loadedAsIs = 0;
        int loadedWithCorrection = 0;
        int leftOut = 0;

        for (ClientFileReader.CsvRecord record : records) {

            if (record.readError() != null) {
                leftOut++;
                continue;
            }

            DataCorrections.CorrectionResult correction =
                    correctionService.correctRow(record.data());

            Map<String, String> row = correction.correctedRow();

            List<String> errors = rowValidator.validateRow(row);

            if (!errors.isEmpty()) {

                leftOut++;

                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        row.getOrDefault("PLAN_NO", ""),
                        "LEFT_OUT",
                        String.join("; ", errors)
                });

                continue;
            }

            String planNo = row.get("PLAN_NO");

            Integer existingCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM plan
                    WHERE company_id = ?
                      AND plan_no = ?
                    """,
                    Integer.class,
                    companyId,
                    planNo
            );

            if (existingCount != null && existingCount > 0) {

                leftOut++;

                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        planNo,
                        "LEFT_OUT",
                        "Plan number already exists for this company"
                });

                continue;
            }

            insertPlan(companyId, row);

            if (correction.wasCorrected()) {

                loadedWithCorrection++;

                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        planNo,
                        "LOADED_WITH_CORRECTION",
                        String.join("; ", correction.correctionDetails())
                });

            } else {

                loadedAsIs++;

                rowReports.add(new String[]{
                        String.valueOf(record.rowNumber()),
                        planNo,
                        "LOADED_AS_IS",
                        "No correction required"
                });
            }
        }

        writeRowReport(timestamp, rowReports);

        writeBatchReport(
                timestamp,
                csvPath.getFileName().toString(),
                fileHash,
                records.size(),
                loadedAsIs,
                loadedWithCorrection,
                leftOut,
                "COMPLETED"
        );

        if (loadedAsIs + loadedWithCorrection > 0) {
            appendImportedHash(fileHash);
        }

        System.out.println("CSV processing completed.");
        System.out.println("Total records: " + records.size());
        System.out.println("Loaded as-is: " + loadedAsIs);
        System.out.println(
                "Loaded with correction: " + loadedWithCorrection
        );
        System.out.println("Left out: " + leftOut);
    }

    private String findCompanyId() {
        List<String> ids = jdbcTemplate.queryForList(
                "SELECT company_id FROM organisation WHERE code = ?", String.class, companyCode);
        if (ids.size() != 1) throw new IllegalStateException("Expected one organisation for " + companyCode);
        return ids.getFirst();
    }

    private void insertPlan(String companyId, Map<String, String> row) {
        LocalDate invoice = rowValidator.parseDate(row.get("INVOICE_DT"));
        LocalDate start = rowValidator.parseDate(row.get("PLAN_START"));
        LocalDate end = rowValidator.parseDate(row.get("PLAN_END"));
        long valuePaise = new BigDecimal(row.get("INVOICE_VAL")).movePointRight(2).longValueExact();
        jdbcTemplate.update("""
                INSERT INTO plan (company_id, plan_no, customer_name, mobile, pincode, category, brand_model,
                  serial_no, invoice_date, invoice_value_paise, plan_type, raw_plan_type, raw_plan_start,
                  raw_plan_end, coverage_start_date, coverage_end_date, retailer_name)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, companyId, row.get("PLAN_NO"), row.get("CUSTOMER"), row.get("MOBILE"), row.get("PINCODE"),
                row.get("CATEGORY"), row.get("BRAND_MODEL"), row.get("SERIAL_NO"), invoice, valuePaise,
                PlanTypes.normalize(row.get("PLAN_TYPE")), row.get("PLAN_TYPE"), start, end, start, end, row.get("RETAILER"));
    }
    private String calculateSHA256(Path file) throws Exception {

        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] fileBytes = Files.readAllBytes(file);

        return HexFormat.of().formatHex(
                digest.digest(fileBytes)
        );
    }

    private List<String> readImportedHashes() throws IOException {

        List<String> hashes = new ArrayList<>();

        if (!Files.exists(HASH_FILE)) {
            return hashes;
        }

        for (String line : Files.readAllLines(HASH_FILE)) {

            if (!line.isBlank()) {
                String[] columns = line.split(",", -1);

                if (columns.length > 0) {
                    hashes.add(columns[0].trim());
                }
            }
        }

        return hashes;
    }

    private void appendImportedHash(String hash) throws IOException {

        String line = hash + System.lineSeparator();

        Files.writeString(
                HASH_FILE,
                line,
                StandardCharsets.UTF_8,
                Files.exists(HASH_FILE)
                        ? java.nio.file.StandardOpenOption.APPEND
                        : java.nio.file.StandardOpenOption.CREATE
        );
    }

    private void writeRowReport(
            String timestamp,
            List<String[]> rows) throws IOException {

        Path report = REPORT_DIRECTORY.resolve(
                "row_report_" + System.currentTimeMillis() + ".csv"
        );

        List<String> lines = new ArrayList<>();

        lines.add("timestamp,row_number,plan_no,status,reason");

        for (String[] row : rows) {

            lines.add(
                    csv(timestamp) + ","
                            + row[0] + ","
                            + csv(row[1]) + ","
                            + csv(row[2]) + ","
                            + csv(row[3])
            );
        }

        Files.write(
                report,
                lines,
                StandardCharsets.UTF_8
        );
    }

    private void writeBatchReport(
            String timestamp,
            String fileName,
            String hash,
            int total,
            int loadedAsIs,
            int loadedWithCorrection,
            int leftOut,
            String status) throws IOException {

        Path report = REPORT_DIRECTORY.resolve("batch_report.csv");

        List<String> lines = new ArrayList<>();

        if (Files.exists(report)) {
            lines.addAll(
                    Files.readAllLines(report, StandardCharsets.UTF_8)
            );
        } else {
            lines.add(
                    "timestamp,file_name,sha256,total_rows,"
                            + "loaded_as_is,loaded_with_correction,"
                            + "left_out,status"
            );
        }

        lines.add(
                csv(timestamp) + ","
                        + csv(fileName) + ","
                        + hash + ","
                        + total + ","
                        + loadedAsIs + ","
                        + loadedWithCorrection + ","
                        + leftOut + ","
                        + status
        );

        Files.write(
                report,
                lines,
                StandardCharsets.UTF_8
        );
    }

    private String csv(String value) {

        if (value == null) {
            return "";
        }

        return "\""
                + value.replace("\"", "\"\"")
                + "\"";
    }
}
