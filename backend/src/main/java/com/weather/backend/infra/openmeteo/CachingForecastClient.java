package com.weather.backend.infra.openmeteo;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.port.ForecastClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Caching decorator over the real forecast adapter: spares the backend→Open-Meteo round-trip when
 * the same point is requested again within the TTL (the favourites board re-requests every saved
 * place on each load). A cache miss delegates upstream; the result is stored for {@code forecastTtl}.
 * Only successful fetches are cached — if the loader throws, Caffeine stores nothing, so a transient
 * upstream failure is retried rather than replayed. {@code @Primary} so services get this in place of
 * the raw adapter, which is injected by bean name to avoid self-injection.
 */
@Component
@Primary
class CachingForecastClient implements ForecastClient {

    private final ForecastClient delegate;
    private final Cache<Key, Forecast> cache;

    CachingForecastClient(
            @Qualifier("openMeteoForecastClient") ForecastClient delegate,
            OpenMeteoCacheProperties properties,
            Ticker ticker) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(properties.forecastTtl())
                .maximumSize(properties.forecastMaxEntries())
                .ticker(ticker)
                .build();
    }

    @Override
    public Forecast fetch(double latitude, double longitude) {
        return cache.get(new Key(latitude, longitude), key -> delegate.fetch(key.latitude(), key.longitude()));
    }

    /** Cache key: a forecast is identified by its exact coordinates. */
    private record Key(double latitude, double longitude) {
    }
}
