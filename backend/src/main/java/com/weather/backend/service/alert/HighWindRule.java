package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Fires when a day's peak wind speed is strong (WATCH) or dangerous (WARNING). */
@Component
public class HighWindRule implements AlertRule {

    private static final double WATCH_KMH = 45.0;
    private static final double WARNING_KMH = 65.0;

    @Override
    public AlertType type() {
        return AlertType.HIGH_WIND;
    }

    @Override
    public Optional<Severity> severityFor(DailyForecast day) {
        double peak = day.windSpeedMax();
        if (peak >= WARNING_KMH) {
            return Optional.of(Severity.WARNING);
        }
        if (peak >= WATCH_KMH) {
            return Optional.of(Severity.WATCH);
        }
        return Optional.empty();
    }

    @Override
    public String message(DailyForecast earliestMatch) {
        return "High winds expected: up to %d km/h on %s."
                .formatted(Math.round(earliestMatch.windSpeedMax()), AlertMessages.dayName(earliestMatch));
    }
}
