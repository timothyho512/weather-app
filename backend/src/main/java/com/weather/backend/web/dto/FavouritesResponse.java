package com.weather.backend.web.dto;

import com.weather.backend.domain.model.Favourite;

import java.util.List;

/**
 * The plain favourites envelope. The stored {@link Favourite} record serialises straight through —
 * its fields already are the wire shape. An empty list is a valid 200.
 */
public record FavouritesResponse(List<Favourite> favourites) {
}
