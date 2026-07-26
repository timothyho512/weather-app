package com.weather.backend.infra.openmeteo;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.port.GeocodingClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Caching decorator over the real geocoding adapter: place names and populations barely change, so a
 * repeated {@code (query, limit)} is served from the cache for {@code geocodingTtl} rather than hitting
 * Open-Meteo again (autocomplete replays the same prefixes constantly). The key is the exact query and
 * limit — case variants are separate entries, which is acceptable since the frontend trims and dedups.
 * Only successful searches are cached; a thrown failure stores nothing and is retried on the next call.
 * {@code @Primary} so services get this in place of the raw adapter, injected by bean name to avoid
 * self-injection.
 */
@Component
@Primary
class CachingGeocodingClient implements GeocodingClient {

    private final GeocodingClient delegate;
    private final Cache<Key, List<GeoLocation>> cache;

    CachingGeocodingClient(
            @Qualifier("openMeteoGeocodingClient") GeocodingClient delegate,
            OpenMeteoCacheProperties properties,
            Ticker ticker) {
        this.delegate = delegate;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(properties.geocodingTtl())
                .maximumSize(properties.geocodingMaxEntries())
                .ticker(ticker)
                .build();
    }

    @Override
    public List<GeoLocation> search(String query, int limit) {
        return cache.get(new Key(query, limit), key -> delegate.search(key.query(), key.limit()));
    }

    /** Cache key: a suggestion set is identified by the exact query and requested limit. */
    private record Key(String query, int limit) {
    }
}
