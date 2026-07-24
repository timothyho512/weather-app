package com.weather.backend.domain.model;

/**
 * A geocoding suggestion enriched with its display {@code label} — the service's output for the
 * autocomplete endpoint. Wraps the provider-shaped {@link GeoLocation} rather than duplicating its
 * fields; the label is derived (composed from name/region/country), so it lives here, not on
 * {@link GeoLocation}.
 */
public record LocationSuggestion(GeoLocation location, String label) {
}
