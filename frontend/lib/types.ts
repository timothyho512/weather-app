// TypeScript mirror of the API contract in docs/API.md. Field names are camelCase,
// exactly as the Spring backend serialises them. Nullable fields use `| null` where the
// contract says a value may genuinely be absent (Open-Meteo omits it) — the UI renders
// those as "—" rather than fabricating a zero.

/** The single error shape every endpoint returns on failure (docs/API.md "Error model"). */
export interface ApiError {
  timestamp: string;
  status: number;
  code: string;
  message: string;
}

// --- /locations ---------------------------------------------------------------

export interface LocationSuggestion {
  id: number;
  name: string;
  admin1: string | null;
  country: string | null;
  countryCode: string | null;
  label: string;
  latitude: number;
  longitude: number;
  timezone: string;
  population: number | null;
}

export interface LocationsResponse {
  results: LocationSuggestion[];
}

// --- /forecast ----------------------------------------------------------------

/** Current conditions — shared between /forecast and the enriched favourites view. */
export interface CurrentWeather {
  time: string;
  temperature: number;
  apparentTemperature: number;
  humidity: number;
  weatherCode: number;
  windSpeed: number;
  precipitation: number;
}

export interface HourlyEntry {
  time: string;
  temperature: number;
  weatherCode: number;
  precipitationProbability: number | null;
}

export interface DailyEntry {
  date: string;
  weatherCode: number;
  temperatureMax: number;
  temperatureMin: number;
  precipitationProbabilityMax: number | null;
  windSpeedMax: number;
}

export interface ForecastLocation {
  latitude: number;
  longitude: number;
  timezone: string;
  timezoneAbbreviation: string;
  elevation: number;
}

export interface ForecastUnits {
  temperature: string;
  windSpeed: string;
  precipitation: string;
  humidity: string;
}

export interface Forecast {
  location: ForecastLocation;
  units: ForecastUnits;
  current: CurrentWeather;
  hourly: HourlyEntry[];
  daily: DailyEntry[];
}

// --- alerts (favourites dashboard) --------------------------------------------

export type AlertType = "FROST" | "HEAT" | "HIGH_WIND" | "HEAVY_RAIN" | "SEVERE";
export type AlertSeverity = "WATCH" | "WARNING";

export interface Alert {
  type: AlertType;
  severity: AlertSeverity;
  date: string;
  message: string;
}

// --- /favourites --------------------------------------------------------------

export interface Favourite {
  id: string;
  label: string;
  latitude: number;
  longitude: number;
  createdAt: string;
}

export interface FavouritesResponse {
  favourites: Favourite[];
}

export type FavouriteStatus = "OK" | "UNAVAILABLE";

/** A favourite enriched by ?expand=weather; `current` is null when status is UNAVAILABLE. */
export interface FavouriteWeather extends Favourite {
  status: FavouriteStatus;
  current: CurrentWeather | null;
  alerts: Alert[];
}

export interface EnrichedFavouritesResponse {
  favourites: FavouriteWeather[];
}

export interface CreateFavouriteRequest {
  label: string;
  latitude: number;
  longitude: number;
}

/**
 * A place the user has chosen (from a suggestion or a favourite chip): the label plus the
 * coordinates the forecast is fetched by. The forecast endpoint doesn't return a name, so the
 * client carries the label it already holds (docs/API.md §2).
 */
export interface SelectedLocation {
  label: string;
  latitude: number;
  longitude: number;
}
