package com.weather.backend.service;

import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.HourlyForecast;
import com.weather.backend.domain.port.ForecastClient;
import org.springframework.stereotype.Service;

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
     * Trims the full provider window to the next 24 hourly entries. The anchor is the provider's own
     * {@code current.time} — same local, offset-naive scale as the hourly times — so no clock or
     * timezone maths is needed. {@code dropWhile} skips the hours already past (the list is
     * time-ascending) and {@code limit} takes the strip, naturally clamping when fewer than 24 remain.
     */
    private static List<HourlyForecast> sliceNext24Hours(Forecast forecast) {
        return forecast.hourly().stream()
                .dropWhile(hour -> hour.time().isBefore(forecast.current().time()))
                .limit(HOURS_AHEAD)
                .toList();
    }
}
