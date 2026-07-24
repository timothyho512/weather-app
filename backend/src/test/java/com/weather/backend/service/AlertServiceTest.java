package com.weather.backend.service;

import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.Severity;
import com.weather.backend.service.alert.FrostRule;
import com.weather.backend.service.alert.HeatRule;
import com.weather.backend.service.alert.HeavyRainRule;
import com.weather.backend.service.alert.HighWindRule;
import com.weather.backend.service.alert.SevereRule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit test for the aggregation the service owns on top of the rules: window the daily forecast,
 * collapse each firing type into one alert (max severity, earliest day), and sort WARNING-first.
 * The real rule strategies are wired in — they are pure and already covered by their own tests.
 */
class AlertServiceTest {

    private final AlertService service = new AlertService(List.of(
            new HeatRule(), new FrostRule(), new HighWindRule(), new HeavyRainRule(), new SevereRule()));

    @Test
    void emitsNoAlertsWhenNoHazardFires() {
        assertThat(service.evaluate(forecastOf(
                calm("2026-07-20"), calm("2026-07-21"), calm("2026-07-22")))).isEmpty();
    }

    @Test
    void emitsOneAlertPerFiringType() {
        // A single day that is both extremely hot and windy trips two independent rules.
        List<Alert> alerts = service.evaluate(forecastOf(hotAndWindy("2026-07-20")));

        assertThat(alerts).extracting(Alert::type)
                .containsExactlyInAnyOrder(AlertType.HEAT, AlertType.HIGH_WIND);
    }

    @Test
    void collapsesRepeatedDaysOfOneTypeIntoASingleAlertDatedToTheEarliest() {
        List<Alert> alerts = service.evaluate(forecastOf(
                hot("2026-07-20", 31.0), hot("2026-07-21", 32.0), hot("2026-07-22", 33.0)));

        assertThat(alerts).singleElement().satisfies(alert -> {
            assertThat(alert.type()).isEqualTo(AlertType.HEAT);
            assertThat(alert.date()).isEqualTo(LocalDate.parse("2026-07-20"));
        });
    }

    @Test
    void reportsTheMaxSeverityAnchoredToTheEarliestDayThatReachesIt() {
        // A mild-then-severe spell: the alert must report the WARNING and speak entirely from the
        // first WARNING day (07-21) — not the earliest firing day (07-20), nor the hottest (07-22).
        List<Alert> alerts = service.evaluate(forecastOf(
                hot("2026-07-20", 31.0),    // WATCH
                hot("2026-07-21", 36.0),    // WARNING — the reported severity, and the earliest one
                hot("2026-07-22", 40.0)));  // also WARNING, but later

        assertThat(alerts).singleElement().satisfies(alert -> {
            assertThat(alert.severity()).isEqualTo(Severity.WARNING);
            assertThat(alert.date()).isEqualTo(LocalDate.parse("2026-07-21"));
            assertThat(alert.message()).isEqualTo("High temperature expected: up to 36°C on Tue.");
        });
    }

    @Test
    void ignoresDaysBeyondTheThreeDayWindow() {
        List<Alert> alerts = service.evaluate(forecastOf(
                calm("2026-07-20"), calm("2026-07-21"), calm("2026-07-22"),
                hot("2026-07-23", 40.0)));   // fourth day — outside the window

        assertThat(alerts).isEmpty();
    }

    @Test
    void sortsWarningsBeforeWatches() {
        // One day that fires HEAT at WARNING (36°C) and HIGH_WIND at WATCH (50 km/h).
        List<Alert> alerts = service.evaluate(forecastOf(hotAndWindy("2026-07-20")));

        assertThat(alerts).extracting(Alert::severity)
                .containsExactly(Severity.WARNING, Severity.WATCH);
    }

    // --- fixtures ---

    private static Forecast forecastOf(DailyForecast... daily) {
        // AlertService reads only the daily window; location/units/current/hourly are irrelevant here.
        return new Forecast(null, null, null, List.of(), List.of(daily));
    }

    private static DailyForecast day(String date, int weatherCode, double tempMax, double tempMin, double windMax) {
        return new DailyForecast(LocalDate.parse(date), weatherCode, tempMax, tempMin, 0, windMax);
    }

    private static DailyForecast calm(String date) {
        return day(date, 0, 20.0, 10.0, 5.0);
    }

    private static DailyForecast hot(String date, double tempMax) {
        return day(date, 0, tempMax, 10.0, 5.0);
    }

    private static DailyForecast hotAndWindy(String date) {
        return day(date, 0, 36.0, 10.0, 50.0);
    }
}
