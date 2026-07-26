package com.weather.backend.infra.openmeteo;

import com.github.benmanes.caffeine.cache.Ticker;
import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.ForecastLocation;
import com.weather.backend.domain.model.Units;
import com.weather.backend.domain.port.ForecastClient;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test for the forecast caching decorator: identical coordinates are served from the cache
 * (one upstream call), distinct coordinates miss, entries expire after the TTL, and upstream
 * failures are never cached. A hand-rolled counting {@link ForecastClient} stands in for the real
 * adapter and a fake {@link Ticker} drives TTL expiry — deterministic, no Spring, no sleeping.
 */
class CachingForecastClientTest {

    private static final Duration TTL = Duration.ofMinutes(15);
    private static final Forecast FORECAST = forecastAt(51.5, -0.13);

    @Test
    void servesTheSecondIdenticalRequestFromCacheWithoutCallingUpstream() {
        CountingForecastClient upstream = new CountingForecastClient(FORECAST);
        CachingForecastClient cache = new CachingForecastClient(upstream, propsWithTtl(TTL), new FakeTicker());

        Forecast first = cache.fetch(51.5, -0.13);
        Forecast second = cache.fetch(51.5, -0.13);

        assertThat(first).isSameAs(second);
        assertThat(upstream.calls()).isEqualTo(1);
    }

    @Test
    void fetchesUpstreamOncePerDistinctCoordinate() {
        CountingForecastClient upstream = new CountingForecastClient(FORECAST);
        CachingForecastClient cache = new CachingForecastClient(upstream, propsWithTtl(TTL), new FakeTicker());

        cache.fetch(51.5, -0.13);
        cache.fetch(48.85, 2.35);

        assertThat(upstream.calls()).isEqualTo(2);
    }

    @Test
    void refetchesUpstreamAfterTheTtlHasElapsed() {
        CountingForecastClient upstream = new CountingForecastClient(FORECAST);
        FakeTicker ticker = new FakeTicker();
        CachingForecastClient cache = new CachingForecastClient(upstream, propsWithTtl(TTL), ticker);

        cache.fetch(51.5, -0.13);
        ticker.advance(TTL.plusSeconds(1));
        cache.fetch(51.5, -0.13);

        assertThat(upstream.calls()).isEqualTo(2);
    }

    @Test
    void doesNotCacheAnUpstreamFailure() {
        // First call fails; a retry must reach upstream again rather than replay a cached error.
        CountingForecastClient upstream =
                new CountingForecastClient(FORECAST).failingOnCall(1, new UpstreamException("down"));
        CachingForecastClient cache = new CachingForecastClient(upstream, propsWithTtl(TTL), new FakeTicker());

        assertThatThrownBy(() -> cache.fetch(51.5, -0.13)).isInstanceOf(UpstreamException.class);
        Forecast recovered = cache.fetch(51.5, -0.13);

        assertThat(recovered).isSameAs(FORECAST);
        assertThat(upstream.calls()).isEqualTo(2);
    }

    // --- fixtures ---

    private static OpenMeteoCacheProperties propsWithTtl(Duration forecastTtl) {
        return new OpenMeteoCacheProperties(forecastTtl, 100, Duration.ofHours(6), 100);
    }

    private static Forecast forecastAt(double latitude, double longitude) {
        return new Forecast(
                new ForecastLocation(latitude, longitude, "Europe/London", "GMT+1", 23.0),
                new Units("°C", "km/h", "mm", "%"),
                new CurrentWeather(LocalDateTime.parse("2026-07-22T10:00"), 25.8, 24.1, 39, 3, 13.3, 0.0),
                List.of(),
                List.of());
    }

    /** Counts calls and can be told to fail on a specific (1-based) call, to prove failures aren't cached. */
    private static final class CountingForecastClient implements ForecastClient {
        private final Forecast result;
        private final AtomicInteger calls = new AtomicInteger();
        private int failOnCall = -1;
        private RuntimeException failure;

        CountingForecastClient(Forecast result) {
            this.result = result;
        }

        CountingForecastClient failingOnCall(int call, RuntimeException failure) {
            this.failOnCall = call;
            this.failure = failure;
            return this;
        }

        @Override
        public Forecast fetch(double latitude, double longitude) {
            if (calls.incrementAndGet() == failOnCall) {
                throw failure;
            }
            return result;
        }

        int calls() {
            return calls.get();
        }
    }

    /** A ticker whose time only moves when the test advances it — the deterministic clock for TTLs. */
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
