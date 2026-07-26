package com.weather.backend.infra.openmeteo;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Cache settings for the Open-Meteo seams, bound from {@code open-meteo.cache.*}. Forecasts get a
 * short TTL (the provider refreshes them roughly every 15 min) and geocoding a long one (place
 * names and populations barely change). Max-entries caps memory so the cache can't grow unbounded.
 */
@ConfigurationProperties(prefix = "open-meteo.cache")
public record OpenMeteoCacheProperties(
        Duration forecastTtl,
        long forecastMaxEntries,
        Duration geocodingTtl,
        long geocodingMaxEntries) {
}
