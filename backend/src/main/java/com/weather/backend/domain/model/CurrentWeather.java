package com.weather.backend.domain.model;

import java.time.LocalDateTime;

/** Current conditions at a point. Shared by the forecast and the favourites view. */
public record CurrentWeather(
        LocalDateTime time,
        double temperature,
        double apparentTemperature,
        int humidity,
        int weatherCode,
        double windSpeed,
        double precipitation) {
}
