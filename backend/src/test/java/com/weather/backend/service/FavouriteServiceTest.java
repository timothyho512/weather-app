package com.weather.backend.service;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.model.FavouriteStatus;
import com.weather.backend.domain.model.FavouriteWeather;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.port.FavouriteRepository;
import com.weather.backend.domain.port.ForecastClient;
import com.weather.backend.service.alert.FrostRule;
import com.weather.backend.service.alert.HeatRule;
import com.weather.backend.service.alert.HeavyRainRule;
import com.weather.backend.service.alert.HighWindRule;
import com.weather.backend.service.alert.SevereRule;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test for the favourites logic: CRUD delegation, deterministic stamping via an injected
 * {@link Clock}, and the dashboard fan-out (enrich each favourite with live weather + alerts,
 * degrading per-item when an upstream fetch fails). Collaborators are hand-rolled fakes — an
 * in-memory repository and a stub forecast client — while the real {@link AlertService} is wired
 * in (it is pure and already covered by its own tests). The executor runs inline so the fan-out
 * is deterministic; the concurrency itself is a performance property, not a unit-testable one.
 */
class FavouriteServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-07-25T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
    private static final Executor INLINE = Runnable::run;

    private final InMemoryFavouriteRepository repository = new InMemoryFavouriteRepository();
    private final StubForecastClient forecastClient = new StubForecastClient();
    private final AlertService alertService = new AlertService(List.of(
            new HeatRule(), new FrostRule(), new HighWindRule(), new HeavyRainRule(), new SevereRule()));
    private final FavouriteService service =
            new FavouriteService(repository, forecastClient, alertService, FIXED_CLOCK, INLINE);

    @Test
    void addStampsTheFavouriteWithAGeneratedIdAndTheClockInstantAndPersistsIt() {
        Favourite saved = service.add("London, England, United Kingdom", 51.50853, -0.12574);

        assertThat(saved.id()).isNotNull();
        assertThat(saved.label()).isEqualTo("London, England, United Kingdom");
        assertThat(saved.latitude()).isEqualTo(51.50853);
        assertThat(saved.longitude()).isEqualTo(-0.12574);
        assertThat(saved.createdAt()).isEqualTo(FIXED_INSTANT);
        assertThat(repository.findAll()).containsExactly(saved);
    }

    @Test
    void addPropagatesFavouriteExistsWhenCoordinatesAreAlreadySaved() {
        service.add("London", 51.5, -0.13);

        assertThatThrownBy(() -> service.add("Also London", 51.5, -0.13))
                .isInstanceOf(FavouriteExistsException.class);
    }

    @Test
    void listReturnsAllStoredFavourites() {
        Favourite london = service.add("London", 51.5, -0.13);
        Favourite tokyo = service.add("Tokyo", 35.69, 139.69);

        assertThat(service.list()).containsExactly(london, tokyo);
    }

    @Test
    void deleteRemovesTheFavouriteAndReportsWhetherItExisted() {
        Favourite london = service.add("London", 51.5, -0.13);

        assertThat(service.delete(london.id())).isTrue();
        assertThat(service.list()).isEmpty();
        assertThat(service.delete(london.id())).isFalse();   // already gone
    }

    @Test
    void listWithWeatherEnrichesAFavouriteWithItsCurrentConditionsAndAlerts() {
        Favourite london = service.add("London", 51.5, -0.13);
        CurrentWeather current = current(25.8);
        forecastClient.returns(51.5, -0.13,
                forecastOf(current, hotDay("2026-07-25"), calmDay("2026-07-26"), calmDay("2026-07-27")));

        List<FavouriteWeather> dashboard = service.listWithWeather();

        assertThat(dashboard).singleElement().satisfies(enriched -> {
            assertThat(enriched.favourite()).isEqualTo(london);
            assertThat(enriched.status()).isEqualTo(FavouriteStatus.OK);
            assertThat(enriched.current()).isEqualTo(current);
            assertThat(enriched.alerts()).extracting(Alert::type).containsExactly(AlertType.HEAT);
        });
    }

    @Test
    void listWithWeatherDegradesToUnavailableOnUpstreamFailureButKeepsHealthyFavourites() {
        service.add("London", 51.5, -0.13);
        Favourite tokyo = service.add("Tokyo", 35.69, 139.69);
        forecastClient.returns(51.5, -0.13,
                forecastOf(current(25.8), calmDay("2026-07-25"), calmDay("2026-07-26"), calmDay("2026-07-27")));
        forecastClient.fails(35.69, 139.69, new UpstreamException("provider down"));

        List<FavouriteWeather> dashboard = service.listWithWeather();

        assertThat(dashboard).hasSize(2);
        assertThat(dashboard.get(0).status()).isEqualTo(FavouriteStatus.OK);
        assertThat(dashboard.get(1)).satisfies(unavailable -> {
            assertThat(unavailable.favourite()).isEqualTo(tokyo);
            assertThat(unavailable.status()).isEqualTo(FavouriteStatus.UNAVAILABLE);
            assertThat(unavailable.current()).isNull();
            assertThat(unavailable.alerts()).isEmpty();
        });
    }

    @Test
    void listWithWeatherDegradesToUnavailableOnUpstreamTimeout() {
        // The timeout subtype (mapped to 504 at the web layer) must degrade like any upstream fault,
        // not escape the fan-out and fail the whole dashboard.
        Favourite tokyo = service.add("Tokyo", 35.69, 139.69);
        forecastClient.fails(35.69, 139.69, new UpstreamTimeoutException("timed out", new RuntimeException()));

        List<FavouriteWeather> dashboard = service.listWithWeather();

        assertThat(dashboard).singleElement().satisfies(unavailable -> {
            assertThat(unavailable.favourite()).isEqualTo(tokyo);
            assertThat(unavailable.status()).isEqualTo(FavouriteStatus.UNAVAILABLE);
        });
    }

    @Test
    void listWithWeatherReturnsFavouritesInStoredOrder() {
        Favourite first = service.add("First", 1.0, 1.0);
        Favourite second = service.add("Second", 2.0, 2.0);
        Favourite third = service.add("Third", 3.0, 3.0);
        forecastClient.returns(1.0, 1.0, forecastOf(current(10.0), calmDay("2026-07-25")));
        forecastClient.returns(2.0, 2.0, forecastOf(current(20.0), calmDay("2026-07-25")));
        forecastClient.returns(3.0, 3.0, forecastOf(current(30.0), calmDay("2026-07-25")));

        List<FavouriteWeather> dashboard = service.listWithWeather();

        assertThat(dashboard).extracting(FavouriteWeather::favourite)
                .containsExactly(first, second, third);
    }

    // --- fixtures ---

    private static Forecast forecastOf(CurrentWeather current, DailyForecast... daily) {
        // Only current + daily matter to the dashboard; location/units/hourly are irrelevant here.
        return new Forecast(null, null, current, List.of(), List.of(daily));
    }

    private static CurrentWeather current(double temperature) {
        return new CurrentWeather(LocalDateTime.parse("2026-07-25T12:00"), temperature, temperature, 50, 0, 10.0, 0.0);
    }

    private static DailyForecast hotDay(String date) {
        return new DailyForecast(LocalDate.parse(date), 0, 36.0, 15.0, 0, 5.0);   // 36°C → HEAT WARNING
    }

    private static DailyForecast calmDay(String date) {
        return new DailyForecast(LocalDate.parse(date), 0, 20.0, 10.0, 0, 5.0);   // fires nothing
    }

    // --- fakes ---

    /** In-memory {@link FavouriteRepository}; enforces coordinate uniqueness like the real adapter. */
    private static final class InMemoryFavouriteRepository implements FavouriteRepository {

        private final Map<UUID, Favourite> store = new LinkedHashMap<>();

        @Override
        public Favourite save(Favourite favourite) {
            boolean duplicate = store.values().stream().anyMatch(existing ->
                    existing.latitude() == favourite.latitude()
                            && existing.longitude() == favourite.longitude());
            if (duplicate) {
                throw new FavouriteExistsException("A favourite already exists at those coordinates.");
            }
            store.put(favourite.id(), favourite);
            return favourite;
        }

        @Override
        public List<Favourite> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public Optional<Favourite> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public boolean deleteById(UUID id) {
            return store.remove(id) != null;
        }
    }

    /** Stub {@link ForecastClient}: each coordinate is scripted to return a forecast or throw. */
    private static final class StubForecastClient implements ForecastClient {

        private final Map<String, Supplier<Forecast>> scripted = new HashMap<>();

        void returns(double latitude, double longitude, Forecast forecast) {
            scripted.put(key(latitude, longitude), () -> forecast);
        }

        void fails(double latitude, double longitude, RuntimeException failure) {
            scripted.put(key(latitude, longitude), () -> {
                throw failure;
            });
        }

        @Override
        public Forecast fetch(double latitude, double longitude) {
            Supplier<Forecast> response = scripted.get(key(latitude, longitude));
            if (response == null) {
                throw new IllegalStateException("No forecast scripted for " + key(latitude, longitude));
            }
            return response.get();
        }

        private static String key(double latitude, double longitude) {
            return latitude + "," + longitude;
        }
    }
}
