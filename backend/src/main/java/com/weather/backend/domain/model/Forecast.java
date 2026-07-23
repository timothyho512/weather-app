package com.weather.backend.domain.model;

import java.util.List;

/** A full forecast for a point: current conditions plus 24 hourly and 7 daily entries. */
public record Forecast(
        ForecastLocation location,
        Units units,
        CurrentWeather current,
        List<HourlyForecast> hourly,
        List<DailyForecast> daily) {
}
