import type { SelectedLocation } from "@/lib/types";
import { FavouriteChips } from "./FavouriteChips";

// The home screen before anything is searched (docs/FRONTEND.md §3): a one-line prompt and the
// favourites quick-pick row. Picking a chip selects that place directly.
export function EmptyState({
  onSelect,
}: {
  onSelect: (location: SelectedLocation) => void;
}) {
  return (
    <div className="flex flex-col items-center gap-6 py-16 text-center">
      <p className="text-gray-600">Search for a city to see its forecast.</p>
      <div className="w-full max-w-md">
        <p className="mb-3 text-xs font-medium uppercase tracking-wide text-gray-400">
          Your favourites
        </p>
        <div className="flex justify-center">
          <FavouriteChips onSelect={onSelect} />
        </div>
      </div>
    </div>
  );
}
