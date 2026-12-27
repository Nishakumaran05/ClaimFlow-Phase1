package ClaimFlow.claimflow_backend.claims;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClaimClockConfiguration {
    @Bean
    Clock claimClock() {
        return Clock.systemUTC();
    }
}
