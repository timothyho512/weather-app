package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The columnar {@code hourly} block: parallel arrays where index {@code i} across all lists is
 * one hour. Elements are boxed so a {@code null} (e.g. an absent precipitation probability)
 * parses safely and is carried through rather than fabricated.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastHourly(
        List<String> time,
        @JsonProperty("temperature_2m") List<Double> temperature,
        @JsonProperty("weather_code") List<Integer> weatherCode,
        @JsonProperty("precipitation_probability") List<Integer> precipitationProbability) {
}
