package com.weather.backend.web;

import com.weather.backend.domain.exception.FavouriteNotFoundException;
import com.weather.backend.domain.model.Favourite;
import com.weather.backend.service.FavouriteService;
import com.weather.backend.web.dto.CreateFavouriteRequest;
import com.weather.backend.web.dto.EnrichedFavouritesResponse;
import com.weather.backend.web.dto.FavouriteWeatherDto;
import com.weather.backend.web.dto.FavouritesResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

/**
 * Favourites CRUD and the {@code expand=weather} dashboard. Thin: it parses/validates input, calls a
 * single service method, and shapes the response. The dashboard is the collection <em>enriched</em>
 * (field-expansion pattern), not a separate resource. Delete's boolean is turned into 204/404 here,
 * so {@link FavouriteService} need not know about HTTP status.
 */
@RestController
@RequestMapping("/api/v1/favourites")
public class FavouriteController {

    private static final String EXPAND_WEATHER = "weather";

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestParam(required = false) String expand) {
        if (EXPAND_WEATHER.equals(expand)) {
            var enriched = favouriteService.listWithWeather().stream()
                    .map(FavouriteWeatherDto::from)
                    .toList();
            return ResponseEntity.ok(new EnrichedFavouritesResponse(enriched));
        }
        return ResponseEntity.ok(new FavouritesResponse(favouriteService.list()));
    }

    @PostMapping
    public ResponseEntity<Favourite> create(@Valid @RequestBody CreateFavouriteRequest request) {
        Favourite created = favouriteService.add(request.label(), request.latitude(), request.longitude());
        return ResponseEntity.created(URI.create("/api/v1/favourites/" + created.id())).body(created);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!favouriteService.delete(id)) {
            throw new FavouriteNotFoundException("No favourite with id " + id);
        }
        return ResponseEntity.noContent().build();
    }
}
