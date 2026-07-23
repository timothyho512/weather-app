package com.weather.backend.domain.model;

import java.util.List;

/**
 * A favourite enriched with its live weather for the dashboard. When {@code status} is
 * {@code UNAVAILABLE} (upstream fetch failed), {@code current} and {@code alerts} are absent.
 */
public record FavouriteWeather(
        Favourite favourite,
        FavouriteStatus status,
        CurrentWeather current,
        List<Alert> alerts) {
}
