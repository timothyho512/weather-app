package com.weather.backend.web.dto;

import java.time.Instant;

/**
 * The single error shape returned by every failed request. Carries a machine-readable {@code code}
 * and a safe, human {@code message} — never an upstream/DB detail or stack trace (see
 * {@link com.weather.backend.web.ApiExceptionHandler}).
 */
public record ApiError(Instant timestamp, int status, String code, String message) {
}
