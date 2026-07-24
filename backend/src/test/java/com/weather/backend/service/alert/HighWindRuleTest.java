package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test for the high-wind hazard: two wind-speed tiers, its type, and its message wording. */
class HighWindRuleTest {

    private final HighWindRule rule = new HighWindRule();

    @Test
    void warnsWhenPeakWindReachesTheWarningThreshold() {
        assertThat(rule.severityFor(gustingTo(65.0))).contains(Severity.WARNING);
    }

    @Test
    void watchesWhenPeakWindReachesTheWatchThreshold() {
        assertThat(rule.severityFor(gustingTo(45.0))).contains(Severity.WATCH);
    }

    @Test
    void doesNotFireBelowTheWatchThreshold() {
        assertThat(rule.severityFor(gustingTo(44.9))).isEmpty();
    }

    @Test
    void reportsTheHighWindType() {
        assertThat(rule.type()).isEqualTo(AlertType.HIGH_WIND);
    }

    @Test
    void messageQuotesThePeakWindAndDay() {
        assertThat(rule.message(gustingTo(52.6)))
                .isEqualTo("High winds expected: up to 53 km/h on Thu.");
    }

    private static DailyForecast gustingTo(double windSpeedMax) {
        // 2026-07-23 is a Thursday; only the date and windSpeedMax matter to this rule.
        return new DailyForecast(LocalDate.parse("2026-07-23"), 0, 0.0, 0.0, 0, windSpeedMax);
    }
}
