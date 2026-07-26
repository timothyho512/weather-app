import type {
  CreateFavouriteRequest,
  EnrichedFavouritesResponse,
  Favourite,
  FavouritesResponse,
  Forecast,
  LocationsResponse,
} from "./types";

// Typed fetch wrappers over the BFF (docs/FRONTEND.md §4). The browser only ever calls
// the same-origin Next.js proxy at /api/v1/*; the proxy forwards to Spring server-to-
// server, so there is no CORS here. Every non-2xx response is turned into an
// ApiClientError carrying the contract's machine `code`, so SWR's `error` and the UI can
// branch on it and show the safe message — never a raw status or stack.

const API_BASE = "/api/v1";

/** A failed API call, carrying the contract's `code`/`status` alongside the safe message. */
export class ApiClientError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.code = code;
  }
}

/**
 * Resolve an app path against the current origin. In the browser this is equivalent to a
 * relative fetch (the BFF is same-origin); making it absolute also lets it run outside a
 * document context (e.g. under test).
 */
function resolve(path: string): string {
  return new URL(path, window.location.origin).toString();
}

async function toError(response: Response): Promise<ApiClientError> {
  // Prefer the structured ApiError body; fall back to the status text if the body is
  // missing or not JSON (e.g. an infrastructure error page), so we never throw "undefined".
  try {
    const body = await response.json();
    if (body && typeof body.code === "string" && typeof body.message === "string") {
      return new ApiClientError(response.status, body.code, body.message);
    }
  } catch {
    // fall through to the generic error below
  }
  return new ApiClientError(
    response.status,
    "ERROR",
    response.statusText || "The request failed.",
  );
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(resolve(path), init);
  if (!response.ok) {
    throw await toError(response);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

// --- SWR keys: the request URL is the cache key (docs/FRONTEND.md §5). ---
//
// Favourites are one resource with two projections: the plain list (names + coords) and the
// weather-enriched list. Because the key IS the URL, these are two independent cache entries — the
// ⭐ and home chips read the plain key and dedup onto one request; the board reads the enriched
// key. A mutation through either must invalidate the other, or the un-mutated view shows a stale
// list until it revalidates (FavouriteStar / RemoveFavouriteButton do exactly this).

export const FAVOURITES_KEY = `${API_BASE}/favourites`;
export const FAVOURITES_WEATHER_KEY = `${API_BASE}/favourites?expand=weather`;

export function forecastKey(latitude: number, longitude: number): string {
  return `${API_BASE}/forecast?latitude=${latitude}&longitude=${longitude}`;
}

export function locationsKey(query: string, limit?: number): string {
  const params = new URLSearchParams({ query });
  if (limit !== undefined) {
    params.set("limit", String(limit));
  }
  return `${API_BASE}/locations?${params.toString()}`;
}

/** Generic SWR fetcher: the key is the URL, the value is the typed JSON body. */
export function fetcher<T>(key: string): Promise<T> {
  return request<T>(key);
}

// --- Reads --------------------------------------------------------------------

export function getForecast(latitude: number, longitude: number): Promise<Forecast> {
  return request<Forecast>(forecastKey(latitude, longitude));
}

export function getLocations(query: string, limit?: number): Promise<LocationsResponse> {
  return request<LocationsResponse>(locationsKey(query, limit));
}

export function getFavourites(): Promise<FavouritesResponse> {
  return request<FavouritesResponse>(FAVOURITES_KEY);
}

export function getFavouritesWithWeather(): Promise<EnrichedFavouritesResponse> {
  return request<EnrichedFavouritesResponse>(FAVOURITES_WEATHER_KEY);
}

// --- Mutations ----------------------------------------------------------------

export function createFavourite(body: CreateFavouriteRequest): Promise<Favourite> {
  return request<Favourite>(FAVOURITES_KEY, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

export function deleteFavourite(id: string): Promise<void> {
  return request<void>(`${FAVOURITES_KEY}/${id}`, { method: "DELETE" });
}
