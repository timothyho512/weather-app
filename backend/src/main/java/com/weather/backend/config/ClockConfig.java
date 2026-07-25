package com.weather.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Provides the application {@link Clock}. Injected wherever timestamps are set (e.g. a favourite's
 * {@code createdAt}) so production uses the real UTC clock while tests substitute a fixed one.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
