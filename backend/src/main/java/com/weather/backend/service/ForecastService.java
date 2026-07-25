package com.weather.backend.service;

import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.HourlyForecast;
import com.weather.backend.domain.port.ForecastClient;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Fetches a forecast and shapes it for the search/forecast page: the current conditions and the
 * 7-day daily pass through, while the hourly strip is sliced to the next 24 hours from the current
 * hour (the provider returns full calendar days).
 */
@Service
public class ForecastService {

    // The "rolling next 24 hours" product decision, in one named place rather than a bare literal.
    private static final int HOURS_AHEAD = 24;

    private final ForecastClient forecastClient;

    public ForecastService(ForecastClient forecastClient) {
        this.forecastClient = forecastClient;
    }

    public Forecast getForecast(double latitude, double longitude) {
        Forecast full = forecastClient.fetch(latitude, longitude);
        List<HourlyForecast> next24 = sliceNext24Hours(full);
        return new Forecast(full.location(), full.units(), full.current(), next24, full.daily());
    }

    /**
     * Trims the full provider window to the next 24 hourly entries, starting at the hour in progress.
     * The provider's {@code current.time} carries minutes (e.g. 17:45) while the hourly entries sit on
     * the hour, so we truncate the anchor down to the hour (→ 17:00) before comparing — otherwise the
     * hour the user is currently in gets dropped, taking its rain probability (which the current block
     * doesn't carry) with it. Both times are the location's local, offset-naive scale, so no timezone
     * maths is needed. {@code dropWhile} skips the earlier hours (the list is time-ascending) and
     * {@code limit} takes the strip, naturally clamping when fewer than 24 remain.
     */
    private static List<HourlyForecast> sliceNext24Hours(Forecast forecast) {
        LocalDateTime currentHour = forecast.current().time().truncatedTo(ChronoUnit.HOURS);
        return forecast.hourly().stream()
                .dropWhile(hour -> hour.time().isBefore(currentHour))
                .limit(HOURS_AHEAD)
                .toList();
    }
}
