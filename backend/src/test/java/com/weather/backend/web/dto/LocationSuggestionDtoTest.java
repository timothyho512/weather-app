package com.weather.backend.web.dto;

import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.model.LocationSuggestion;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The autocomplete response flattens the nested {@link LocationSuggestion} (a {@link GeoLocation}
 * plus a derived label) into one flat object. This pins that mapping — including that nullable
 * provider fields pass through as {@code null} rather than being dropped or defaulted.
 */
class LocationSuggestionDtoTest {

    @Test
    void flattensLocationAndLabelIntoOneObject() {
        GeoLocation london = new GeoLocation(2643743L, "London", "England", "United Kingdom", "GB",
                51.50853, -0.12574, "Europe/London", 8961989L);
        LocationSuggestion suggestion = new LocationSuggestion(london, "London, England, United Kingdom");

        LocationSuggestionDto dto = LocationSuggestionDto.from(suggestion);

        assertThat(dto.id()).isEqualTo(2643743L);
        assertThat(dto.name()).isEqualTo("London");
        assertThat(dto.admin1()).isEqualTo("England");
        assertThat(dto.country()).isEqualTo("United Kingdom");
        assertThat(dto.countryCode()).isEqualTo("GB");
        assertThat(dto.label()).isEqualTo("London, England, United Kingdom");
        assertThat(dto.latitude()).isEqualTo(51.50853);
        assertThat(dto.longitude()).isEqualTo(-0.12574);
        assertThat(dto.timezone()).isEqualTo("Europe/London");
        assertThat(dto.population()).isEqualTo(8961989L);
    }

    @Test
    void passesNullableProviderFieldsThroughAsNull() {
        GeoLocation sparse = new GeoLocation(99L, "Lo", null, null, null, 50.99, 2.75, "Europe/Brussels", null);
        LocationSuggestion suggestion = new LocationSuggestion(sparse, "Lo");

        LocationSuggestionDto dto = LocationSuggestionDto.from(suggestion);

        assertThat(dto.admin1()).isNull();
        assertThat(dto.country()).isNull();
        assertThat(dto.countryCode()).isNull();
        assertThat(dto.population()).isNull();
        assertThat(dto.label()).isEqualTo("Lo");
    }
}
