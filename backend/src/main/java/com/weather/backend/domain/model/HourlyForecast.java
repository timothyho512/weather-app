package com.weather.backend.domain.model;

import java.time.LocalDateTime;

/** One hourly entry (the forecast carries the next 24). */
public record HourlyForecast(
        LocalDateTime time,
        double temperature,
        int weatherCode,
        int precipitationProbability) {
}
