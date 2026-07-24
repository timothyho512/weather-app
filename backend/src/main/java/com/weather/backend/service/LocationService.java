package com.weather.backend.service;

import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.model.LocationSuggestion;
import com.weather.backend.domain.port.GeocodingClient;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Turns a search string into ranked, labelled autocomplete suggestions: re-ranks the provider's
 * matches by population (the obvious city first), composes a null-tolerant {@code City, Region,
 * Country} label, and clamps to the requested limit.
 */
@Service
public class LocationService {

    // Highest population first; unknown-population entries sort last. The sort is stable, so equal
    // (or both-unknown) entries keep the provider's relevance order as the tiebreak.
    private static final Comparator<GeoLocation> BY_POPULATION_DESC =
            Comparator.comparing(GeoLocation::population, Comparator.nullsLast(Comparator.reverseOrder()));

    private final GeocodingClient geocodingClient;

    public LocationService(GeocodingClient geocodingClient) {
        this.geocodingClient = geocodingClient;
    }

    public List<LocationSuggestion> suggest(String query, int limit) {
        return geocodingClient.search(query, limit).stream()
                .sorted(BY_POPULATION_DESC)
                .limit(limit)                       // clamp after ranking: the top-N by population
                .map(LocationService::toSuggestion)
                .toList();
    }

    private static LocationSuggestion toSuggestion(GeoLocation location) {
        return new LocationSuggestion(location, label(location));
    }

    /**
     * Composes {@code City, Region, Country}, dropping any part the provider omitted so the label
     * degrades to {@code "Lo, Belgium"} or just {@code "Lo"} rather than leaving a dangling comma.
     */
    private static String label(GeoLocation location) {
        return Stream.of(location.name(), location.admin1(), location.country())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(", "));
    }
}
