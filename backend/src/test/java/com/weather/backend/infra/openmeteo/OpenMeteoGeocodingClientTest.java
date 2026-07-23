package com.weather.backend.infra.openmeteo;

import com.weather.backend.domain.exception.UpstreamException;
import com.weather.backend.domain.exception.UpstreamTimeoutException;
import com.weather.backend.domain.model.GeoLocation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenMeteoGeocodingClientTest {

    private static final String BASE_URL = "https://geocoding-api.open-meteo.com/v1";

    private MockRestServiceServer server;
    private OpenMeteoGeocodingClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new OpenMeteoGeocodingClient(builder.build());
    }

    @Test
    void mapsAResultToADomainGeoLocation() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withSuccess(LONDON_JSON, MediaType.APPLICATION_JSON));

        List<GeoLocation> results = client.search("London", 5);

        assertThat(results).hasSize(1);
        GeoLocation london = results.getFirst();
        assertThat(london.id()).isEqualTo(2643743L);
        assertThat(london.name()).isEqualTo("London");
        assertThat(london.admin1()).isEqualTo("England");
        assertThat(london.country()).isEqualTo("United Kingdom");
        assertThat(london.countryCode()).isEqualTo("GB");
        assertThat(london.latitude()).isEqualTo(51.50853);
        assertThat(london.longitude()).isEqualTo(-0.12574);
        assertThat(london.timezone()).isEqualTo("Europe/London");
        assertThat(london.population()).isEqualTo(8961989L);
    }

    @Test
    void returnsEmptyListWhenOpenMeteoOmitsTheResultsKey() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withSuccess(NO_RESULTS_JSON, MediaType.APPLICATION_JSON));

        assertThat(client.search("zzzxqq", 5)).isEmpty();
    }

    @Test
    void preservesNullOptionalFieldsForSparsePlaces() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withSuccess(SPARSE_JSON, MediaType.APPLICATION_JSON));

        GeoLocation place = client.search("Nowheresville", 5).getFirst();

        assertThat(place.name()).isEqualTo("Nowheresville");
        assertThat(place.admin1()).isNull();
        assertThat(place.country()).isNull();
        assertThat(place.countryCode()).isNull();
        assertThat(place.population()).isNull();
    }

    @Test
    void sendsTheQueryAndLimitAsNameAndCountParams() {
        server.expect(method(HttpMethod.GET))
                .andExpect(queryParam("name", "lon"))
                .andExpect(queryParam("count", "3"))
                .andRespond(withSuccess(NO_RESULTS_JSON, MediaType.APPLICATION_JSON));

        client.search("lon", 3);

        server.verify();
    }

    @Test
    void throwsUpstreamExceptionWhenOpenMeteoReturnsAServerError() {
        server.expect(method(HttpMethod.GET)).andRespond(withServerError());

        assertThatThrownBy(() -> client.search("London", 5))
                .isInstanceOf(UpstreamException.class);
    }

    @Test
    void throwsUpstreamTimeoutExceptionWhenTheRequestTimesOut() {
        server.expect(method(HttpMethod.GET))
                .andRespond(withException(new SocketTimeoutException("read timed out")));

        assertThatThrownBy(() -> client.search("London", 5))
                .isInstanceOf(UpstreamTimeoutException.class);
    }

    private static final String LONDON_JSON = """
            {"results":[
              {"id":2643743,"name":"London","latitude":51.50853,"longitude":-0.12574,
               "elevation":25.0,"feature_code":"PPLC","country_code":"GB",
               "timezone":"Europe/London","population":8961989,
               "country":"United Kingdom","admin1":"England","admin2":"Greater London"}
            ],"generationtime_ms":0.57}
            """;

    private static final String NO_RESULTS_JSON = """
            {"generationtime_ms":0.82}
            """;

    private static final String SPARSE_JSON = """
            {"results":[
              {"id":123,"name":"Nowheresville","latitude":1.0,"longitude":2.0,"timezone":"UTC"}
            ],"generationtime_ms":0.1}
            """;
}
