import type { Favourite, Forecast, LocationSuggestion } from "@/lib/types";

// Shared test data mirroring real Open-Meteo/backend shapes, so multiple component tests read
// from one source of truth rather than each re-declaring a London.

export const LONDON: LocationSuggestion = {
  id: 2643743,
  name: "London",
  admin1: "England",
  country: "United Kingdom",
  countryCode: "GB",
  label: "London, England, United Kingdom",
  latitude: 51.50853,
  longitude: -0.12574,
  timezone: "Europe/London",
  population: 8961989,
};

export const LONDON_FAVOURITE: Favourite = {
  id: "8f3c1a2e-0000-0000-0000-000000000001",
  label: "London, England, United Kingdom",
  latitude: 51.50853,
  longitude: -0.12574,
  createdAt: "2026-07-22T18:00:00Z",
};

export function sampleForecast(): Forecast {
  return {
    location: {
      latitude: 51.5,
      longitude: -0.13,
      timezone: "Europe/London",
      timezoneAbbreviation: "GMT+1",
      elevation: 23,
    },
    units: { temperature: "°C", windSpeed: "km/h", precipitation: "mm", humidity: "%" },
    current: {
      time: "2026-07-22T19:00",
      temperature: 25.8,
      apparentTemperature: 24.1,
      humidity: 39,
      weatherCode: 3,
      windSpeed: 13.3,
      precipitation: 0,
    },
    hourly: [
      { time: "2026-07-22T19:00", temperature: 25.8, weatherCode: 3, precipitationProbability: 5 },
    ],
    daily: [
      {
        date: "2026-07-22",
        weatherCode: 3,
        temperatureMax: 26.7,
        temperatureMin: 17.1,
        precipitationProbabilityMax: 10,
        windSpeedMax: 20.5,
      },
    ],
  };
}
