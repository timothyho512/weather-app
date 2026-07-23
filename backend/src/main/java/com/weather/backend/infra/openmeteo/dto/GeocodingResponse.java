package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Open-Meteo geocoding response. {@code results} is <em>absent</em> (deserialises to
 * {@code null}) when nothing matches — not an empty array — so the adapter must null-guard it.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeocodingResponse(List<GeocodingResult> results) {
}
