package com.weather.backend.domain.port;

import com.weather.backend.domain.model.GeoLocation;

import java.util.List;

/**
 * The geocoding seam: turns a search string into candidate places. Returns them as the
 * provider ranked them — re-ranking, label composition and limit-clamping are service
 * concerns, not the adapter's.
 */
public interface GeocodingClient {

    /**
     * @param query the (partial) place name typed by the user
     * @param limit maximum number of suggestions to request
     * @return matching places, possibly empty; never {@code null}
     * @throws com.weather.backend.domain.exception.UpstreamException on an upstream failure
     */
    List<GeoLocation> search(String query, int limit);
}
