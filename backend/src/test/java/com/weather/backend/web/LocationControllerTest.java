package com.weather.backend.web;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.model.LocationSuggestion;
import com.weather.backend.service.LocationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice for {@code GET /api/v1/locations}: validates the query params, delegates to
 * {@link LocationService}, and serialises the flattened suggestions under a {@code results} envelope.
 */
@WebMvcTest(LocationController.class)
class LocationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LocationService locationService;

    @Test
    void returnsFlattenedSuggestionsUnderResultsEnvelope() throws Exception {
        GeoLocation london = new GeoLocation(2643743L, "London", "England", "United Kingdom", "GB",
                51.50853, -0.12574, "Europe/London", 8961989L);
        given(locationService.suggest(anyString(), anyInt()))
                .willReturn(List.of(new LocationSuggestion(london, "London, England, United Kingdom")));

        mockMvc.perform(get("/api/v1/locations").param("query", "lon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].name").value("London"))
                .andExpect(jsonPath("$.results[0].label").value("London, England, United Kingdom"))
                .andExpect(jsonPath("$.results[0].latitude").value(51.50853));
    }

    @Test
    void defaultsLimitToTenWhenAbsent() throws Exception {
        given(locationService.suggest(anyString(), anyInt())).willReturn(List.of());

        mockMvc.perform(get("/api/v1/locations").param("query", "lon"))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(locationService).suggest(eq("lon"), eq(10));
    }

    @Test
    void returnsEmptyResultsAsOkNotError() throws Exception {
        given(locationService.suggest(anyString(), anyInt())).willReturn(List.of());

        mockMvc.perform(get("/api/v1/locations").param("query", "zzzz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(0));
    }

    @Test
    void rejectsBlankQueryAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/locations").param("query", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsMissingQueryAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/locations"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void acceptsLimitUpToOneHundred() throws Exception {
        given(locationService.suggest(anyString(), anyInt())).willReturn(List.of());

        mockMvc.perform(get("/api/v1/locations").param("query", "lon").param("limit", "100"))
                .andExpect(status().isOk());

        org.mockito.Mockito.verify(locationService).suggest(eq("lon"), eq(100));
    }

    @Test
    void rejectsLimitAboveOneHundredAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/locations").param("query", "lon").param("limit", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsLimitBelowOneAsValidationError() throws Exception {
        mockMvc.perform(get("/api/v1/locations").param("query", "lon").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void mapsUpstreamFailureToBadGateway() throws Exception {
        given(locationService.suggest(anyString(), anyInt()))
                .willThrow(new UpstreamException("geocoding down"));

        mockMvc.perform(get("/api/v1/locations").param("query", "lon"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("UPSTREAM_ERROR"));
    }
}
