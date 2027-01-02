package ClaimFlow.claimflow_backend.loader;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Opt-in import for the insurer's separate sale-date file. */
@Configuration
@ConditionalOnProperty(name = "cooling-off.sale-file")
class SaleDateImportRunner {
    @Bean
    ApplicationRunner importSaleDates(PlanSaleDateImporter importer,
            @Value("${cooling-off.sale-file}") String file,
            @Value("${cooling-off.company-id}") String companyId) {
        return args -> {
            var result = importer.importFile(companyId, Path.of(file));
            System.out.println("Sale dates updated: " + result.updated());
            result.reviewRequired().forEach(System.out::println);
        };
    }
}
