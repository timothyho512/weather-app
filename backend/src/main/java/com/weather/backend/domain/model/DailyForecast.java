package com.weather.backend.domain.model;

import java.time.LocalDate;

/** One daily entry (the forecast carries the next 7 days). */
public record DailyForecast(
        LocalDate date,
        int weatherCode,
        double temperatureMax,
        double temperatureMin,
        int precipitationProbabilityMax,
        double windSpeedMax) {
}
