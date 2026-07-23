package com.weather.backend.domain.exception;

/**
 * An upstream provider did not respond within the configured timeout. A subtype of
 * {@link UpstreamException} so callers can treat all upstream faults alike, while the web
 * layer maps this one specifically to {@code 504 UPSTREAM_TIMEOUT}.
 */
public class UpstreamTimeoutException extends UpstreamException {

    public UpstreamTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
