package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/** Fires on WMO rain codes: moderate rain (WATCH) or heavy/violent rain (WARNING). */
@Component
public class HeavyRainRule implements AlertRule {

    private static final Set<Integer> MODERATE_CODES = Set.of(63, 81);
    private static final Set<Integer> HEAVY_CODES = Set.of(65, 82);

    @Override
    public AlertType type() {
        return AlertType.HEAVY_RAIN;
    }

    @Override
    public Optional<Severity> severityFor(DailyForecast day) {
        int code = day.weatherCode();
        if (HEAVY_CODES.contains(code)) {
            return Optional.of(Severity.WARNING);
        }
        if (MODERATE_CODES.contains(code)) {
            return Optional.of(Severity.WATCH);
        }
        return Optional.empty();
    }

    @Override
    public String message(DailyForecast earliestMatch) {
        return "Heavy rain expected on %s.".formatted(AlertMessages.dayName(earliestMatch));
    }
}
