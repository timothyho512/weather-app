package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Fires when a day's low temperature reaches frost (WATCH) or hard frost (WARNING). */
@Component
public class FrostRule implements AlertRule {

    private static final double WATCH_CELSIUS = 0.0;
    private static final double WARNING_CELSIUS = -5.0;

    @Override
    public AlertType type() {
        return AlertType.FROST;
    }

    @Override
    public Optional<Severity> severityFor(DailyForecast day) {
        double low = day.temperatureMin();
        if (low <= WARNING_CELSIUS) {
            return Optional.of(Severity.WARNING);
        }
        if (low <= WATCH_CELSIUS) {
            return Optional.of(Severity.WATCH);
        }
        return Optional.empty();
    }

    @Override
    public String message(DailyForecast earliestMatch) {
        return "Frost expected: down to %d°C on %s."
                .formatted(Math.round(earliestMatch.temperatureMin()), AlertMessages.dayName(earliestMatch));
    }
}
