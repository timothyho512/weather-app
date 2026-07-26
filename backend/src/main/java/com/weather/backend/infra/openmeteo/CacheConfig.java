package com.weather.backend.infra.openmeteo;

import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wiring for the caching decorators on the Open-Meteo seams: enables {@link OpenMeteoCacheProperties}
 * and provides the {@link Ticker} the caches expire against. Production uses the real system ticker;
 * tests inject a fake one so TTL expiry is exercised deterministically without sleeping.
 */
@Configuration
@EnableConfigurationProperties(OpenMeteoCacheProperties.class)
class CacheConfig {

    @Bean
    Ticker cacheTicker() {
        return Ticker.systemTicker();
    }
}
