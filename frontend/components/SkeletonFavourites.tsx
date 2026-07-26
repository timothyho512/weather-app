// The board's loading placeholder (docs/FRONTEND.md §3): a grid of pulsing cards whose shape
// mirrors the real FavouriteCard grid, so the layout doesn't jump when the data arrives.
const SKELETON_CARDS = 4;

export function SkeletonFavourites() {
  return (
    <div aria-hidden className="grid grid-cols-1 gap-4 sm:grid-cols-2">
      {Array.from({ length: SKELETON_CARDS }).map((_, i) => (
        <div key={i} className="animate-pulse rounded-xl border border-gray-200 p-4">
          <div className="mb-3 h-4 w-2/3 rounded bg-gray-200" />
          <div className="flex items-center gap-3">
            <div className="h-9 w-9 rounded-full bg-gray-200" />
            <div className="h-7 w-12 rounded bg-gray-200" />
          </div>
        </div>
      ))}
    </div>
  );
}
