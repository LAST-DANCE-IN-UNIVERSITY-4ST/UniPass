package vn.unipass.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** One clock for every time rule, so tests can pass a fixed one. Source: docs/agent/unit-test.md §4 (time is a port). */
@Configuration
public class ClockConfig {

    /** System clock in UTC; display code converts to Vietnam time. Source: unit-test.md §4. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
