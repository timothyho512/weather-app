package com.weather.backend.web.dto;

import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.model.LocationSuggestion;

/**
 * One autocomplete result on the wire: the provider's {@link GeoLocation} fields hoisted flat and
 * joined with the service-derived {@code label}. Nullable provider fields ({@code admin1},
 * {@code country}, {@code countryCode}, {@code population}) pass through as {@code null}.
 */
public record LocationSuggestionDto(
        long id,
        String name,
        String admin1,
        String country,
        String countryCode,
        String label,
        double latitude,
        double longitude,
        String timezone,
        Long population) {

    public static LocationSuggestionDto from(LocationSuggestion suggestion) {
        GeoLocation location = suggestion.location();
        return new LocationSuggestionDto(
                location.id(),
                location.name(),
                location.admin1(),
                location.country(),
                location.countryCode(),
                suggestion.label(),
                location.latitude(),
                location.longitude(),
                location.timezone(),
                location.population());
    }
}
