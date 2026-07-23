package com.weather.backend.infra.persistence;

import com.weather.backend.TestcontainersConfiguration;
import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.model.Favourite;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Adapter integration test against a real Postgres (Testcontainers) — the entity mapping, the
 * fixed-precision coordinate round-trip, and the uniqueness-violation translation are all DB-level
 * behaviours a fake could not prove. {@code replace = NONE} keeps the container datasource instead
 * of an embedded DB; the adapter is {@code @Import}ed because {@code @DataJpaTest} only scans
 * entities and Spring Data repositories.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@Import({TestcontainersConfiguration.class, JpaFavouriteRepository.class})
class JpaFavouriteRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2026-07-22T18:00:00Z");

    @Autowired
    private JpaFavouriteRepository repository;

    private static Favourite favouriteAt(double latitude, double longitude, String label) {
        return new Favourite(UUID.randomUUID(), label, latitude, longitude, CREATED_AT);
    }

    @Test
    void savePersistsAFavouriteThatCanBeReadBackById() {
        Favourite saved = repository.save(favouriteAt(51.50853, -0.12574, "London"));

        Favourite found = repository.findById(saved.id()).orElseThrow();

        assertThat(found.id()).isEqualTo(saved.id());
        assertThat(found.label()).isEqualTo("London");
        assertThat(found.latitude()).isEqualTo(51.50853);
        assertThat(found.longitude()).isEqualTo(-0.12574);
        assertThat(found.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void rejectsASecondFavouriteAtTheSameCoordinates() {
        repository.save(favouriteAt(35.6895, 139.6917, "Tokyo"));

        assertThatThrownBy(() -> repository.save(favouriteAt(35.6895, 139.6917, "Tokyo again")))
                .isInstanceOf(FavouriteExistsException.class);
    }

    @Test
    void findAllReturnsEverySavedFavourite() {
        repository.save(favouriteAt(51.50853, -0.12574, "London"));
        repository.save(favouriteAt(48.85341, 2.3488, "Paris"));

        assertThat(repository.findAll()).hasSize(2);
    }

    @Test
    void findByIdReturnsEmptyWhenNoFavouriteExists() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void deleteByIdRemovesTheFavouriteAndReturnsTrue() {
        Favourite saved = repository.save(favouriteAt(51.50853, -0.12574, "London"));

        boolean deleted = repository.deleteById(saved.id());

        assertThat(deleted).isTrue();
        assertThat(repository.findById(saved.id())).isEmpty();
    }

    @Test
    void deleteByIdReturnsFalseWhenNoFavouriteExists() {
        assertThat(repository.deleteById(UUID.randomUUID())).isFalse();
    }
}
