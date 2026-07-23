package com.weather.backend.infra.openmeteo;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Open-Meteo integration settings, bound from {@code open-meteo.*} in application.properties.
 * Keeps hosts, timeouts and forecast length out of the code (no magic numbers).
 */
@ConfigurationProperties(prefix = "open-meteo")
public record OpenMeteoProperties(
        String geocodingUrl,
        String forecastUrl,
        Duration connectTimeout,
        Duration readTimeout,
        int forecastDays) {
}
