"use client";

import useSWR from "swr";
import { FAVOURITES_WEATHER_KEY } from "@/lib/api";
import type { EnrichedFavouritesResponse } from "@/lib/types";
import { FavouriteCard } from "@/components/FavouriteCard";
import { FavouritesEmptyState } from "@/components/FavouritesEmptyState";
import { SkeletonFavourites } from "@/components/SkeletonFavourites";
import { ErrorState } from "@/components/ErrorState";

// "/favourites" — the board (docs/FRONTEND.md §3): every saved place at a glance, enriched with
// current weather and alerts. Renders the three states every fetch must handle (loading skeleton,
// error, loaded) plus the empty state. A card whose weather failed still lists the place
// (partial degradation) — that branch lives in FavouriteCard.
export default function FavouritesPage() {
  const { data, isLoading, error, mutate } = useSWR<EnrichedFavouritesResponse>(
    FAVOURITES_WEATHER_KEY,
  );

  return (
    <main className="mx-auto w-full max-w-2xl flex-1 px-4 py-8">
      <h1 className="mb-6 text-xl font-semibold text-gray-900">Favourites</h1>

      {isLoading && <SkeletonFavourites />}

      {error && (
        <ErrorState
          message="Couldn't load your favourites. Please try again."
          onRetry={() => mutate()}
        />
      )}

      {data &&
        (data.favourites.length === 0 ? (
          <FavouritesEmptyState />
        ) : (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            {data.favourites.map((favourite) => (
              <FavouriteCard key={favourite.id} favourite={favourite} />
            ))}
          </div>
        ))}
    </main>
  );
}
