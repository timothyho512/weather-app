"use client";

import { useState } from "react";
import { useSearchParams } from "next/navigation";
import { SearchBar } from "@/components/SearchBar";
import { EmptyState } from "@/components/EmptyState";
import { ForecastView } from "@/components/ForecastView";
import type { LocationSuggestion, SelectedLocation } from "@/lib/types";

// Turn a favourite card's link (`/?label&latitude&longitude`) into a starting selection. Returns
// null unless all three are present and the coordinates are finite numbers, so a bare or partial
// "/" URL stays on the empty state rather than seeding a bogus forecast.
function locationFromParams(
  params: ReturnType<typeof useSearchParams>,
): SelectedLocation | null {
  const label = params.get("label");
  const latitudeRaw = params.get("latitude");
  const longitudeRaw = params.get("longitude");
  // Check presence before coercing: Number(null) and Number("") are 0, not NaN, so a missing
  // coordinate would otherwise slip past a Number.isNaN guard and seed a forecast for (0, 0). The
  // falsy check rejects null/"" but keeps a legitimate "0" (that string is truthy).
  if (!label || !latitudeRaw || !longitudeRaw) {
    return null;
  }
  const latitude = Number(latitudeRaw);
  const longitude = Number(longitudeRaw);
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) {
    return null;
  }
  return { label, latitude, longitude };
}

// The interactive home experience: search a place, see its forecast. Holds the single piece of
// page state — the selected location (null → empty state, set → forecast) — seeded once from the
// URL so a favourite card can deep-link straight to a forecast. Both the search bar and the
// favourite chips feed the same state.
export function SearchExperience() {
  const params = useSearchParams();
  const [selected, setSelected] = useState<SelectedLocation | null>(() =>
    locationFromParams(params),
  );

  function selectSuggestion(suggestion: LocationSuggestion) {
    setSelected({
      label: suggestion.label,
      latitude: suggestion.latitude,
      longitude: suggestion.longitude,
    });
  }

  return (
    <main className="mx-auto w-full max-w-2xl flex-1 px-4 py-8">
      <SearchBar onSelect={selectSuggestion} />
      <div className="mt-6">
        {selected ? (
          <ForecastView location={selected} />
        ) : (
          <EmptyState onSelect={setSelected} />
        )}
      </div>
    </main>
  );
}
