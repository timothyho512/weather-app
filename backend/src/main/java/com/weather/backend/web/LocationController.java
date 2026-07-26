package com.weather.backend.web;

import com.weather.backend.service.LocationService;
import com.weather.backend.web.dto.LocationSuggestionDto;
import com.weather.backend.web.dto.LocationsResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autocomplete suggestions for a search string. Thin: validates the query/limit bounds, calls the
 * one service method, and flattens each {@code LocationSuggestion} into the {@code results} envelope.
 */
@RestController
@RequestMapping("/api/v1/locations")
@Validated
public class LocationController {

    private static final int DEFAULT_LIMIT = 10;
    // Open-Meteo caps geocoding responses at 100 and offers no pagination, so 100 is the most a
    // caller can ever reach. The client fetches this wide and reveals results progressively
    // client-side (docs/API.md §1, docs/FRONTEND.md §5).
    private static final int MAX_LIMIT = 100;

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    public LocationsResponse locations(
            @RequestParam @NotBlank @Size(max = 100) String query,
            @RequestParam(defaultValue = "" + DEFAULT_LIMIT) @Min(1) @Max(MAX_LIMIT) int limit) {
        var results = locationService.suggest(query, limit).stream()
                .map(LocationSuggestionDto::from)
                .toList();
        return new LocationsResponse(results);
    }
}
