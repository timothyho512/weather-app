package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test for the heat hazard: two temperature tiers, its type, and its message wording. */
class HeatRuleTest {

    private final HeatRule rule = new HeatRule();

    @Test
    void warnsWhenPeakTemperatureReachesTheWarningThreshold() {
        assertThat(rule.severityFor(peakingAt(35.0))).contains(Severity.WARNING);
    }

    @Test
    void watchesWhenPeakTemperatureReachesTheWatchThreshold() {
        assertThat(rule.severityFor(peakingAt(30.0))).contains(Severity.WATCH);
    }

    @Test
    void doesNotFireBelowTheWatchThreshold() {
        assertThat(rule.severityFor(peakingAt(29.9))).isEmpty();
    }

    @Test
    void reportsTheHeatType() {
        assertThat(rule.type()).isEqualTo(AlertType.HEAT);
    }

    @Test
    void messageQuotesThePeakTemperatureAndDay() {
        assertThat(rule.message(peakingAt(34.4)))
                .isEqualTo("High temperature expected: up to 34°C on Thu.");
    }

    private static DailyForecast peakingAt(double temperatureMax) {
        // 2026-07-23 is a Thursday; only the date and temperatureMax matter to this rule.
        return new DailyForecast(LocalDate.parse("2026-07-23"), 0, temperatureMax, 0.0, 0, 0.0);
    }
}
