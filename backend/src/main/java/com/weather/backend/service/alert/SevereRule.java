package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Fires on WMO codes for genuinely dangerous conditions — thunderstorm, freezing rain, heavy snow.
 * Warning-only: these have no advisory tier.
 */
@Component
public class SevereRule implements AlertRule {

    private static final Set<Integer> SEVERE_CODES = Set.of(
            95, 96, 99,   // thunderstorm
            66, 67,       // freezing rain
            75, 86);      // heavy snowfall

    @Override
    public AlertType type() {
        return AlertType.SEVERE;
    }

    @Override
    public Optional<Severity> severityFor(DailyForecast day) {
        return SEVERE_CODES.contains(day.weatherCode())
                ? Optional.of(Severity.WARNING)
                : Optional.empty();
    }

    @Override
    public String message(DailyForecast earliestMatch) {
        return "Severe weather expected on %s.".formatted(AlertMessages.dayName(earliestMatch));
    }
}
