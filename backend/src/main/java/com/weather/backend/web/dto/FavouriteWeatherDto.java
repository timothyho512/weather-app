package com.weather.backend.web.dto;

import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.model.FavouriteStatus;
import com.weather.backend.domain.model.FavouriteWeather;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One enriched favourite on the wire: the stored {@link Favourite} fields hoisted flat, plus the
 * dashboard's {@code status}, {@code current} and {@code alerts}. On {@link FavouriteStatus#UNAVAILABLE}
 * the domain leaves {@code current} null and {@code alerts} empty; this passes that through unchanged.
 */
public record FavouriteWeatherDto(
        UUID id,
        String label,
        double latitude,
        double longitude,
        Instant createdAt,
        FavouriteStatus status,
        CurrentWeather current,
        List<Alert> alerts) {

    public static FavouriteWeatherDto from(FavouriteWeather enriched) {
        Favourite favourite = enriched.favourite();
        return new FavouriteWeatherDto(
                favourite.id(),
                favourite.label(),
                favourite.latitude(),
                favourite.longitude(),
                favourite.createdAt(),
                enriched.status(),
                enriched.current(),
                enriched.alerts());
    }
}
