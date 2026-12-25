package ClaimFlow.claimflow_backend.claims;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
class ClaimRegistrationServiceTest {
    @TestConfiguration
    static class FixedTime {
        @Bean
        @Primary
        Clock fixedClaimClock() {
            return Clock.fixed(Instant.parse("2026-12-25T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired ClaimRegistrationService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;

    @BeforeEach
    void prepareBranches() {
        jdbc.update("DELETE FROM claim");
        jdbc.update("DELETE FROM claim_number_counter");
        jdbc.update("DELETE FROM branch");
        jdbc.update("INSERT INTO branch (id, organisation_id, company_id, code) VALUES (1, 12, 12, 'CHN')");
        jdbc.update("INSERT INTO branch (id, organisation_id, company_id, code) VALUES (2, 12, 12, 'BLR')");
    }

    @Test
    void twentyParallelRegistrationsAreConsecutive() throws Exception {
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
                    return service.register(12, 1, 100);
                }));
            }
            assertThat(ready.await(30, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<String> numbers = new ArrayList<>();
            for (Future<String> future : futures) numbers.add(future.get(60, TimeUnit.SECONDS));
            List<String> expected = IntStream.rangeClosed(1, count)
                    .mapToObj(n -> String.format(Locale.ROOT, "12-CHN-2026-%06d", n)).toList();
            assertThat(numbers).containsExactlyInAnyOrderElementsOf(expected);
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM claim", Integer.class)).isEqualTo(count);
        } finally {
            start.countDown();
            pool.shutdownNow();
            pool.awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    @Test
    void rollbackDoesNotConsumeNumberAndBranchesAreIndependent() {
        assertThatThrownBy(() -> transactions.executeWithoutResult(status -> {
            service.register(12, 1, 100);
            throw new IllegalStateException("rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(service.register(12, 1, 100)).isEqualTo("12-CHN-2026-000001");
        assertThat(service.register(12, 2, 100)).isEqualTo("12-BLR-2026-000001");
        assertThat(service.register(12, 1, 100)).isEqualTo("12-CHN-2026-000002");
    }
}
