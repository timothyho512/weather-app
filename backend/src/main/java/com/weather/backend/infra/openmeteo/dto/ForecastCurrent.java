package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** The {@code current} block — a single reading. Its {@code time} may carry minutes (e.g. 17:45). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastCurrent(
        String time,
        @JsonProperty("temperature_2m") double temperature,
        @JsonProperty("apparent_temperature") double apparentTemperature,
        @JsonProperty("relative_humidity_2m") int humidity,
        @JsonProperty("weather_code") int weatherCode,
        @JsonProperty("wind_speed_10m") double windSpeed,
        double precipitation) {
}
