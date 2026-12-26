package ClaimFlow.claimflow_backend.loader;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoaderStartupReportTest {
    @Configuration
    static class TestConfig {
        @Bean BackgroundLoader loader() { return mock(BackgroundLoader.class); }
        @Bean LoaderStartupReport reporter(BackgroundLoader loader) {
            return new LoaderStartupReport(loader, "SAS");
        }
    }

    @Test
    void readyEventReadsTheSummaryOnTheBackgroundExecutor() throws Exception {
        try (var context = new AnnotationConfigApplicationContext(LoaderReportingConfig.class, TestConfig.class)) {
            var loader = context.getBean(BackgroundLoader.class);
            var called = new CountDownLatch(1);
            var thread = new AtomicReference<String>();
            when(loader.latestCompletedImport("SAS")).thenAnswer(invocation -> {
                thread.set(Thread.currentThread().getName());
                called.countDown();
                return Optional.of(new BackgroundLoader.ImportSummary("test.csv", 3, 1, 1, 1, "COMPLETED"));
            });
            context.publishEvent(new ApplicationReadyEvent(
                    new SpringApplication(LoaderStartupReport.class), new String[0], context, Duration.ZERO));
            assertTrue(called.await(5, TimeUnit.SECONDS));
            assertTrue(thread.get().startsWith("import-report-"));
            verify(loader, never()).run(any(String[].class));
        }
    }
}
