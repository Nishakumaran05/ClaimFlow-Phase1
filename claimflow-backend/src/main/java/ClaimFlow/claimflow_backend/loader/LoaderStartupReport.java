package ClaimFlow.claimflow_backend.loader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.loader.report.enabled", havingValue = "true", matchIfMissing = true)
public class LoaderStartupReport {
    private static final Logger log = LoggerFactory.getLogger(LoaderStartupReport.class);
    private final BackgroundLoader loader;
    private final String companyCode;

    public LoaderStartupReport(BackgroundLoader loader,
            @Value("${app.loader.report.company-code:SAS}") String companyCode) {
        this.loader = loader;
        this.companyCode = companyCode;
    }

    @Async("importReportExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void report() {
        try {
            log.info("Total plans in database for company {}: {}", companyCode, loader.countPlans(companyCode));
        } catch (DataAccessException ex) {
            log.warn("Could not count plans for company {}.", companyCode);
        }
        try {
            loader.latestCompletedImport(companyCode).ifPresentOrElse(batch -> {
                log.info("CSV import summary for {}", batch.fileName());
                log.info("Total records: {}", batch.total());
                log.info("Loaded as-is: {}", batch.loaded());
                log.info("Loaded with correction: {}", batch.corrected());
                log.info("Skipped: {}", batch.skipped());
                log.info("Import status: {}", batch.status());
            }, () -> log.info("No completed CSV import found for company {}", companyCode));
        } catch (DataAccessException ex) {
            log.warn("Could not read CSV import summary. Check the database connection and import tables.");
        }
    }
}
