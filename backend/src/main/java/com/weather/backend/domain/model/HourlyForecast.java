package com.weather.backend.domain.model;

import java.time.LocalDateTime;

/**
 * One hourly entry (the forecast carries the next 24). {@code precipitationProbability} is a
 * nullable {@link Integer}: Open-Meteo can genuinely have no probability for an hour, and a
 * {@code null} says "unknown" honestly rather than fabricating {@code 0%}.
 */
public record HourlyForecast(
        LocalDateTime time,
        double temperature,
        int weatherCode,
        Integer precipitationProbability) {
}
