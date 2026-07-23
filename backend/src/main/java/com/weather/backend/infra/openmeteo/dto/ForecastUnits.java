package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The {@code current_units} block — the unit string for each field we request. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastUnits(
        @JsonProperty("temperature_2m") String temperature,
        @JsonProperty("wind_speed_10m") String windSpeed,
        String precipitation,
        @JsonProperty("relative_humidity_2m") String humidity) {
}
