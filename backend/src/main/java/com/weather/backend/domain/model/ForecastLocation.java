package com.weather.backend.domain.model;

/**
 * The location metadata echoed by the forecast endpoint — distinct from
 * {@link GeoLocation} (no name/country, but carries elevation and the snapped
 * coordinates/timezone Open-Meteo actually forecast for).
 */
public record ForecastLocation(
        double latitude,
        double longitude,
        String timezone,
        String timezoneAbbreviation,
        double elevation) {
}
