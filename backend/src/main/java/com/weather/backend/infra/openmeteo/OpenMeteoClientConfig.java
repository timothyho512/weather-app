package com.weather.backend.infra.openmeteo;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Builds a {@link RestClient} per Open-Meteo endpoint, each with its own base URL and the
 * configured connect/read timeouts so a slow upstream fails fast instead of hanging a request.
 * Beans are named by endpoint so adapters inject the right one by parameter name.
 */
@Configuration
@EnableConfigurationProperties(OpenMeteoProperties.class)
class OpenMeteoClientConfig {

    @Bean
    RestClient geocodingRestClient(OpenMeteoProperties properties) {
        return build(properties.geocodingUrl(), properties);
    }

    @Bean
    RestClient forecastRestClient(OpenMeteoProperties properties) {
        return build(properties.forecastUrl(), properties);
    }

    private static RestClient build(String baseUrl, OpenMeteoProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
}
