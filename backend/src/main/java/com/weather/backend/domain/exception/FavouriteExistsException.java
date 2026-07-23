package com.weather.backend.domain.exception;

/**
 * Thrown when saving a favourite whose coordinates already exist. This is an <em>expected</em>
 * outcome (the DB unique constraint is the source of truth), mapped to 409 at the web layer —
 * not a bug, so it extends {@link RuntimeException} for unchecked propagation through the port.
 */
public class FavouriteExistsException extends RuntimeException {

    public FavouriteExistsException(String message) {
        super(message);
    }
}
