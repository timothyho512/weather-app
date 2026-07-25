package com.weather.backend.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The POST body for creating a favourite. Coordinates are boxed {@link Double} so a missing value
 * fails {@code @NotNull} (a primitive would default to 0.0 and pass silently). Bounds and label
 * length are enforced here at the edge, before the request reaches the service.
 */
public record CreateFavouriteRequest(
        @NotBlank @Size(max = 200) String label,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {
}
