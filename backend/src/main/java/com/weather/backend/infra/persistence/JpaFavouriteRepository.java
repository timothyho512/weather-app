package com.weather.backend.infra.persistence;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.port.FavouriteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of the {@link FavouriteRepository} port: maps the domain {@link Favourite} to
 * and from {@link FavouriteEntity} and translates the DB uniqueness violation into the domain's
 * {@link FavouriteExistsException}, so the core stays free of both JPA and Spring's data-access
 * exceptions.
 */
@Repository
class JpaFavouriteRepository implements FavouriteRepository {

    // NUMERIC(9,6): coordinates double as the natural key, so store them at a fixed scale for
    // exact equality on the (latitude, longitude) uniqueness constraint.
    private static final int COORDINATE_SCALE = 6;

    private final FavouriteCrudRepository crud;

    JpaFavouriteRepository(FavouriteCrudRepository crud) {
        this.crud = crud;
    }

    @Override
    public Favourite save(Favourite favourite) {
        try {
            // saveAndFlush forces the INSERT (and the constraint check) now, so a duplicate surfaces
            // here as DataIntegrityViolationException rather than later at transaction commit —
            // outside this try/catch, where we could no longer translate it.
            FavouriteEntity saved = crud.saveAndFlush(toEntity(favourite));
            return toDomain(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new FavouriteExistsException("A favourite already exists at those coordinates");
        }
    }

    @Override
    public List<Favourite> findAll() {
        return crud.findAll().stream().map(JpaFavouriteRepository::toDomain).toList();
    }

    @Override
    public Optional<Favourite> findById(UUID id) {
        return crud.findById(id).map(JpaFavouriteRepository::toDomain);
    }

    @Override
    public boolean deleteById(UUID id) {
        // A single atomic DELETE returning the row count: it honours the port's boolean (the web
        // layer turns false into a 404) without a separate existsById read, which would race — two
        // concurrent deletes could both see the row and both report success.
        return crud.deleteFavouriteById(id) == 1;
    }

    private static FavouriteEntity toEntity(Favourite favourite) {
        return new FavouriteEntity(
                favourite.id(),
                favourite.label(),
                toFixedScale(favourite.latitude()),
                toFixedScale(favourite.longitude()),
                favourite.createdAt());
    }

    private static Favourite toDomain(FavouriteEntity entity) {
        return new Favourite(
                entity.getId(),
                entity.getLabel(),
                entity.getLatitude().doubleValue(),
                entity.getLongitude().doubleValue(),
                entity.getCreatedAt());
    }

    private static BigDecimal toFixedScale(double coordinate) {
        return BigDecimal.valueOf(coordinate).setScale(COORDINATE_SCALE, java.math.RoundingMode.HALF_UP);
    }
}
