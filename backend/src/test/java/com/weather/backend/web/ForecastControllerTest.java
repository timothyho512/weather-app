package com.weather.backend.web;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.ForecastLocation;
import com.weather.backend.domain.model.HourlyForecast;
import com.weather.backend.domain.model.Units;
import com.weather.backend.service.ForecastService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice for {@code GET /api/v1/forecast}: the controller parses/validates coordinates, calls the
 * one service method, and serialises the domain {@link Forecast} straight through. The service is
 * mocked — this proves the HTTP contract (status, body shape, error mapping), not the slice logic.
 */
@WebMvcTest(ForecastController.class)
class ForecastControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ForecastService forecastService;

    @Test
    void returnsForecastForValidCoordinates() throws Exception {
        given(forecastService.getForecast(anyDouble(), anyDouble())).willReturn(sampleForecast());

        mockMvc.perform(get("/api/v1/forecast").param("latitude", "51.5").param("longitude", "-0.13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location.timezone").value("Europe/London"))
                .andExpect(jsonPath("$.units.temperature").value("°C"))
                .andExpect(jsonPath("$.current.temperature").value(25.8))
                .andExpect(jsonPath("$.hourly.length()").value(24))
                .andExpect(jsonPath("$.daily.length()").value(7));
    }

    @Test
    void rejectsLatitudeOutOfRangeAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/forecast").param("latitude", "200").param("longitude", "-0.13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsMissingLongitudeAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/forecast").param("latitude", "51.5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void mapsUpstreamFailureToBadGateway() throws Exception {
        given(forecastService.getForecast(anyDouble(), anyDouble()))
                .willThrow(new UpstreamException("provider down"));

        mockMvc.perform(get("/api/v1/forecast").param("latitude", "51.5").param("longitude", "-0.13"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("UPSTREAM_ERROR"));
    }

    @Test
    void mapsUpstreamTimeoutToGatewayTimeout() throws Exception {
        given(forecastService.getForecast(anyDouble(), anyDouble()))
                .willThrow(new UpstreamTimeoutException("provider slow", new RuntimeException()));

        mockMvc.perform(get("/api/v1/forecast").param("latitude", "51.5").param("longitude", "-0.13"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.code").value("UPSTREAM_TIMEOUT"));
    }

    // --- fixtures ---

    private static Forecast sampleForecast() {
        LocalDateTime start = LocalDateTime.parse("2026-07-22T19:00");
        ForecastLocation location = new ForecastLocation(51.5, -0.13, "Europe/London", "GMT+1", 23.0);
        Units units = new Units("°C", "km/h", "mm", "%");
        CurrentWeather current = new CurrentWeather(start, 25.8, 24.1, 39, 3, 13.3, 0.0);
        List<HourlyForecast> hourly = IntStream.range(0, 24)
                .mapToObj(i -> new HourlyForecast(start.plusHours(i), 20.0, 3, 5))
                .toList();
        List<DailyForecast> daily = IntStream.range(0, 7)
                .mapToObj(i -> new DailyForecast(LocalDate.parse("2026-07-22").plusDays(i), 3, 26.0, 17.0, 10, 20.0))
                .toList();
        return new Forecast(location, units, current, hourly, daily);
    }
}
