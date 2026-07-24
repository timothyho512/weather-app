package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test for the heavy-rain hazard: WMO rain codes across two tiers, its type, and its message. */
class HeavyRainRuleTest {

    private final HeavyRainRule rule = new HeavyRainRule();

    @Test
    void warnsOnHeavyRainCodes() {
        assertThat(rule.severityFor(coded(65))).contains(Severity.WARNING);
        assertThat(rule.severityFor(coded(82))).contains(Severity.WARNING);
    }

    @Test
    void watchesOnModerateRainCodes() {
        assertThat(rule.severityFor(coded(63))).contains(Severity.WATCH);
        assertThat(rule.severityFor(coded(81))).contains(Severity.WATCH);
    }

    @Test
    void doesNotFireOnUnrelatedCodes() {
        assertThat(rule.severityFor(coded(0))).isEmpty();   // clear sky
        assertThat(rule.severityFor(coded(95))).isEmpty();  // thunderstorm belongs to SevereRule
    }

    @Test
    void reportsTheHeavyRainType() {
        assertThat(rule.type()).isEqualTo(AlertType.HEAVY_RAIN);
    }

    @Test
    void messageNamesTheDay() {
        assertThat(rule.message(coded(65))).isEqualTo("Heavy rain expected on Thu.");
    }

    private static DailyForecast coded(int weatherCode) {
        // 2026-07-23 is a Thursday; only the date and weatherCode matter to this rule.
        return new DailyForecast(LocalDate.parse("2026-07-23"), weatherCode, 0.0, 0.0, 0, 0.0);
    }
}
