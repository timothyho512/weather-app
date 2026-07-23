package com.weather.backend.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the Open-Meteo integration. Bound from the {@code open-meteo.*}
 * properties so hosts, timeouts, and forecast length are configurable rather than
 * hard-coded magic values.
 */
@ConfigurationProperties(prefix = "open-meteo")
public record OpenMeteoProperties(
		String geocodingUrl,
		String forecastUrl,
		Duration connectTimeout,
		Duration readTimeout,
		int forecastDays) {
}
