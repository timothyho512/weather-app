package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Open-Meteo forecast response. The top level carries the snapped location metadata plus three
 * nested blocks: {@code current} (single reading), and the <em>columnar</em> {@code hourly} and
 * {@code daily} (parallel arrays the adapter zips into row objects). Units are read from
 * {@code current_units}, which lists all four we expose.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastResponse(
        double latitude,
        double longitude,
        String timezone,
        @JsonProperty("timezone_abbreviation") String timezoneAbbreviation,
        double elevation,
        @JsonProperty("current_units") ForecastUnits currentUnits,
        ForecastCurrent current,
        ForecastHourly hourly,
        ForecastDaily daily) {
}
