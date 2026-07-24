package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Fires when a day's peak temperature is hot (WATCH) or extreme (WARNING). */
@Component
public class HeatRule implements AlertRule {

    private static final double WATCH_CELSIUS = 30.0;
    private static final double WARNING_CELSIUS = 35.0;

    @Override
    public AlertType type() {
        return AlertType.HEAT;
    }

    @Override
    public Optional<Severity> severityFor(DailyForecast day) {
        double peak = day.temperatureMax();
        if (peak >= WARNING_CELSIUS) {
            return Optional.of(Severity.WARNING);
        }
        if (peak >= WATCH_CELSIUS) {
            return Optional.of(Severity.WATCH);
        }
        return Optional.empty();
    }

    @Override
    public String message(DailyForecast earliestMatch) {
        return "High temperature expected: up to %d°C on %s."
                .formatted(Math.round(earliestMatch.temperatureMax()), AlertMessages.dayName(earliestMatch));
    }
}
