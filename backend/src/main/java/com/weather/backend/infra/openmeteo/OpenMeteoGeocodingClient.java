package com.weather.backend.infra.openmeteo;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.GeoLocation;
import com.weather.backend.domain.port.GeocodingClient;
import com.weather.backend.infra.openmeteo.dto.GeocodingResponse;
import com.weather.backend.infra.openmeteo.dto.GeocodingResult;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.util.List;

/** Open-Meteo geocoding adapter: fetches suggestions and maps them to domain {@link GeoLocation}s. */
@Component
class OpenMeteoGeocodingClient implements GeocodingClient {

    private final RestClient restClient;

    OpenMeteoGeocodingClient(RestClient geocodingRestClient) {
        this.restClient = geocodingRestClient;
    }

    @Override
    public List<GeoLocation> search(String query, int limit) {
        GeocodingResponse response = fetch(query, limit);
        if (response == null || response.results() == null) {
            return List.of();
        }
        return response.results().stream().map(OpenMeteoGeocodingClient::toDomain).toList();
    }

    private GeocodingResponse fetch(String query, int limit) {
        try {
            return restClient.get()
                    .uri(uri -> uri.path("/search")
                            .queryParam("name", query)
                            .queryParam("count", limit)
                            .queryParam("language", "en")
                            .build())
                    .retrieve()
                    .body(GeocodingResponse.class);
        } catch (ResourceAccessException ex) {
            if (ex.getMostSpecificCause() instanceof SocketTimeoutException) {
                throw new UpstreamTimeoutException("Geocoding request timed out", ex);
            }
            throw new UpstreamException("Geocoding provider unreachable", ex);
        } catch (RestClientResponseException ex) {
            throw new UpstreamException("Geocoding provider returned an error", ex);
        }
    }

    private static GeoLocation toDomain(GeocodingResult result) {
        return new GeoLocation(
                result.id(),
                result.name(),
                result.admin1(),
                result.country(),
                result.countryCode(),
                result.latitude(),
                result.longitude(),
                result.timezone(),
                result.population());
    }
}
