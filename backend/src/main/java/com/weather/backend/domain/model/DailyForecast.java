package com.weather.backend.domain.model;

import java.time.LocalDate;

/**
 * One daily entry (the forecast carries the next 7 days). {@code precipitationProbabilityMax}
 * is a nullable {@link Integer} for the same reason as {@link HourlyForecast}: it is derived
 * from the hourly probabilities, so it is unknown ({@code null}) exactly when they are.
 */
public record DailyForecast(
        LocalDate date,
        int weatherCode,
        double temperatureMax,
        double temperatureMin,
        Integer precipitationProbabilityMax,
        double windSpeedMax) {
}
