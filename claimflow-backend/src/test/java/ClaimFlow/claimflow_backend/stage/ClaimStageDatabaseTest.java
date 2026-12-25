package ClaimFlow.claimflow_backend.stage;

import ClaimFlow.claimflow_backend.ClaimFlowUserPrincipal;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.MySQLContainer;

import javax.sql.DataSource;

import static ClaimFlow.claimflow_backend.stage.ClaimStage.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "stage.integration", matches = "true")
class ClaimStageDatabaseTest {
    private static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");
    private static AnnotationConfigApplicationContext context;
    private static JdbcTemplate jdbc;
    private static ClaimStageService service;
    private final ClaimFlowUserPrincipal actor = new ClaimFlowUserPrincipal(7, "test-company", "test");

    @Configuration
    @EnableTransactionManagement
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword());
        }
        @Bean DataSourceTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
        @Bean JdbcTemplate jdbcTemplate(DataSource dataSource) { return new JdbcTemplate(dataSource); }
        @Bean ClaimStageService claimStageService(JdbcTemplate jdbc) { return new ClaimStageService(jdbc); }
    }

    @BeforeAll
    static void start() {
        mysql.start();
        context = new AnnotationConfigApplicationContext(Config.class);
        jdbc = context.getBean(JdbcTemplate.class);
        service = context.getBean(ClaimStageService.class);
        jdbc.execute("""
                CREATE TABLE claim (
                    id BIGINT PRIMARY KEY, company_id CHAR(36) NOT NULL, branch_id BIGINT NOT NULL,
                    current_stage VARCHAR(40) NOT NULL, updated_by_user_id BIGINT NOT NULL,
                    closed_at DATETIME(6), reopen_count INT NOT NULL DEFAULT 0,
                    reopen_reason VARCHAR(500), cancellation_reason VARCHAR(500)
                )
                """);
        jdbc.execute("""
                CREATE TABLE user_branch (
                    company_id CHAR(36) NOT NULL, user_id BIGINT NOT NULL, branch_id BIGINT NOT NULL
                )
                """);
        jdbc.execute("""
                CREATE TABLE claim_stage_history (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY, company_id CHAR(36) NOT NULL,
                    claim_id BIGINT NOT NULL, from_stage VARCHAR(40), to_stage VARCHAR(40) NOT NULL,
                    action_type VARCHAR(30) NOT NULL, changed_by_user_id BIGINT NOT NULL,
                    branch_id BIGINT NOT NULL, changed_at DATETIME(6) NOT NULL, reason VARCHAR(500),
                    CONSTRAINT test_history_failure CHECK (to_stage <> 'DIAGNOSED')
                )
                """);
    }

    @BeforeEach
    void seed() {
        jdbc.update("DELETE FROM claim_stage_history");
        jdbc.update("DELETE FROM user_branch");
        jdbc.update("DELETE FROM claim");
        jdbc.update("INSERT INTO claim (id, company_id, branch_id, current_stage, updated_by_user_id) VALUES (12, 'test-company', 4, 'REGISTERED', 7)");
        jdbc.update("INSERT INTO user_branch VALUES ('test-company', 7, 4)");
    }

    @Test
    void allowedMovePersistsStageActorAndTime() {
        assertEquals(PARTNER_ASSIGNED, service.move(12, actor,
                new ClaimStageService.MoveRequest(PARTNER_ASSIGNED, null, false)).stage());
        assertEquals("PARTNER_ASSIGNED", stage());
        assertEquals(1, historyCount());
        assertEquals(7L, jdbc.queryForObject("SELECT changed_by_user_id FROM claim_stage_history", Long.class));
        assertEquals(4L, jdbc.queryForObject("SELECT branch_id FROM claim_stage_history", Long.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM claim_stage_history WHERE changed_at IS NOT NULL AND from_stage = 'REGISTERED' AND to_stage = 'PARTNER_ASSIGNED'", Integer.class));
    }

    @Test
    void disallowedMoveLeavesStageAndHistoryUnchanged() {
        var error = assertThrows(ResponseStatusException.class, () -> service.move(12, actor,
                new ClaimStageService.MoveRequest(CLOSED, null, false)));
        assertEquals(409, error.getStatusCode().value());
        assertEquals("REGISTERED", stage());
        assertEquals(0, historyCount());
    }

    @Test
    void historyFailureRollsBackTheStageUpdate() {
        service.move(12, actor, new ClaimStageService.MoveRequest(PARTNER_ASSIGNED, null, false));
        assertThrows(org.springframework.dao.DataAccessException.class, () -> service.move(12, actor,
                new ClaimStageService.MoveRequest(DIAGNOSED, null, false)));
        assertEquals("PARTNER_ASSIGNED", stage());
        assertEquals(1, historyCount());
    }

    @Test
    void otherCompanyOrBranchCannotMoveClaim() {
        for (var outsider : new ClaimFlowUserPrincipal[]{
                new ClaimFlowUserPrincipal(7, "other-company", "test"),
                new ClaimFlowUserPrincipal(8, "test-company", "test")}) {
            var error = assertThrows(ResponseStatusException.class, () -> service.move(12, outsider,
                    new ClaimStageService.MoveRequest(PARTNER_ASSIGNED, null, false)));
            assertEquals(404, error.getStatusCode().value());
        }
        assertEquals("REGISTERED", stage());
        assertEquals(0, historyCount());
    }

    private String stage() {
        return jdbc.queryForObject("SELECT current_stage FROM claim WHERE id = 12", String.class);
    }
    private int historyCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM claim_stage_history", Integer.class);
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
        mysql.stop();
    }
}
