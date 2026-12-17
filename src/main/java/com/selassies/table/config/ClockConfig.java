package com.selassies.table.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the clock used for timestamps, so tests can replace it.
 */
@Configuration
public class ClockConfig {

    /**
     * The UTC system clock.
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
