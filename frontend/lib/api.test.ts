import { describe, it, expect } from "vitest";
import { http, HttpResponse } from "msw";
import { server } from "../test/msw/server";
import {
  ApiClientError,
  createFavourite,
  deleteFavourite,
  getForecast,
} from "./api";
import type { ApiError, Favourite } from "./types";

const FAVOURITE: Favourite = {
  id: "8f3c1a2e-0000-0000-0000-000000000001",
  label: "London, England, United Kingdom",
  latitude: 51.50853,
  longitude: -0.12574,
  createdAt: "2026-07-22T18:00:00Z",
};

function apiError(status: number, code: string, message: string): ApiError {
  return { timestamp: "2026-07-22T19:30:00Z", status, code, message };
}

describe("getForecast", () => {
  it("requests /api/v1/forecast with the coordinates and returns the parsed body", async () => {
    let seenUrl: URL | undefined;
    server.use(
      http.get("*/api/v1/forecast", ({ request }) => {
        seenUrl = new URL(request.url);
        return HttpResponse.json({ location: { timezone: "Europe/London" } });
      }),
    );

    const forecast = await getForecast(51.5, -0.13);

    expect(seenUrl?.searchParams.get("latitude")).toBe("51.5");
    expect(seenUrl?.searchParams.get("longitude")).toBe("-0.13");
    expect(forecast.location.timezone).toBe("Europe/London");
  });

  it("throws a typed ApiClientError carrying the contract code and message on a 4xx", async () => {
    server.use(
      http.get("*/api/v1/forecast", () =>
        HttpResponse.json(
          apiError(400, "VALIDATION_ERROR", "The request was invalid."),
          { status: 400 },
        ),
      ),
    );

    const error = await getForecast(999, 0).catch((e) => e);

    expect(error).toBeInstanceOf(ApiClientError);
    expect(error.status).toBe(400);
    expect(error.code).toBe("VALIDATION_ERROR");
    expect(error.message).toBe("The request was invalid.");
  });

  it("still throws a usable error when the error body is not valid JSON", async () => {
    server.use(
      http.get("*/api/v1/forecast", () =>
        HttpResponse.text("<html>502 Bad Gateway</html>", { status: 502 }),
      ),
    );

    const error = await getForecast(51.5, -0.13).catch((e) => e);

    expect(error).toBeInstanceOf(ApiClientError);
    expect(error.status).toBe(502);
    expect(error.message).toBeTruthy();
  });
});

describe("createFavourite", () => {
  it("POSTs the request body as JSON and returns the created favourite", async () => {
    let received: unknown;
    server.use(
      http.post("*/api/v1/favourites", async ({ request }) => {
        received = await request.json();
        return HttpResponse.json(FAVOURITE, { status: 201 });
      }),
    );

    const created = await createFavourite({
      label: FAVOURITE.label,
      latitude: FAVOURITE.latitude,
      longitude: FAVOURITE.longitude,
    });

    expect(received).toEqual({
      label: FAVOURITE.label,
      latitude: FAVOURITE.latitude,
      longitude: FAVOURITE.longitude,
    });
    expect(created.id).toBe(FAVOURITE.id);
  });

  it("maps a 409 conflict to an ApiClientError with the FAVOURITE_EXISTS code", async () => {
    server.use(
      http.post("*/api/v1/favourites", () =>
        HttpResponse.json(
          apiError(409, "FAVOURITE_EXISTS", "A favourite already exists at these coordinates."),
          { status: 409 },
        ),
      ),
    );

    const error = await createFavourite({
      label: "London",
      latitude: 51.5,
      longitude: -0.13,
    }).catch((e) => e);

    expect(error).toBeInstanceOf(ApiClientError);
    expect(error.code).toBe("FAVOURITE_EXISTS");
  });
});

describe("deleteFavourite", () => {
  it("resolves when the backend returns 204 No Content", async () => {
    server.use(
      http.delete("*/api/v1/favourites/:id", () => new HttpResponse(null, { status: 204 })),
    );

    await expect(deleteFavourite(FAVOURITE.id)).resolves.toBeUndefined();
  });

  it("throws an ApiClientError when the favourite is unknown (404)", async () => {
    server.use(
      http.delete("*/api/v1/favourites/:id", () =>
        HttpResponse.json(
          apiError(404, "FAVOURITE_NOT_FOUND", "No favourite found with that id."),
          { status: 404 },
        ),
      ),
    );

    const error = await deleteFavourite("missing").catch((e) => e);

    expect(error).toBeInstanceOf(ApiClientError);
    expect(error.code).toBe("FAVOURITE_NOT_FOUND");
  });
});
