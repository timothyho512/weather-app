package com.weather.backend.service;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.port.GeocodingClient;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test for the three service behaviours over the geocoding seam: re-rank by population,
 * compose a null-tolerant label, and clamp to the limit. A hand-rolled fake {@link GeocodingClient}
 * (a lambda — it is a single-method interface) stands in for the network.
 */
class LocationServiceTest {

    @Test
    void ranksSuggestionsByPopulationDescending() {
        // Provider order is smallest first; the service must float the larger city to the top.
        LocationService service = new LocationService(stubReturning(List.of(
                geo("SmallTown", "Region", "Country", 1_000L),
                geo("BigCity", "Region", "Country", 9_000_000L))));

        List<String> names = names(service.suggest("q", 5));

        assertThat(names).containsExactly("BigCity", "SmallTown");
    }

    @Test
    void putsExactNameMatchesFirstThenRanksEachGroupByPopulation() {
        // A search for "london" wants the places actually named London first (biggest first), then
        // the longer "London…" names — so even a large "Londonderry" ranks below the small Londons.
        LocationService service = new LocationService(stubReturning(List.of(
                geo("Londonderry", "Northern Ireland", "United Kingdom", 90_000L),
                geo("London", "Ohio", "United States", 10_000L),
                geo("London", "England", "United Kingdom", 8_000_000L))));

        List<String> regions = service.suggest("london", 5).stream()
                .map(suggestion -> suggestion.location().admin1())
                .toList();

        assertThat(regions).containsExactly("England", "Ohio", "Northern Ireland");
    }

    @Test
    void ranksPartialQueryMatchesByPopulationNotAlphabetically() {
        // "man" matches several differently-named cities; only *exact* matches jump the queue, so the
        // biggest (Manila) must still lead — not the alphabetically-first (Managua). Guards against a
        // name-first sort re-burying big cities (the "manc buried Manchester" regression).
        LocationService service = new LocationService(stubReturning(List.of(
                geo("Managua", "Managua", "Nicaragua", 1_000_000L),
                geo("Manila", "Metro Manila", "Philippines", 14_000_000L),
                geo("Manchester", "England", "United Kingdom", 550_000L))));

        assertThat(names(service.suggest("man", 5)))
                .containsExactly("Manila", "Managua", "Manchester");
    }

    @Test
    void putsUnknownPopulationLast() {
        LocationService service = new LocationService(stubReturning(List.of(
                geo("Unknown", "Region", "Country", null),
                geo("Known", "Region", "Country", 500L))));

        assertThat(names(service.suggest("q", 5))).containsExactly("Known", "Unknown");
    }

    @Test
    void preservesProviderOrderWhenPopulationTies() {
        // Both unknown-population: the stable sort must keep the provider's relevance order.
        LocationService service = new LocationService(stubReturning(List.of(
                geo("First", "Region", "Country", null),
                geo("Second", "Region", "Country", null))));

        assertThat(names(service.suggest("q", 5))).containsExactly("First", "Second");
    }

    @Test
    void composesFullLabelFromNameRegionAndCountry() {
        LocationService service = new LocationService(stubReturning(List.of(
                geo("London", "England", "United Kingdom", 8_000_000L))));

        assertThat(service.suggest("q", 5).get(0).label()).isEqualTo("London, England, United Kingdom");
    }

    @Test
    void dropsMissingLabelPartsGracefully() {
        // No admin1: the label degrades to "name, country" without a dangling comma.
        LocationService service = new LocationService(stubReturning(List.of(
                geo("Lo", null, "Belgium", 1_000L))));

        assertThat(service.suggest("q", 5).get(0).label()).isEqualTo("Lo, Belgium");
    }

    @Test
    void usesOnlyTheNameWhenRegionAndCountryAreMissing() {
        LocationService service = new LocationService(stubReturning(List.of(
                geo("Lo", null, null, null))));

        assertThat(service.suggest("q", 5).get(0).label()).isEqualTo("Lo");
    }

    @Test
    void returnsEmptyWhenProviderHasNoMatches() {
        LocationService service = new LocationService(stubReturning(List.of()));

        assertThat(service.suggest("q", 5)).isEmpty();
    }

    @Test
    void clampsToTheRequestedLimitAfterRanking() {
        // Provider returns three; limit is two — the two highest-population must survive (300, 200).
        LocationService service = new LocationService(stubReturning(List.of(
                geo("A", "Region", "Country", 100L),
                geo("B", "Region", "Country", 300L),
                geo("C", "Region", "Country", 200L))));

        assertThat(names(service.suggest("q", 2))).containsExactly("B", "C");
    }

    @Test
    void propagatesUpstreamFailuresFromTheClient() {
        LocationService service = new LocationService(stubFailingWith(new UpstreamException("provider down")));

        assertThatThrownBy(() -> service.suggest("q", 5)).isInstanceOf(UpstreamException.class);
    }

    // --- fixtures ---

    private static GeocodingClient stubReturning(List<GeoLocation> results) {
        return (query, limit) -> results;
    }

    private static GeocodingClient stubFailingWith(RuntimeException failure) {
        return (query, limit) -> {
            throw failure;
        };
    }

    private static GeoLocation geo(String name, String admin1, String country, Long population) {
        return new GeoLocation(1L, name, admin1, country, "XX", 0.0, 0.0, "UTC", population);
    }

    private static List<String> names(List<com.weather.backend.domain.model.LocationSuggestion> suggestions) {
        return suggestions.stream().map(suggestion -> suggestion.location().name()).toList();
    }
}
