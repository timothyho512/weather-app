package com.weather.backend.web.dto;

import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.domain.model.FavouriteStatus;
import com.weather.backend.domain.model.FavouriteWeather;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The enriched dashboard view flattens the nested {@link FavouriteWeather} (a {@link Favourite} plus
 * its status/current/alerts) into one flat object. This pins the flatten, and that an
 * {@code UNAVAILABLE} item carries {@code current: null} and an empty alert list.
 */
class FavouriteWeatherDtoTest {

    private static final UUID ID = UUID.fromString("8f3c1a2e-0000-0000-0000-000000000001");
    private static final Instant CREATED_AT = Instant.parse("2026-07-22T18:00:00Z");

    @Test
    void hoistsFavouriteFieldsAndKeepsStatusCurrentAndAlerts() {
        Favourite favourite = new Favourite(ID, "London", 51.5, -0.13, CREATED_AT);
        CurrentWeather current = new CurrentWeather(
                LocalDateTime.parse("2026-07-22T19:00"), 25.8, 24.1, 39, 3, 13.3, 0.0);
        Alert alert = new Alert(AlertType.HEAT, Severity.WARNING, LocalDate.parse("2026-07-24"), "hot");
        FavouriteWeather enriched = new FavouriteWeather(favourite, FavouriteStatus.OK, current, List.of(alert));

        FavouriteWeatherDto dto = FavouriteWeatherDto.from(enriched);

        assertThat(dto.id()).isEqualTo(ID);
        assertThat(dto.label()).isEqualTo("London");
        assertThat(dto.latitude()).isEqualTo(51.5);
        assertThat(dto.longitude()).isEqualTo(-0.13);
        assertThat(dto.createdAt()).isEqualTo(CREATED_AT);
        assertThat(dto.status()).isEqualTo(FavouriteStatus.OK);
        assertThat(dto.current()).isEqualTo(current);
        assertThat(dto.alerts()).containsExactly(alert);
    }

    @Test
    void unavailableItemHasNullCurrentAndEmptyAlerts() {
        Favourite favourite = new Favourite(ID, "Tokyo", 35.69, 139.69, CREATED_AT);
        FavouriteWeather unavailable =
                new FavouriteWeather(favourite, FavouriteStatus.UNAVAILABLE, null, List.of());

        FavouriteWeatherDto dto = FavouriteWeatherDto.from(unavailable);

        assertThat(dto.status()).isEqualTo(FavouriteStatus.UNAVAILABLE);
        assertThat(dto.current()).isNull();
        assertThat(dto.alerts()).isEmpty();
    }
}
