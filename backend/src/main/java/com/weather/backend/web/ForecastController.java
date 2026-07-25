package com.weather.backend.web;

import com.weather.backend.domain.model.Forecast;
import com.weather.backend.service.ForecastService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Forecast for a resolved coordinate. Thin: it validates the lat/lon bounds, calls the one service
 * method, and lets the domain {@link Forecast} serialise straight through (its shape is the API
 * shape). {@code @Validated} turns the range constraints below into 400s at the edge.
 */
@RestController
@RequestMapping("/api/v1/forecast")
@Validated
public class ForecastController {

    private final ForecastService forecastService;

    public ForecastController(ForecastService forecastService) {
        this.forecastService = forecastService;
    }

    @GetMapping
    public Forecast forecast(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double longitude) {
        return forecastService.getForecast(latitude, longitude);
    }
}
