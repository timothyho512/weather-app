package com.weather.backend.infra.openmeteo;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.HourlyForecast;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenMeteoForecastClientTest {

    private static final String BASE_URL = "https://api.open-meteo.com/v1";
    private static final int FORECAST_DAYS = 7;

    private MockRestServiceServer server;
    private OpenMeteoForecastClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenMeteoProperties properties = new OpenMeteoProperties(
                null, BASE_URL, Duration.ofSeconds(3), Duration.ofSeconds(5), FORECAST_DAYS);
        client = new OpenMeteoForecastClient(builder.build(), properties);
    }

    private void respondWith(String json) {
        server.expect(method(HttpMethod.GET)).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void mapsTheCurrentConditions() {
        respondWith(FORECAST_JSON);

        var current = client.fetch(51.5085, -0.1257).current();

        assertThat(current.time()).isEqualTo(LocalDateTime.parse("2026-07-23T17:45"));
        assertThat(current.temperature()).isEqualTo(25.7);
        assertThat(current.apparentTemperature()).isEqualTo(25.4);
        assertThat(current.humidity()).isEqualTo(36);
        assertThat(current.weatherCode()).isEqualTo(3);
        assertThat(current.windSpeed()).isEqualTo(1.4);
        assertThat(current.precipitation()).isEqualTo(0.0);
    }

    @Test
    void mapsTheLocationBlock() {
        respondWith(FORECAST_JSON);

        var location = client.fetch(51.5085, -0.1257).location();

        assertThat(location.latitude()).isEqualTo(51.5);
        assertThat(location.longitude()).isEqualTo(-0.25);
        assertThat(location.timezone()).isEqualTo("Europe/London");
        assertThat(location.timezoneAbbreviation()).isEqualTo("GMT+1");
        assertThat(location.elevation()).isEqualTo(23.0);
    }

    @Test
    void mapsUnitsFromTheCurrentUnitsBlock() {
        respondWith(FORECAST_JSON);

        var units = client.fetch(51.5085, -0.1257).units();

        assertThat(units.temperature()).isEqualTo("°C");
        assertThat(units.windSpeed()).isEqualTo("km/h");
        assertThat(units.precipitation()).isEqualTo("mm");
        assertThat(units.humidity()).isEqualTo("%");
    }

    @Test
    void zipsColumnarHourlyArraysIntoAlignedRowObjects() {
        respondWith(FORECAST_JSON);

        var hourly = client.fetch(51.5085, -0.1257).hourly();

        assertThat(hourly).hasSize(2);
        HourlyForecast first = hourly.getFirst();
        assertThat(first.time()).isEqualTo(LocalDateTime.parse("2026-07-23T00:00"));
        assertThat(first.temperature()).isEqualTo(19.9);
        assertThat(first.weatherCode()).isEqualTo(2);
        assertThat(first.precipitationProbability()).isEqualTo(1);

        HourlyForecast second = hourly.get(1);
        assertThat(second.time()).isEqualTo(LocalDateTime.parse("2026-07-23T01:00"));
        assertThat(second.temperature()).isEqualTo(19.2);
        assertThat(second.weatherCode()).isEqualTo(1);
    }

    @Test
    void zipsColumnarDailyArraysIntoAlignedRowObjects() {
        respondWith(FORECAST_JSON);

        var daily = client.fetch(51.5085, -0.1257).daily();

        assertThat(daily).hasSize(2);
        DailyForecast second = daily.get(1);
        assertThat(second.date()).isEqualTo(LocalDate.parse("2026-07-24"));
        assertThat(second.weatherCode()).isEqualTo(80);
        assertThat(second.temperatureMax()).isEqualTo(24.5);
        assertThat(second.temperatureMin()).isEqualTo(16.1);
        assertThat(second.precipitationProbabilityMax()).isEqualTo(60);
        assertThat(second.windSpeedMax()).isEqualTo(20.2);
    }

    @Test
    void preservesNullPrecipitationProbabilityAsUnknown() {
        respondWith(FORECAST_JSON);

        var hourly = client.fetch(51.5085, -0.1257).hourly();

        assertThat(hourly.get(1).precipitationProbability()).isNull();
    }

    @Test
    void sendsCoordinatesTimezoneAndConfiguredFields() {
        server.expect(requestTo(containsString("latitude=51.5085")))
                .andExpect(requestTo(containsString("longitude=-0.1257")))
                .andExpect(requestTo(containsString("timezone=auto")))
                .andExpect(requestTo(containsString("forecast_days=7")))
                .andExpect(requestTo(containsString("apparent_temperature")))
                .andExpect(requestTo(containsString("precipitation_probability")))
                .andExpect(requestTo(containsString("wind_speed_10m_max")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(FORECAST_JSON, MediaType.APPLICATION_JSON));

        client.fetch(51.5085, -0.1257);

        server.verify();
    }

    @Test
    void throwsUpstreamExceptionWhenOpenMeteoReturnsAServerError() {
        server.expect(method(HttpMethod.GET)).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetch(51.5085, -0.1257))
                .isInstanceOf(UpstreamException.class);
    }

    @Test
    void throwsUpstreamTimeoutExceptionWhenTheRequestTimesOut() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> client.fetch(51.5085, -0.1257))
                .isInstanceOf(UpstreamTimeoutException.class);
    }

    private static final String FORECAST_JSON = """
            {
              "latitude": 51.5, "longitude": -0.25,
              "generationtime_ms": 0.2, "utc_offset_seconds": 3600,
              "timezone": "Europe/London", "timezone_abbreviation": "GMT+1", "elevation": 23.0,
              "current_units": {
                "time": "iso8601", "interval": "seconds", "temperature_2m": "°C",
                "apparent_temperature": "°C", "relative_humidity_2m": "%",
                "weather_code": "wmo code", "wind_speed_10m": "km/h", "precipitation": "mm"
              },
              "current": {
                "time": "2026-07-23T17:45", "interval": 900, "temperature_2m": 25.7,
                "apparent_temperature": 25.4, "relative_humidity_2m": 36,
                "weather_code": 3, "wind_speed_10m": 1.4, "precipitation": 0.0
              },
              "hourly_units": {
                "time": "iso8601", "temperature_2m": "°C",
                "weather_code": "wmo code", "precipitation_probability": "%"
              },
              "hourly": {
                "time": ["2026-07-23T00:00", "2026-07-23T01:00"],
                "temperature_2m": [19.9, 19.2],
                "weather_code": [2, 1],
                "precipitation_probability": [1, null]
              },
              "daily_units": {
                "time": "iso8601", "weather_code": "wmo code", "temperature_2m_max": "°C",
                "temperature_2m_min": "°C", "precipitation_probability_max": "%",
                "wind_speed_10m_max": "km/h"
              },
              "daily": {
                "time": ["2026-07-23", "2026-07-24"],
                "weather_code": [3, 80],
                "temperature_2m_max": [26.0, 24.5],
                "temperature_2m_min": [17.5, 16.1],
                "precipitation_probability_max": [1, 60],
                "wind_speed_10m_max": [14.8, 20.2]
              }
            }
            """;
}
