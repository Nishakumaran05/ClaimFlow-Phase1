package ClaimFlow.claimflow_backend.loader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Imports the separate three-column insurer file for one company. */
@Service
public class PlanSaleDateImporter {
    public record ImportResult(int updated, List<String> reviewRequired) {}
    private record Row(String number, LocalDate invoice, LocalDate sale, int line) {}
    private final JdbcTemplate jdbc;

    public PlanSaleDateImporter(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public ImportResult importFile(String companyId, Path file) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) content = content.substring(1);
        List<List<String>> rows = ClientFileReader.parseCsv(content);
        if (rows.isEmpty() || !rows.getFirst().stream().map(s -> s.trim().toUpperCase(Locale.ROOT)).toList()
                .equals(List.of("PLAN_NO", "INVOICE_DT", "PLAN_SALE_DATE"))) {
            throw new IOException("Expected PLAN_NO,INVOICE_DT,PLAN_SALE_DATE headers");
        }
        List<Row> parsed = new ArrayList<>();
        List<String> review = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> cells = rows.get(i);
            int line = i + 1;
            if (cells.size() != 3 || cells.getFirst().isBlank()) {
                review.add("Row " + line + ": expected three fields and a plan number");
                continue;
            }
            String number = cells.getFirst().trim();
            if (!seen.add(number)) throw new IOException("Duplicate plan number at row " + line);
            LocalDate invoice;
            try { invoice = LocalDate.parse(cells.get(1).trim()); }
            catch (DateTimeParseException ex) {
                review.add("Row " + line + ": invalid invoice date; no update made");
                continue;
            }
            String saleText = cells.get(2).trim();
            LocalDate sale = null;
            if (!saleText.isEmpty()) {
                try { sale = LocalDate.parse(saleText); }
                catch (DateTimeParseException ex) {
                    review.add("Row " + line + ": invalid sale date; marked unknown for review");
                }
            }
            parsed.add(new Row(number, invoice, sale, line));
        }
        int updated = 0;
        for (Row row : parsed) {
            int count = jdbc.update("""
                    UPDATE plan SET plan_sale_date = ?
                    WHERE company_id = ? AND plan_no = ? AND invoice_date = ?
                    """, row.sale(), companyId, row.number(), row.invoice());
            if (count == 1) updated++;
            else if (count == 0) review.add("Row " + row.line() + ": plan or invoice did not match");
            else throw new IllegalStateException("Multiple plans matched row " + row.line());
        }
        return new ImportResult(updated, List.copyOf(review));
    }
}
