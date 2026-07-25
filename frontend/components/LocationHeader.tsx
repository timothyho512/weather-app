import type { SelectedLocation } from "@/lib/types";
import { FavouriteStar } from "./FavouriteStar";

// The forecast's title row: the chosen place's label and the ⭐ toggle — the one spot where a
// favourite is created from a forecast (docs/FRONTEND.md §3).
export function LocationHeader({ location }: { location: SelectedLocation }) {
  return (
    <header className="flex items-center justify-between gap-3">
      <h1 className="text-xl font-semibold text-gray-900">{location.label}</h1>
      <FavouriteStar location={location} />
    </header>
  );
}
