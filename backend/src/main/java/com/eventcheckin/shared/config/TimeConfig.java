package com.eventcheckin.shared.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * All event times are Cebu local time (Asia/Manila, UTC+8).
 * Times are stored as timestamptz in the database and converted here for display and rules.
 */
@Configuration
public class TimeConfig {

    public static final ZoneId CEBU = ZoneId.of("Asia/Manila");

    /** Injected everywhere "now" is needed, so tests can fix the time. */
    @Bean
    public Clock clock() {
        return Clock.system(CEBU);
    }
}
