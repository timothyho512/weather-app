import useSWR from "swr";
import { locationsKey } from "./api";
import type { LocationSuggestion, LocationsResponse } from "./types";

// Below this length we don't query — a one/no-character search is noise, and gating the SWR key
// to null means SWR simply doesn't fetch (docs/FRONTEND.md §5: conditional fetching).
export const MIN_QUERY_LENGTH = 2;

// Fetch the whole candidate set in one call (Open-Meteo's ceiling). The dropdown shows the top few
// and reveals the rest client-side, so a low-ranked namesake (London, Ohio) stays reachable without
// another request (docs/FRONTEND.md §5, docs/API.md §1).
export const SUGGESTION_FETCH_LIMIT = 100;

export interface LocationSuggestionsResult {
  active: boolean;
  isLoading: boolean;
  error: unknown;
  suggestions: LocationSuggestion[];
}

/**
 * Fetches location suggestions for a (debounced) query. Extracted from the dropdown so the
 * combobox owner (SearchBar) can read the same suggestions the list renders — it needs them to
 * drive keyboard highlighting — while the dropdown stays a pure presentational listbox.
 */
export function useLocationSuggestions(query: string): LocationSuggestionsResult {
  // Key (and search) on the trimmed query: gating already uses it, and keying on the raw string
  // would make "lon" and "lon " separate cache entries and forward the whitespace to the backend.
  const trimmed = query.trim();
  const active = trimmed.length >= MIN_QUERY_LENGTH;
  const { data, isLoading, error } = useSWR<LocationsResponse>(
    active ? locationsKey(trimmed, SUGGESTION_FETCH_LIMIT) : null,
  );

  return {
    active,
    isLoading: active && isLoading,
    error: active ? error : undefined,
    suggestions: data?.results ?? [],
  };
}
