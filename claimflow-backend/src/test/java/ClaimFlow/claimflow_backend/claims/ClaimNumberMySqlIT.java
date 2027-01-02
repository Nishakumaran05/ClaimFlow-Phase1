package ClaimFlow.claimflow_backend.claims;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=never"
})
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class ClaimNumberMySqlIT {
    private static final GenericContainer<?> MYSQL = new GenericContainer<>(DockerImageName.parse("mysql:8.4"))
            .withEnv("MYSQL_DATABASE", "claimflow_validation")
            .withEnv("MYSQL_USER", "claimflow")
            .withEnv("MYSQL_PASSWORD", "test-only-password")
            .withEnv("MYSQL_ROOT_PASSWORD", "test-only-root-password")
            .withExposedPorts(3306)
            .waitingFor(Wait.forListeningPort())
            .withStartupTimeout(java.time.Duration.ofMinutes(3));

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        MYSQL.start();
        properties.add("spring.datasource.url", () -> "jdbc:mysql://" + MYSQL.getHost() + ":"
                + MYSQL.getMappedPort(3306) + "/claimflow_validation?allowPublicKeyRetrieval=true&useSSL=false");
        properties.add("spring.datasource.username", () -> "claimflow");
        properties.add("spring.datasource.password", () -> "test-only-password");
        properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
    }

    @AfterAll
    static void stopDatabase() {
        MYSQL.stop();
    }

    @TestConfiguration
    static class FixedTime {
        @Bean
        @Primary
        Clock validationClock() {
            return Clock.fixed(Instant.parse("2026-12-25T12:00:00Z"), ZoneOffset.UTC);
        }
        @Bean
        @Primary
        ClaimStageWorkflow exampleStageWorkflow() {
            return new ClaimStageWorkflow(new ApprovedClaimDocumentGate(new ClaimDocumentChecklist(
                    Map.of(ClaimDocumentChecklist.ClaimType.EW, Set.of(
                            ClaimDocumentChecklist.DocumentKind.PURCHASE_INVOICE,
                            ClaimDocumentChecklist.DocumentKind.FAULT_PHOTO)))));
        }
    }

    @Autowired ClaimStageService stageService;
    @Autowired ClaimDocumentRecordService documentRecords;
    @Autowired ClaimRegistrationService service;
    @Autowired JdbcTemplate jdbc;

    @Test
    void migrationsAndTwentyParallelRegistrations() throws Exception {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM flyway_schema_history WHERE version = '12' AND success = 1
                """, Integer.class)).isEqualTo(1);

        jdbc.update("INSERT INTO organisation (id, name, code) VALUES (12, 'Validation', 'VAL')");
        jdbc.update("INSERT INTO role (id, name, company_id) VALUES (30, 'TEST', 12)");
        jdbc.update("""
                INSERT INTO app_user (id, organisation_id, company_id, role_id, full_name, email, username, password_hash)
                VALUES (100, 12, 12, 30, 'Test User', 'test@example.invalid', 'test', 'unused')
                """);
        jdbc.update("""
                INSERT INTO branch (id, organisation_id, company_id, name, code)
                VALUES (1, 12, 12, 'Test branch', 'CHN')
                """);

        jdbc.update("""
                INSERT INTO customer_plan (id, company_id, plan_no, plan_type, category, invoice_dt, plan_end)
                VALUES (10, 12, 'TEST-10', 'EXTENDED_WARRANTY', 'FRIDGE', '2024-01-01', '2027-12-31')
                """);

        int count = 20;
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch ready = new CountDownLatch(count);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < count; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!start.await(30, TimeUnit.SECONDS)) throw new TimeoutException("start");
                    return service.register(12, 1, 100, 10, LocalDate.of(2026, 6, 1));
                }));
            }
            assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<String> numbers = new ArrayList<>();
            for (Future<String> future : futures) numbers.add(future.get(90, TimeUnit.SECONDS));
            List<String> expected = IntStream.rangeClosed(1, count)
                    .mapToObj(n -> String.format(Locale.ROOT, "12-CHN-2026-%06d", n)).toList();
            assertThat(numbers).containsExactlyInAnyOrderElementsOf(expected);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM claim", Integer.class)).isEqualTo(count);
            verifyStageHistoryAndDocuments();
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    private void verifyStageHistoryAndDocuments() {
        Long claimId = jdbc.queryForObject("SELECT MIN(id) FROM claim", Long.class);
        jdbc.update("UPDATE customer_plan SET plan_type = 'EW' WHERE id = 10");
        stageService.changeStage(12, claimId, 100, ClaimStageWorkflow.Stage.PARTNER_ASSIGNED, null);
        stageService.changeStage(12, claimId, 100, ClaimStageWorkflow.Stage.DIAGNOSED, null);
        stageService.changeStage(12, claimId, 100, ClaimStageWorkflow.Stage.ESTIMATE_SUBMITTED, null);
        stageService.changeStage(12, claimId, 100, ClaimStageWorkflow.Stage.APPROVED_REPAIR, null);

        assertThatThrownBy(() -> stageService.changeStage(12, claimId, 100,
                ClaimStageWorkflow.Stage.REPAIRED, null)).hasMessageContaining("missing");
        assertThat(jdbc.queryForObject("SELECT status FROM claim WHERE id = ?", String.class, claimId))
                .isEqualTo("APPROVED_REPAIR");

        for (String kind : Set.of("PURCHASE_INVOICE", "FAULT_PHOTO")) {
            documentRecords.record(12, claimId, ClaimDocumentChecklist.DocumentKind.valueOf(kind), "test-" + kind);
        }
        stageService.changeStage(12, claimId, 100, ClaimStageWorkflow.Stage.REPAIRED, null);
        assertThat(jdbc.queryForObject("SELECT status FROM claim WHERE id = ?", String.class, claimId))
                .isEqualTo("REPAIRED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM stage_history WHERE claim_id = ?",
                Integer.class, claimId)).isEqualTo(5);
    }}



