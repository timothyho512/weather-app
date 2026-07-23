package com.weather.backend.domain.port;

import com.weather.backend.domain.model.Forecast;

/**
 * The forecast seam: fetches the weather at a resolved point. Returns the full provider window
 * (current + all hourly + all daily); slicing the hourly to the next 24 is a service concern.
 */
public interface ForecastClient {

    /**
     * @throws com.weather.backend.domain.exception.UpstreamException on an upstream failure
     */
    Forecast fetch(double latitude, double longitude);
}
