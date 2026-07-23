package com.weather.backend.domain.model;

/**
 * One geocoding suggestion from Open-Meteo. {@code admin1}, {@code country},
 * {@code countryCode} and {@code population} may be absent for smaller places; the
 * display {@code label} is composed in the service, not stored here.
 */
public record GeoLocation(
        long id,
        String name,
        String admin1,
        String country,
        String countryCode,
        double latitude,
        double longitude,
        String timezone,
        Long population) {
}
