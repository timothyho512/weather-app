"use client";

import { useState } from "react";
import { useSearchParams } from "next/navigation";
import { SearchBar } from "@/components/SearchBar";
import { EmptyState } from "@/components/EmptyState";
import { ForecastView } from "@/components/ForecastView";
import type { LocationSuggestion, SelectedLocation } from "@/lib/types";

// Turn a favourite card's link (`/?label&latitude&longitude`) into a starting selection. Returns
// null unless all three are present and the coordinates parse, so a bare "/" stays on the empty
// state rather than trying to render a forecast for NaN.
function locationFromParams(
  params: ReturnType<typeof useSearchParams>,
): SelectedLocation | null {
  const label = params.get("label");
  const latitude = Number(params.get("latitude"));
  const longitude = Number(params.get("longitude"));
  if (!label || Number.isNaN(latitude) || Number.isNaN(longitude)) {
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
