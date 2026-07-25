package com.weather.backend.web;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.exception.FavouriteNotFoundException;
import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.web.dto.ApiError;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;

/**
 * Maps exceptions to the single {@link ApiError} shape, keeping internals off the wire.
 *
 * <p>Two sources of exceptions, handled differently:
 * <ul>
 *   <li><b>Domain</b> failures ({@link FavouriteExistsException}, {@link UpstreamException}, …) get explicit
 *       {@code @ExceptionHandler}s mapping each to its contract status. Handlers are per-type so Spring picks
 *       the most specific — {@link UpstreamTimeoutException} (504) wins over its parent {@link UpstreamException}
 *       (502).</li>
 *   <li><b>Framework</b> MVC failures (unreadable/empty body, wrong method, wrong content-type, unknown route,
 *       bean-validation) are handled by the extended {@link ResponseEntityExceptionHandler}, which already
 *       chooses the correct 4xx status. We only override {@link #handleExceptionInternal} to re-render its
 *       response into our {@code ApiError} shape.</li>
 * </ul>
 * Anything unmapped falls through to a generic 500 with the real cause logged, never returned.
 *
 * <p>The timestamp is {@link Instant#now()} rather than an injected {@code Clock}: it is diagnostic
 * only, asserted by no test, so requiring a Clock bean in every web slice would be cost without value.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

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

    /**
     * Constraint failures on {@code @RequestParam}/{@code @PathVariable} of a {@code @Validated} controller
     * arrive as this (method-level bean validation), which {@link ResponseEntityExceptionHandler} does not
     * cover — so it needs an explicit mapping to the same 400 as the framework validation failures.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException e) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "The request was invalid.");
    }

    /** Anything unmapped is an unexpected fault: log the cause, return a generic 500 with no detail. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception e) {
        log.error("Unexpected error handling request", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.");
    }

    /**
     * The single hook every {@link ResponseEntityExceptionHandler} handler funnels through. The base class
     * has already resolved the correct status; we discard its default body and substitute {@code ApiError},
     * preserving any headers it set (e.g. {@code Allow} on a 405).
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ApiError apiError = new ApiError(Instant.now(), statusCode.value(), codeFor(statusCode), messageFor(statusCode));
        return new ResponseEntity<>(apiError, headers, statusCode);
    }

    private static ResponseEntity<ApiError> build(HttpStatus status, String code, String message) {
        ApiError body = new ApiError(Instant.now(), status.value(), code, message);
        return ResponseEntity.status(status).body(body);
    }

    /** A 400 is the contract's {@code VALIDATION_ERROR}; other framework statuses reuse their standard name. */
    private static String codeFor(HttpStatusCode status) {
        if (status.value() == HttpStatus.BAD_REQUEST.value()) {
            return "VALIDATION_ERROR";
        }
        HttpStatus resolved = HttpStatus.resolve(status.value());
        return resolved != null ? resolved.name() : "ERROR";
    }

    private static String messageFor(HttpStatusCode status) {
        if (status.value() == HttpStatus.BAD_REQUEST.value()) {
            return "The request was invalid.";
        }
        HttpStatus resolved = HttpStatus.resolve(status.value());
        return resolved != null ? resolved.getReasonPhrase() : "Error";
    }
}
