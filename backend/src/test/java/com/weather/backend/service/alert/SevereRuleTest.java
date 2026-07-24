package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit test for the severe hazard: a warning-only rule over thunderstorm/freezing-rain/heavy-snow codes. */
class SevereRuleTest {

    private final SevereRule rule = new SevereRule();

    @Test
    void warnsOnThunderstormCodes() {
        assertThat(rule.severityFor(coded(95))).contains(Severity.WARNING);
        assertThat(rule.severityFor(coded(96))).contains(Severity.WARNING);
        assertThat(rule.severityFor(coded(99))).contains(Severity.WARNING);
    }

    @Test
    void warnsOnFreezingRainCodes() {
        assertThat(rule.severityFor(coded(66))).contains(Severity.WARNING);
        assertThat(rule.severityFor(coded(67))).contains(Severity.WARNING);
    }

    @Test
    void warnsOnHeavySnowCodes() {
        assertThat(rule.severityFor(coded(75))).contains(Severity.WARNING);
        assertThat(rule.severityFor(coded(86))).contains(Severity.WARNING);
    }

    @Test
    void neverIssuesAWatch() {
        // Severe is warning-only: a non-severe code yields nothing rather than a lower tier.
        assertThat(rule.severityFor(coded(63))).isEmpty();  // moderate rain belongs to HeavyRainRule
        assertThat(rule.severityFor(coded(0))).isEmpty();   // clear sky
    }

    @Test
    void reportsTheSevereType() {
        assertThat(rule.type()).isEqualTo(AlertType.SEVERE);
    }

    @Test
    void messageNamesTheDay() {
        assertThat(rule.message(coded(95))).isEqualTo("Severe weather expected on Thu.");
    }

    private static DailyForecast coded(int weatherCode) {
        // 2026-07-23 is a Thursday; only the date and weatherCode matter to this rule.
        return new DailyForecast(LocalDate.parse("2026-07-23"), weatherCode, 0.0, 0.0, 0, 0.0);
    }
}
