package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test for the frost hazard: two low-temperature tiers, its type, and its message wording. */
class FrostRuleTest {

    private final FrostRule rule = new FrostRule();

    @Test
    void warnsWhenLowTemperatureReachesTheWarningThreshold() {
        assertThat(rule.severityFor(droppingTo(-5.0))).contains(Severity.WARNING);
    }

    @Test
    void watchesWhenLowTemperatureReachesTheWatchThreshold() {
        assertThat(rule.severityFor(droppingTo(0.0))).contains(Severity.WATCH);
    }

    @Test
    void doesNotFireAboveTheWatchThreshold() {
        assertThat(rule.severityFor(droppingTo(0.1))).isEmpty();
    }

    @Test
    void reportsTheFrostType() {
        assertThat(rule.type()).isEqualTo(AlertType.FROST);
    }

    @Test
    void messageQuotesTheLowTemperatureAndDay() {
        assertThat(rule.message(droppingTo(-5.6)))
                .isEqualTo("Frost expected: down to -6°C on Thu.");
    }

    private static DailyForecast droppingTo(double temperatureMin) {
        // 2026-07-23 is a Thursday; only the date and temperatureMin matter to this rule.
        return new DailyForecast(LocalDate.parse("2026-07-23"), 0, 0.0, temperatureMin, 0, 0.0);
    }
}
