package com.weather.backend.domain.exception;

/**
 * An upstream provider (Open-Meteo) failed or was unreachable. Unexpected from our side —
 * mapped to {@code 502 UPSTREAM_ERROR} at the web layer, never leaking the provider's detail.
 */
public class UpstreamException extends RuntimeException {

    public UpstreamException(String message) {
        super(message);
    }

    public UpstreamException(String message, Throwable cause) {
        super(message, cause);
    }
}
