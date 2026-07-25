"use client";

import useSWR from "swr";
import { FAVOURITES_KEY } from "@/lib/api";
import type { FavouritesResponse, SelectedLocation } from "@/lib/types";

// The home quick-pick row (docs/FRONTEND.md §3): saved place names as chips that jump straight
// to their forecast using the stored coordinates — no typing, no geocoding. Reads the shared
// favourites key, so it stays in sync with the ⭐ and the board. No weather here — names only.
export function FavouriteChips({
  onSelect,
}: {
  onSelect: (location: SelectedLocation) => void;
}) {
  const { data, isLoading, error } = useSWR<FavouritesResponse>(FAVOURITES_KEY);

  // Render nothing until we actually know the list: showing the "no favourites" hint while the
  // fetch is still in flight would flash it at users who *do* have favourites. On error these
  // quick-picks are simply omitted — they're a shortcut, and the search bar remains the way in.
  if (isLoading || error) {
    return null;
  }

  const favourites = data?.favourites ?? [];

  if (favourites.length === 0) {
    return <p className="text-sm text-gray-400">Search a city and tap ⭐ to save it.</p>;
  }

  return (
    <div className="flex flex-wrap gap-2">
      {favourites.map((favourite) => (
        <button
          key={favourite.id}
          type="button"
          onClick={() =>
            onSelect({
              label: favourite.label,
              latitude: favourite.latitude,
              longitude: favourite.longitude,
            })
          }
          className="rounded-full border border-gray-300 px-3 py-1 text-sm text-gray-700 hover:bg-gray-50"
        >
          {favourite.label}
        </button>
      ))}
    </div>
  );
}
