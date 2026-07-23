package com.weather.backend.infra.openmeteo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The columnar {@code daily} block: parallel arrays where index {@code i} across all lists is
 * one day. {@code precipitationProbabilityMax} elements are boxed so an absent value carries
 * through as {@code null}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ForecastDaily(
        List<String> time,
        @JsonProperty("weather_code") List<Integer> weatherCode,
        @JsonProperty("temperature_2m_max") List<Double> temperatureMax,
        @JsonProperty("temperature_2m_min") List<Double> temperatureMin,
        @JsonProperty("precipitation_probability_max") List<Integer> precipitationProbabilityMax,
        @JsonProperty("wind_speed_10m_max") List<Double> windSpeedMax) {
}
