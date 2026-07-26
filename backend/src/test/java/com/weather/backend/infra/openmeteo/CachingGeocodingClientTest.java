package com.weather.backend.infra.openmeteo;

import com.github.benmanes.caffeine.cache.Ticker;
import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.port.GeocodingClient;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test for the geocoding caching decorator: an identical {@code (query, limit)} is served from
 * the cache (one upstream call), a different query or limit misses, entries expire after the TTL,
 * and upstream failures are never cached. Hand-rolled counting client + fake {@link Ticker}, so it
 * is deterministic without Spring or sleeping.
 */
class CachingGeocodingClientTest {

    private static final Duration TTL = Duration.ofHours(6);
    private static final List<GeoLocation> RESULTS = List.of(london());

    @Test
    void servesTheSameQueryAndLimitFromCacheWithoutCallingUpstream() {
        CountingGeocodingClient upstream = new CountingGeocodingClient(RESULTS);
        CachingGeocodingClient cache = new CachingGeocodingClient(upstream, propsWithTtl(TTL), new FakeTicker());

        List<GeoLocation> first = cache.search("london", 10);
        List<GeoLocation> second = cache.search("london", 10);

        assertThat(first).isSameAs(second);
        assertThat(upstream.calls()).isEqualTo(1);
    }

    @Test
    void treatsADifferentQueryOrLimitAsASeparateEntry() {
        CountingGeocodingClient upstream = new CountingGeocodingClient(RESULTS);
        CachingGeocodingClient cache = new CachingGeocodingClient(upstream, propsWithTtl(TTL), new FakeTicker());

        cache.search("london", 10);
        cache.search("paris", 10);   // different query
        cache.search("london", 100); // same query, different limit

        assertThat(upstream.calls()).isEqualTo(3);
    }

    @Test
    void refetchesUpstreamAfterTheTtlHasElapsed() {
        CountingGeocodingClient upstream = new CountingGeocodingClient(RESULTS);
        FakeTicker ticker = new FakeTicker();
        CachingGeocodingClient cache = new CachingGeocodingClient(upstream, propsWithTtl(TTL), ticker);

        cache.search("london", 10);
        ticker.advance(TTL.plusSeconds(1));
        cache.search("london", 10);

        assertThat(upstream.calls()).isEqualTo(2);
    }

    @Test
    void doesNotCacheAnUpstreamFailure() {
        CountingGeocodingClient upstream =
                new CountingGeocodingClient(RESULTS).failingOnCall(1, new UpstreamException("down"));
        CachingGeocodingClient cache = new CachingGeocodingClient(upstream, propsWithTtl(TTL), new FakeTicker());

        assertThatThrownBy(() -> cache.search("london", 10)).isInstanceOf(UpstreamException.class);
        List<GeoLocation> recovered = cache.search("london", 10);

        assertThat(recovered).isSameAs(RESULTS);
        assertThat(upstream.calls()).isEqualTo(2);
    }

    // --- fixtures ---

    private static OpenMeteoCacheProperties propsWithTtl(Duration geocodingTtl) {
        return new OpenMeteoCacheProperties(Duration.ofMinutes(15), 100, geocodingTtl, 100);
    }

    private static GeoLocation london() {
        return new GeoLocation(2643743L, "London", "England", "United Kingdom", "GB",
                51.5, -0.13, "Europe/London", 8_900_000L);
    }

    private static final class CountingGeocodingClient implements GeocodingClient {
        private final List<GeoLocation> results;
        private final AtomicInteger calls = new AtomicInteger();
        private int failOnCall = -1;
        private RuntimeException failure;

        CountingGeocodingClient(List<GeoLocation> results) {
            this.results = results;
        }

        CountingGeocodingClient failingOnCall(int call, RuntimeException failure) {
            this.failOnCall = call;
            this.failure = failure;
            return this;
        }

        @Override
        public List<GeoLocation> search(String query, int limit) {
            if (calls.incrementAndGet() == failOnCall) {
                throw failure;
            }
            return results;
        }

        int calls() {
            return calls.get();
        }
    }

    private static final class FakeTicker implements Ticker {
        private final AtomicLong nanos = new AtomicLong();

        void advance(Duration duration) {
            nanos.addAndGet(duration.toNanos());
        }

        @Override
        public long read() {
            return nanos.get();
        }
    }
}
