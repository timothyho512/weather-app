package com.weather.backend.infra.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA mapping of a favourite row. Infrastructure-only: the domain {@link
 * com.weather.backend.domain.model.Favourite} record stays free of JPA. Coordinates are stored as
 * fixed-precision {@code NUMERIC(9,6)} so the {@code (latitude, longitude)} uniqueness constraint
 * compares exactly, rather than with fragile floating-point equality.
 */
@Entity
@Table(name = "favourites",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_favourites_coordinates", columnNames = {"latitude", "longitude"}))
class FavouriteEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** JPA requires a no-args constructor; not for application use. */
    protected FavouriteEntity() {
    }

    FavouriteEntity(UUID id, String label, BigDecimal latitude, BigDecimal longitude, Instant createdAt) {
        this.id = id;
        this.label = label;
        this.latitude = latitude;
        this.longitude = longitude;
        this.createdAt = createdAt;
    }

    UUID getId() {
        return id;
    }

    String getLabel() {
        return label;
    }

    BigDecimal getLatitude() {
        return latitude;
    }

    BigDecimal getLongitude() {
        return longitude;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
