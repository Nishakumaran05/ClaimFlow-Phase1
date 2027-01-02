package ClaimFlow.claimflow_backend.claims;

import ClaimFlow.claimflow_backend.loader.PlanSaleDateImporter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.testcontainers.containers.MySQLContainer;
import static org.assertj.core.api.Assertions.*;

@EnabledIfSystemProperty(named = "cooling.mysql", matches = "true")
class CoolingOffMySqlTest {
    private static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");
    private static AnnotationConfigApplicationContext context;
    private static JdbcTemplate jdbc;
    private static final String COMPANY = "11111111-1111-1111-1111-111111111111";
    private static long branch, user, plan;
    @TempDir Path temp;

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
        }
        @Bean DataSourceTransactionManager transactions(DataSource ds) { return new DataSourceTransactionManager(ds); }
        @Bean JdbcTemplate jdbc(DataSource ds) { return new JdbcTemplate(ds); }
        @Bean ClaimRegistrationService registration(JdbcTemplate jdbc) {
            return new ClaimRegistrationService(jdbc,
                    Clock.fixed(Instant.parse("2027-01-20T12:00:00Z"), ZoneOffset.UTC), "2027-01-01");
        }
        @Bean CoolingOffReviewService reviews(JdbcTemplate jdbc) { return new CoolingOffReviewService(jdbc, "2027-01-01"); }
        @Bean PlanSaleDateImporter importer(JdbcTemplate jdbc) { return new PlanSaleDateImporter(jdbc); }
    }

    @BeforeAll static void setup() {
        mysql.start();
        Flyway.configure().dataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword()).load().migrate();
        context = new AnnotationConfigApplicationContext(Config.class);
        jdbc = context.getBean(JdbcTemplate.class);
        user = jdbc.queryForObject("SELECT id FROM users WHERE company_id = ? AND username = 'claims.exec'", Long.class, COMPANY);
        long org = jdbc.queryForObject("SELECT id FROM organisation WHERE company_id = ?", Long.class, COMPANY);
        jdbc.update("INSERT INTO branch (company_id, organisation_id, code, name, region) VALUES (?, ?, 'COOL_TEST', 'Test', 'Test')", COMPANY, org);
        branch = jdbc.queryForObject("SELECT id FROM branch WHERE company_id = ? AND code = 'COOL_TEST'", Long.class, COMPANY);
        jdbc.update("INSERT INTO user_branch (company_id, user_id, branch_id) VALUES (?, ?, ?)", COMPANY, user, branch);
        jdbc.update("""
                INSERT INTO plan (company_id, plan_no, customer_name, mobile, category, invoice_date,
                  plan_type, manufacturer_warranty_months, coverage_start_date, coverage_end_date, plan_sale_date)
                VALUES (?, 'COOL_TEST', 'Test', '0000000000', 'FRIDGE', '2024-01-01',
                  'EW', 12, '2025-01-01', '2028-01-01', '2027-01-10')
                """, COMPANY);
        plan = jdbc.queryForObject("SELECT id FROM plan WHERE company_id = ? AND plan_no = 'COOL_TEST'", Long.class, COMPANY);
    }

    @AfterAll static void cleanup() {
        if (context != null) context.close();
        mysql.stop();
    }

    @Test void migratedSchemaSupportsRefusalHoldImportAndReview() throws Exception {
        var registration = context.getBean(ClaimRegistrationService.class);
        var review = context.getBean(CoolingOffReviewService.class);
        var importer = context.getBean(PlanSaleDateImporter.class);
        LocalDate fault = LocalDate.of(2027, 1, 19);
        assertThat(registration.registerWithType(COMPANY, branch, user, plan, fault, "BREAKDOWN", "TEST", "Test fault").decision())
                .isEqualTo(CoolingOffPolicy.Decision.REFUSE);
        jdbc.update("UPDATE plan SET plan_sale_date = NULL WHERE id = ? AND company_id = ?", plan, COMPANY);
        var held = registration.registerWithType(COMPANY, branch, user, plan, fault, "BREAKDOWN", "TEST", "Test fault");
        assertThat(held.decision()).isEqualTo(CoolingOffPolicy.Decision.HOLD);
        Path csv = temp.resolve("sales.csv");
        Files.writeString(csv, "PLAN_NO,INVOICE_DT,PLAN_SALE_DATE\nCOOL_TEST,2024-01-01,2027-01-10\n");
        assertThat(importer.importFile(COMPANY, csv).updated()).isEqualTo(1);
        assertThat(review.resolveHeld(COMPANY, held.claimNumber(), user).decision()).isEqualTo(CoolingOffPolicy.Decision.REFUSE);
        assertThat(review.listForReview(COMPANY, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 2, 1))).hasSize(2);
    }
}
