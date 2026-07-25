package com.weather.backend.service;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.model.FavouriteStatus;
import com.weather.backend.domain.model.FavouriteWeather;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.port.FavouriteRepository;
import com.weather.backend.domain.port.ForecastClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Favourites use-cases: CRUD over the {@link FavouriteRepository} and the dashboard fan-out that
 * enriches each favourite with its live weather and alerts. Timestamps come from an injected
 * {@link Clock} so a saved favourite's {@code createdAt} is deterministic in tests.
 *
 * <p>The dashboard fetches every favourite's forecast concurrently on the injected {@link Executor}
 * (NFR: a handful of favourites should render in ~seconds, not sequential round-trips). The fan-out
 * degrades per item: one location's upstream failure yields an {@code UNAVAILABLE} card, never a
 * failed dashboard.
 */
@Service
public class FavouriteService {

    private static final Logger log = LoggerFactory.getLogger(FavouriteService.class);

    private final FavouriteRepository repository;
    private final ForecastClient forecastClient;
    private final AlertService alertService;
    private final Clock clock;
    private final Executor fanOutExecutor;

    public FavouriteService(FavouriteRepository repository,
                            ForecastClient forecastClient,
                            AlertService alertService,
                            Clock clock,
                            Executor fanOutExecutor) {
        this.repository = repository;
        this.forecastClient = forecastClient;
        this.alertService = alertService;
        this.clock = clock;
        this.fanOutExecutor = fanOutExecutor;
    }

    /**
     * Persists a new favourite, stamped with a fresh id and the current instant.
     *
     * @throws com.weather.backend.domain.exception.FavouriteExistsException
     *         if a favourite already exists at these coordinates
     */
    public Favourite add(String label, double latitude, double longitude) {
        Favourite favourite = new Favourite(UUID.randomUUID(), label, latitude, longitude, clock.instant());
        return repository.save(favourite);
    }

    public List<Favourite> list() {
        return repository.findAll();
    }

    /** @return {@code true} if a favourite was removed, {@code false} if none existed (→ 404). */
    public boolean delete(UUID id) {
        return repository.deleteById(id);
    }

    /**
     * The favourites dashboard: every favourite enriched with its current conditions and alerts.
     * Forecasts are fetched concurrently; each favourite's result is independent, so one failing
     * upstream call degrades only that item. Results stay in stored order regardless of which
     * fetch finishes first.
     */
    public List<FavouriteWeather> listWithWeather() {
        List<CompletableFuture<FavouriteWeather>> pending = repository.findAll().stream()
                .map(favourite -> CompletableFuture.supplyAsync(() -> enrich(favourite), fanOutExecutor))
                .toList();
        return pending.stream()
                .map(CompletableFuture::join)
                .toList();
    }

    /**
     * Fetches one favourite's forecast and derives its alerts. An upstream failure is an expected
     * outcome here — logged and turned into an {@code UNAVAILABLE} card — so the dashboard survives
     * a dead location. Anything else propagates: a genuine bug must not masquerade as unavailable.
     */
    private FavouriteWeather enrich(Favourite favourite) {
        try {
            Forecast forecast = forecastClient.fetch(favourite.latitude(), favourite.longitude());
            List<Alert> alerts = alertService.evaluate(forecast);
            return new FavouriteWeather(favourite, FavouriteStatus.OK, forecast.current(), alerts);
        } catch (UpstreamException e) {
            log.warn("Weather unavailable for favourite {} ({}, {}): {}",
                    favourite.id(), favourite.latitude(), favourite.longitude(), e.getMessage());
            return new FavouriteWeather(favourite, FavouriteStatus.UNAVAILABLE, null, List.of());
        }
    }
}
