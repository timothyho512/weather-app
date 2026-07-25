package com.weather.backend.domain.exception;

/**
 * Thrown when an operation targets a favourite id that does not exist. An <em>expected</em> outcome
 * (the client asked to delete something already gone), mapped to 404 at the web layer. The service
 * signals absence with a boolean return; the controller raises this so the service stays HTTP-agnostic.
 */
public class FavouriteNotFoundException extends RuntimeException {

    public FavouriteNotFoundException(String message) {
        super(message);
    }
}
