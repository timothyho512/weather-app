"use client";

import { IconTrash } from "@tabler/icons-react";
import useSWR, { useSWRConfig } from "swr";
import { FAVOURITES_KEY, FAVOURITES_WEATHER_KEY, deleteFavourite } from "@/lib/api";
import type { EnrichedFavouritesResponse, FavouritesResponse } from "@/lib/types";

/**
 * The board's remove control. Optimistically drops the card from the enriched list, fires DELETE,
 * then revalidates — mirroring FavouriteStar's optimistic pattern, so on failure SWR rolls the
 * card back (docs/FRONTEND.md §5). The board reads `?expand=weather` while the ⭐ star and home
 * chips read the plain key; those are separate cache entries, so we also drop the place from the
 * plain-key cache *directly* (not a bare revalidate) — a revalidate only schedules a refetch and
 * keeps showing the stale list until it lands, which flashes the removed place when the user
 * navigates to a page that reads the plain key. Writing the corrected list makes that cache right
 * immediately; the destination's own on-mount revalidation confirms it against the server.
 */
export function RemoveFavouriteButton({ id, label }: { id: string; label: string }) {
  const { data, mutate } = useSWR<EnrichedFavouritesResponse>(FAVOURITES_WEATHER_KEY);
  const { mutate: mutateGlobal } = useSWRConfig();
  const favourites = data?.favourites ?? [];

  async function remove() {
    try {
      await mutate(
        async () => {
          await deleteFavourite(id);
          return undefined; // fall through to revalidation for the authoritative list
        },
        {
          optimisticData: { favourites: favourites.filter((f) => f.id !== id) },
          rollbackOnError: true,
          populateCache: false,
          revalidate: true,
        },
      );
      await mutateGlobal(
        FAVOURITES_KEY,
        (current?: FavouritesResponse) =>
          current
            ? { favourites: current.favourites.filter((f) => f.id !== id) }
            : current,
        { revalidate: false },
      );
    } catch {
      // The DELETE failed and SWR has already rolled the optimistic removal back
      // (rollbackOnError), so the board is consistent. Catching here just stops the expected
      // rejection becoming an unhandled promise; a user-facing toast is a later addition.
    }
  }

  return (
    <button
      type="button"
      onClick={remove}
      aria-label={`Remove ${label}`}
      className="rounded-full p-2 text-gray-400 hover:bg-gray-100 hover:text-gray-600"
    >
      <IconTrash size={18} />
    </button>
  );
}
