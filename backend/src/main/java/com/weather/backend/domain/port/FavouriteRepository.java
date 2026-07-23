package com.weather.backend.domain.port;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.model.Favourite;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The favourites persistence seam, expressed in domain terms only (no JPA). The adapter in
 * the infrastructure ring implements it; services depend on this interface, so they can be
 * unit-tested with an in-memory fake.
 */
public interface FavouriteRepository {

    /**
     * Persists a new favourite.
     *
     * @throws FavouriteExistsException if a favourite already exists at these coordinates
     */
    Favourite save(Favourite favourite);

    List<Favourite> findAll();

    Optional<Favourite> findById(UUID id);

    /** @return {@code true} if a favourite was deleted, {@code false} if none existed (→ 404). */
    boolean deleteById(UUID id);
}
