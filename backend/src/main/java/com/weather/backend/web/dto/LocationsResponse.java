package com.weather.backend.web.dto;

import java.util.List;

/** The autocomplete envelope: an empty list is a valid 200 (empty state), not an error. */
public record LocationsResponse(List<LocationSuggestionDto> results) {
}
