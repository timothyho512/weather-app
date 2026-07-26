import Link from "next/link";

// Shown on the board when nothing is saved yet (docs/FRONTEND.md §3). Points the user back to the
// search page, which is where favourites are created (the ⭐ on a forecast).
export function FavouritesEmptyState() {
  return (
    <div className="flex flex-col items-center gap-4 py-16 text-center">
      <p className="text-gray-600">You haven&apos;t saved any places yet.</p>
      <Link
        href="/"
        className="rounded-md border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
      >
        Search for a place
      </Link>
    </div>
  );
}
