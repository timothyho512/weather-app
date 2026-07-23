package com.weather.backend.infra.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

/**
 * Spring Data CRUD interface over {@link FavouriteEntity}. Spring generates the implementation at
 * runtime. It is an infrastructure detail used by {@link JpaFavouriteRepository}; services depend on
 * the domain port, never on this.
 */
interface FavouriteCrudRepository extends JpaRepository<FavouriteEntity, UUID> {

    /**
     * Deletes by id in a single statement and reports the row count, so the caller can tell a real
     * deletion from a no-op without a separate {@code existsById} read (which would race). Returns
     * {@code 1} when a row was removed, {@code 0} when none matched.
     *
     * <p>This bulk query runs straight against the DB, bypassing the persistence context, so
     * {@code flushAutomatically} pushes pending changes first (a just-saved row is visible to the
     * delete) and {@code clearAutomatically} evicts the now-stale cached entity (a later read in the
     * same transaction sees the row gone).
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from FavouriteEntity f where f.id = :id")
    int deleteFavouriteById(@Param("id") UUID id);
}
