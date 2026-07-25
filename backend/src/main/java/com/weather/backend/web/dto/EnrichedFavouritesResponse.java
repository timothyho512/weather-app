package com.weather.backend.web.dto;

import java.util.List;

/** The {@code expand=weather} dashboard envelope: each favourite flattened with its live weather. */
public record EnrichedFavouritesResponse(List<FavouriteWeatherDto> favourites) {
}
