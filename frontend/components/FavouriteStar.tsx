"use client";

import { IconStar, IconStarFilled } from "@tabler/icons-react";
import useSWR, { useSWRConfig } from "swr";
import {
  FAVOURITES_KEY,
  FAVOURITES_WEATHER_KEY,
  createFavourite,
  deleteFavourite,
} from "@/lib/api";
import type {
  EnrichedFavouritesResponse,
  Favourite,
  FavouritesResponse,
  SelectedLocation,
} from "@/lib/types";

// Coordinates are the favourite's identity (see DATA_MODEL uniqueness). Compare with a small
// epsilon rather than exact float equality so the same place matches despite rounding.
const COORD_EPSILON = 1e-6;

function sameLocation(a: SelectedLocation, b: SelectedLocation): boolean {
  return (
    Math.abs(a.latitude - b.latitude) < COORD_EPSILON &&
    Math.abs(a.longitude - b.longitude) < COORD_EPSILON
  );
}

/**
 * The ⭐ toggle. It reads the *shared* favourites list (FAVOURITES_KEY) to know whether this
 * place is already saved, and mutates that same cache optimistically — so the home chips and
 * the board (which read the same key) update instantly and stay in sync (docs/FRONTEND.md §5).
 * On failure SWR rolls the cache back.
 */
export function FavouriteStar({ location }: { location: SelectedLocation }) {
  const { data, mutate } = useSWR<FavouritesResponse>(FAVOURITES_KEY);
  const { mutate: mutateGlobal } = useSWRConfig();
  const favourites = data?.favourites ?? [];
  const existing = favourites.find((f) => sameLocation(f, location));
  const isFavourite = Boolean(existing);

  async function toggle() {
    try {
      if (existing) {
        const optimistic: FavouritesResponse = {
          favourites: favourites.filter((f) => f.id !== existing.id),
        };
        await mutate(
          async () => {
            await deleteFavourite(existing.id);
            return undefined; // fall through to revalidation for the authoritative list
          },
          { optimisticData: optimistic, rollbackOnError: true, populateCache: false, revalidate: true },
        );
        // The board reads the weather-enriched key (a separate cache entry). Drop the place from it
        // *directly* rather than a bare revalidate: a revalidate keeps the stale list on screen until
        // the refetch lands, flashing the removed place when the user opens the board. A removal is
        // fully derivable (filter by id), so we can write the correct list now; the board's own
        // on-mount revalidation confirms it.
        await mutateGlobal(
          FAVOURITES_WEATHER_KEY,
          (current?: EnrichedFavouritesResponse) =>
            current
              ? { favourites: current.favourites.filter((f) => f.id !== existing.id) }
              : current,
          { revalidate: false },
        );
      } else {
        const pending: Favourite = {
          id: `pending-${location.latitude},${location.longitude}`,
          label: location.label,
          latitude: location.latitude,
          longitude: location.longitude,
          createdAt: new Date().toISOString(),
        };
        await mutate(
          async () => {
            await createFavourite({
              label: location.label,
              latitude: location.latitude,
              longitude: location.longitude,
            });
            return undefined;
          },
          {
            optimisticData: { favourites: [...favourites, pending] },
            rollbackOnError: true,
            populateCache: false,
            revalidate: true,
          },
        );
        // On add we lack the weather for the new place, so we can't write a complete board entry —
        // invalidate the weather key so the board fetches it. This one still shows the new card a
        // beat late (an accepted trade), unlike removal above which is written directly.
        await mutateGlobal(FAVOURITES_WEATHER_KEY);
      }
    } catch {
      // The mutation failed and SWR has already rolled the optimistic change back
      // (rollbackOnError), so the UI is consistent. Catching here just stops the expected
      // rejection becoming an unhandled promise error; a user-facing toast is a later addition.
    }
  }

  const Icon = isFavourite ? IconStarFilled : IconStar;

  return (
    <button
      type="button"
      onClick={toggle}
      aria-pressed={isFavourite}
      aria-label={isFavourite ? "Remove from favourites" : "Add to favourites"}
      className="rounded-full p-2 text-amber-500 hover:bg-amber-50"
    >
      <Icon size={24} />
    </button>
  );
}
