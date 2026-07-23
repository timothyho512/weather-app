package com.weather.backend.domain.model;

import java.time.Instant;
import java.util.UUID;

/** A place the user has saved. Persisted; coordinates are its natural identity. */
public record Favourite(
        UUID id,
        String label,
        double latitude,
        double longitude,
        Instant createdAt) {
}
