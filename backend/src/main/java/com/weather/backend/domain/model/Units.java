package com.weather.backend.domain.model;

/** The measurement units a forecast is expressed in (metric), echoed to the client. */
public record Units(
        String temperature,
        String windSpeed,
        String precipitation,
        String humidity) {
}
