package com.weather.backend.infra.openmeteo;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.CurrentWeather;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.ForecastLocation;
import com.weather.backend.domain.model.HourlyForecast;
import com.weather.backend.domain.model.Units;
import com.weather.backend.domain.port.ForecastClient;
import com.weather.backend.infra.openmeteo.dto.ForecastCurrent;
import com.weather.backend.infra.openmeteo.dto.ForecastDaily;
import com.weather.backend.infra.openmeteo.dto.ForecastHourly;
import com.weather.backend.infra.openmeteo.dto.ForecastResponse;
import com.weather.backend.infra.openmeteo.dto.ForecastUnits;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

/** Open-Meteo forecast adapter: fetches the forecast and maps it to the domain {@link Forecast}. */
@Component
class OpenMeteoForecastClient implements ForecastClient {

    // The requested fields are coupled to the DTOs/mappers below, so they live as constants,
    // not as tunable config. timezone=auto returns times local to the queried location.
    private static final String CURRENT_FIELDS =
            "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,precipitation";
    private static final String HOURLY_FIELDS =
            "temperature_2m,weather_code,precipitation_probability";
    private static final String DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max";

    private final RestClient restClient;
    private final int forecastDays;

    OpenMeteoForecastClient(RestClient forecastRestClient, OpenMeteoProperties properties) {
        this.restClient = forecastRestClient;
        this.forecastDays = properties.forecastDays();
    }

    @Override
    public Forecast fetch(double latitude, double longitude) {
        ForecastResponse response = request(latitude, longitude);
        return toDomain(response);
    }

    private ForecastResponse request(double latitude, double longitude) {
        try {
            return restClient.get()
                    .uri(uri -> uri.path("/forecast")
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("current", CURRENT_FIELDS)
                            .queryParam("hourly", HOURLY_FIELDS)
                            .queryParam("daily", DAILY_FIELDS)
                            .queryParam("timezone", "auto")
                            .queryParam("forecast_days", forecastDays)
                            .build())
                    .retrieve()
                    .body(ForecastResponse.class);
        } catch (ResourceAccessException ex) {
            if (ex.getMostSpecificCause() instanceof SocketTimeoutException) {
                throw new UpstreamTimeoutException("Forecast request timed out", ex);
            }
            throw new UpstreamException("Forecast provider unreachable", ex);
        } catch (RestClientResponseException ex) {
            throw new UpstreamException("Forecast provider returned an error", ex);
        }
    }

    private static Forecast toDomain(ForecastResponse response) {
        return new Forecast(
                toLocation(response),
                toUnits(response.currentUnits()),
                toCurrent(response.current()),
                toHourly(response.hourly()),
                toDaily(response.daily()));
    }

    private static ForecastLocation toLocation(ForecastResponse r) {
        return new ForecastLocation(
                r.latitude(), r.longitude(), r.timezone(), r.timezoneAbbreviation(), r.elevation());
    }

    private static Units toUnits(ForecastUnits u) {
        return new Units(u.temperature(), u.windSpeed(), u.precipitation(), u.humidity());
    }

    private static CurrentWeather toCurrent(ForecastCurrent c) {
        return new CurrentWeather(
                LocalDateTime.parse(c.time()), c.temperature(), c.apparentTemperature(),
                c.humidity(), c.weatherCode(), c.windSpeed(), c.precipitation());
    }

    private static List<HourlyForecast> toHourly(ForecastHourly h) {
        return IntStream.range(0, h.time().size())
                .mapToObj(i -> new HourlyForecast(
                        LocalDateTime.parse(h.time().get(i)),
                        h.temperature().get(i),
                        h.weatherCode().get(i),
                        h.precipitationProbability().get(i)))
                .toList();
    }

    private static List<DailyForecast> toDaily(ForecastDaily d) {
        return IntStream.range(0, d.time().size())
                .mapToObj(i -> new DailyForecast(
                        LocalDate.parse(d.time().get(i)),
                        d.weatherCode().get(i),
                        d.temperatureMax().get(i),
                        d.temperatureMin().get(i),
                        d.precipitationProbabilityMax().get(i),
                        d.windSpeedMax().get(i)))
                .toList();
    }
}
