package ClaimFlow.claimflow_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Automatically imports SAS_PLANS_19NOV.csv on startup when present locally
 * (without ever storing personal customer data inside Git).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsvDataBootstrapRunner implements ApplicationRunner {

    private static final UUID DEFAULT_SAS_COMPANY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final PlanCsvLoaderService planCsvLoaderService;

    @Value("${app.csv.auto-load:true}")
    private boolean autoLoad;

    @Value("${app.csv.seed-path:}")
    private String configuredSeedPath;

    @Override
    public void run(ApplicationArguments args) {
        if (!autoLoad) {
            return;
        }
        Path csvPath = resolveExistingCsvPath();
        if (csvPath == null) {
            return;
        }
        try {
            byte[] bytes = Files.readAllBytes(csvPath);
            planCsvLoaderService.importCsv(
                    DEFAULT_SAS_COMPANY_ID,
                    csvPath.getFileName().toString(),
                    bytes,
                    null);
        } catch (IOException ex) {
            log.warn("Unable to read configured SAS CSV file at {}", csvPath, ex);
        }
    }

    private Path resolveExistingCsvPath() {
        if (configuredSeedPath != null && !configuredSeedPath.isBlank()) {
            Path p = Path.of(configuredSeedPath.trim());
            return Files.isRegularFile(p) ? p : null;
        }
        for (String candidate : List.of(
                "claimflow_data/SAS_PLANS_19NOV.csv",
                "../claimflow_data/SAS_PLANS_19NOV.csv")) {
            Path p = Path.of(candidate);
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }
}
