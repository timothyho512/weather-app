package com.weather.backend.web;

import com.weather.backend.domain.exception.FavouriteExistsException;
import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.model.FavouriteStatus;
import com.weather.backend.domain.model.FavouriteWeather;
import com.weather.backend.domain.model.Severity;
import com.weather.backend.service.FavouriteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice for {@code /api/v1/favourites}: the plain list, the {@code expand=weather} dashboard
 * (including a degraded item), create (201 + Location), delete (204/404), and the validation/conflict
 * error mappings. {@link FavouriteService} is mocked — the fan-out logic is proven in its own test.
 */
@WebMvcTest(FavouriteController.class)
class FavouriteControllerTest {

    private static final UUID ID = UUID.fromString("8f3c1a2e-0000-0000-0000-000000000001");
    private static final Instant CREATED_AT = Instant.parse("2026-07-22T18:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FavouriteService favouriteService;

    @Test
    void listsFavouritesUnderFavouritesEnvelope() throws Exception {
        given(favouriteService.list())
                .willReturn(List.of(new Favourite(ID, "London", 51.5, -0.13, CREATED_AT)));

        mockMvc.perform(get("/api/v1/favourites"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favourites.length()").value(1))
                .andExpect(jsonPath("$.favourites[0].id").value(ID.toString()))
                .andExpect(jsonPath("$.favourites[0].label").value("London"))
                .andExpect(jsonPath("$.favourites[0].createdAt").value("2026-07-22T18:00:00Z"));
    }

    @Test
    void expandWeatherReturnsEnrichedItemsIncludingADegradedOne() throws Exception {
        Favourite london = new Favourite(ID, "London", 51.5, -0.13, CREATED_AT);
        CurrentWeather current = new CurrentWeather(
                LocalDateTime.parse("2026-07-22T19:00"), 25.8, 24.1, 39, 3, 13.3, 0.0);
        Alert alert = new Alert(AlertType.HEAT, Severity.WARNING, LocalDate.parse("2026-07-24"), "hot");
        Favourite tokyo = new Favourite(
                UUID.fromString("b7d90000-0000-0000-0000-000000000002"), "Tokyo", 35.69, 139.69, CREATED_AT);
        given(favouriteService.listWithWeather()).willReturn(List.of(
                new FavouriteWeather(london, FavouriteStatus.OK, current, List.of(alert)),
                new FavouriteWeather(tokyo, FavouriteStatus.UNAVAILABLE, null, List.of())));

        mockMvc.perform(get("/api/v1/favourites").param("expand", "weather"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.favourites[0].status").value("OK"))
                .andExpect(jsonPath("$.favourites[0].current.temperature").value(25.8))
                .andExpect(jsonPath("$.favourites[0].alerts[0].type").value("HEAT"))
                .andExpect(jsonPath("$.favourites[1].status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.favourites[1].current").doesNotExist())
                .andExpect(jsonPath("$.favourites[1].alerts.length()").value(0));
    }

    @Test
    void createReturns201WithLocationHeaderAndCreatedBody() throws Exception {
        given(favouriteService.add(eq("London"), anyDouble(), anyDouble()))
                .willReturn(new Favourite(ID, "London", 51.50853, -0.12574, CREATED_AT));

        mockMvc.perform(post("/api/v1/favourites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"London","latitude":51.50853,"longitude":-0.12574}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/favourites/" + ID))
                .andExpect(jsonPath("$.id").value(ID.toString()))
                .andExpect(jsonPath("$.label").value("London"));

        verify(favouriteService).add("London", 51.50853, -0.12574);
    }

    @Test
    void rejectsBlankLabelAsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/favourites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"  ","latitude":51.5,"longitude":-0.13}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsOutOfRangeLatitudeAsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/favourites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Nowhere","latitude":200,"longitude":-0.13}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsEmptyBodyAsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/favourites").contentType(MediaType.APPLICATION_JSON).content(""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsWrongTypedFieldAsValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/favourites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"London","latitude":"north","longitude":-0.13}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rejectsUnsupportedContentTypeAsUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/v1/favourites").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void rejectsUnsupportedMethodAsMethodNotAllowed() throws Exception {
        mockMvc.perform(put("/api/v1/favourites"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void mapsDuplicateCoordinatesToConflict() throws Exception {
        given(favouriteService.add(anyString(), anyDouble(), anyDouble()))
                .willThrow(new FavouriteExistsException("already exists"));

        mockMvc.perform(post("/api/v1/favourites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"London","latitude":51.5,"longitude":-0.13}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FAVOURITE_EXISTS"));
    }

    @Test
    void deleteReturns204WhenRemoved() throws Exception {
        given(favouriteService.delete(ID)).willReturn(true);

        mockMvc.perform(delete("/api/v1/favourites/" + ID))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404WhenUnknown() throws Exception {
        given(favouriteService.delete(ID)).willReturn(false);

        mockMvc.perform(delete("/api/v1/favourites/" + ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FAVOURITE_NOT_FOUND"));
    }

    @Test
    void rejectsMalformedIdAsValidationError() throws Exception {
        mockMvc.perform(delete("/api/v1/favourites/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void mapsUnexpectedFaultInDashboardToInternalError() throws Exception {
        given(favouriteService.listWithWeather()).willThrow(new RuntimeException("boom"));

        mockMvc.perform(get("/api/v1/favourites").param("expand", "weather"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."));
    }
}
