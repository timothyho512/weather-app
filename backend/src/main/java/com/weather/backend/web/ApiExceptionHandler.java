package com.weather.backend.web;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.exception.FavouriteNotFoundException;
import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.web.dto.ApiError;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

/**
 * Maps exceptions to the single {@link ApiError} shape, keeping internals off the wire. Handlers are
 * per-type so Spring picks the most specific — {@link UpstreamTimeoutException} (504) wins over its
 * parent {@link UpstreamException} (502). Expected failures map to their contract status; anything
 * unmapped falls through to a generic 500 with the real cause logged, never returned.
 *
 * <p>The timestamp is {@link Instant#now()} rather than an injected {@code Clock}: it is diagnostic
 * only, asserted by no test, so requiring a Clock bean in every web slice would be cost without value.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(FavouriteExistsException.class)
    public ResponseEntity<ApiError> handleFavouriteExists(FavouriteExistsException e) {
        return build(HttpStatus.CONFLICT, "FAVOURITE_EXISTS", "A favourite already exists at these coordinates.");
    }

    @ExceptionHandler(FavouriteNotFoundException.class)
    public ResponseEntity<ApiError> handleFavouriteNotFound(FavouriteNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, "FAVOURITE_NOT_FOUND", "No favourite found with that id.");
    }

    @ExceptionHandler(UpstreamTimeoutException.class)
    public ResponseEntity<ApiError> handleUpstreamTimeout(UpstreamTimeoutException e) {
        return build(HttpStatus.GATEWAY_TIMEOUT, "UPSTREAM_TIMEOUT", "The weather provider did not respond in time.");
    }

    @ExceptionHandler(UpstreamException.class)
    public ResponseEntity<ApiError> handleUpstream(UpstreamException e) {
        return build(HttpStatus.BAD_GATEWAY, "UPSTREAM_ERROR", "The weather provider is currently unavailable.");
    }

    /** Every flavour of bad request input collapses to one 400. */
    @ExceptionHandler({
            ConstraintViolationException.class,
            HandlerMethodValidationException.class,
            MethodArgumentNotValidException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleValidation(Exception e) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "One or more request parameters are invalid.");
    }

    /** Anything unmapped is an unexpected fault: log the cause, return a generic 500 with no detail. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception e) {
        log.error("Unexpected error handling request", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.");
    }

    private static ResponseEntity<ApiError> build(HttpStatus status, String code, String message) {
        ApiError body = new ApiError(Instant.now(), status.value(), code, message);
        return ResponseEntity.status(status).body(body);
    }
}
