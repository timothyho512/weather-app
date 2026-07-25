"use client";

import { useState } from "react";
import { SearchBar } from "@/components/SearchBar";
import { EmptyState } from "@/components/EmptyState";
import { ForecastView } from "@/components/ForecastView";
import type { LocationSuggestion, SelectedLocation } from "@/lib/types";

// "/" — search a place, see its forecast (docs/FRONTEND.md §3). Holds the single piece of page
// state: the selected location (null → empty state, set → forecast). Both the search bar and the
// favourite chips feed it.
export default function SearchPage() {
  const [selected, setSelected] = useState<SelectedLocation | null>(null);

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
