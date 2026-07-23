package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One Open-Meteo geocoding hit. Only the fields the domain needs are bound; the rest
 * (feature codes, admin ids, postcodes) are ignored. {@code admin1}, {@code country},
 * {@code countryCode} and {@code population} may be absent for smaller places.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeocodingResult(
        long id,
        String name,
        String admin1,
        String country,
        @JsonProperty("country_code") String countryCode,
        double latitude,
        double longitude,
        String timezone,
        Long population) {
}
