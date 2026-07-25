package com.weather.backend.service;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.ForecastLocation;
import com.weather.backend.domain.model.HourlyForecast;
import com.weather.backend.domain.model.Units;
import com.weather.backend.domain.port.ForecastClient;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit test: the one behaviour worth proving is the 24-hour hourly slice anchored on the current
 * hour. A hand-rolled fake {@link ForecastClient} stands in for the network — deterministic, no
 * Spring, no real Open-Meteo.
 */
class ForecastServiceTest {

    private static final ForecastLocation LOCATION =
            new ForecastLocation(51.5, -0.13, "Europe/London", "GMT+1", 23.0);
    private static final Units UNITS = new Units("°C", "km/h", "mm", "%");
    private static final LocalDateTime CURRENT_HOUR = LocalDateTime.parse("2026-07-22T10:00");

    @Test
    void slicesHourlyToTheNext24HoursStartingAtTheCurrentHour() {
        // 48 hours of data from 00:00; "now" is 10:00, so the next 24 run 10:00 → 09:00 next day.
        Forecast full = forecastWith(CURRENT_HOUR, hourlyFrom(CURRENT_HOUR.toLocalDate().atStartOfDay(), 48));
        ForecastService service = new ForecastService(stubReturning(full));

        Forecast result = service.getForecast(51.5, -0.13);

        assertThat(result.hourly()).hasSize(24);
        assertThat(result.hourly().get(0).time()).isEqualTo(CURRENT_HOUR);
        assertThat(result.hourly().get(23).time()).isEqualTo(LocalDateTime.parse("2026-07-23T09:00"));
    }

    @Test
    void startsTheSliceAtTheCurrentHourNotTheStartOfDay() {
        Forecast full = forecastWith(CURRENT_HOUR, hourlyFrom(CURRENT_HOUR.toLocalDate().atStartOfDay(), 48));
        ForecastService service = new ForecastService(stubReturning(full));

        Forecast result = service.getForecast(51.5, -0.13);

        assertThat(result.hourly())
                .noneMatch(hour -> hour.time().isBefore(CURRENT_HOUR));
    }

    @Test
    void keepsTheInProgressHourWhenCurrentTimeCarriesMinutes() {
        // Open-Meteo's current.time is not on the hourly grid — it carries minutes (e.g. 17:45), while
        // the hourly entries are on the hour. The strip must still start at the hour in progress
        // (17:00), not skip to 18:00: only that hourly cell carries the current hour's rain probability.
        LocalDateTime currentTime = LocalDateTime.parse("2026-07-22T17:45");
        Forecast full = forecastWith(currentTime, hourlyFrom(currentTime.toLocalDate().atStartOfDay(), 48));
        ForecastService service = new ForecastService(stubReturning(full));

        Forecast result = service.getForecast(51.5, -0.13);

        assertThat(result.hourly()).hasSize(24);
        assertThat(result.hourly().get(0).time()).isEqualTo(LocalDateTime.parse("2026-07-22T17:00"));
    }

    @Test
    void passesLocationUnitsCurrentAndDailyThroughUnchanged() {
        Forecast full = forecastWith(CURRENT_HOUR, hourlyFrom(CURRENT_HOUR.toLocalDate().atStartOfDay(), 48));
        ForecastService service = new ForecastService(stubReturning(full));

        Forecast result = service.getForecast(51.5, -0.13);

        assertThat(result.location()).isEqualTo(full.location());
        assertThat(result.units()).isEqualTo(full.units());
        assertThat(result.current()).isEqualTo(full.current());
        assertThat(result.daily()).isEqualTo(full.daily());
    }

    @Test
    void keepsAllRemainingHoursWhenFewerThan24Ahead() {
        // Only 12 hours exist from the current hour onward (data ends early); return those 12, no crash.
        Forecast full = forecastWith(CURRENT_HOUR, hourlyFrom(CURRENT_HOUR, 12));
        ForecastService service = new ForecastService(stubReturning(full));

        Forecast result = service.getForecast(51.5, -0.13);

        assertThat(result.hourly()).hasSize(12);
    }

    @Test
    void propagatesUpstreamFailuresFromTheClient() {
        ForecastService service = new ForecastService(stubFailingWith(new UpstreamException("provider down")));

        assertThatThrownBy(() -> service.getForecast(51.5, -0.13))
                .isInstanceOf(UpstreamException.class);
    }

    // --- fixtures ---

    private static ForecastClient stubReturning(Forecast forecast) {
        return (latitude, longitude) -> forecast;
    }

    private static ForecastClient stubFailingWith(RuntimeException failure) {
        return (latitude, longitude) -> {
            throw failure;
        };
    }

    private static Forecast forecastWith(LocalDateTime currentTime, List<HourlyForecast> hourly) {
        CurrentWeather current = new CurrentWeather(currentTime, 25.8, 24.1, 39, 3, 13.3, 0.0);
        return new Forecast(LOCATION, UNITS, current, hourly, sevenDaysFrom(currentTime.toLocalDate()));
    }

    private static List<HourlyForecast> hourlyFrom(LocalDateTime start, int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> new HourlyForecast(start.plusHours(i), 20.0, 3, 5))
                .toList();
    }

    private static List<DailyForecast> sevenDaysFrom(LocalDate start) {
        return IntStream.range(0, 7)
                .mapToObj(i -> new DailyForecast(start.plusDays(i), 3, 26.0, 17.0, 10, 20.0))
                .toList();
    }
}
