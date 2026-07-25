import Link from "next/link";

// Persistent nav across the two pages (docs/FRONTEND.md §2): search and the favourites board.
export function Header() {
  return (
    <header className="border-b border-gray-200">
      <nav className="mx-auto flex w-full max-w-2xl items-center justify-between px-4 py-3">
        <Link href="/" className="font-semibold text-gray-900">
          Weather
        </Link>
        <div className="flex gap-4 text-sm text-gray-600">
          <Link href="/" className="hover:text-gray-900">
            Search
          </Link>
          <Link href="/favourites" className="hover:text-gray-900">
            Favourites
          </Link>
        </div>
      </nav>
    </header>
  );
}
