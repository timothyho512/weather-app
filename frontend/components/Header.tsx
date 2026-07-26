"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";

// One nav entry. Kept as a small local component so the active-route detection and its styling live
// in one place rather than being duplicated per link.
function NavLink({ href, label }: { href: string; label: string }) {
  const pathname = usePathname();
  const isActive = pathname === href;
  return (
    <Link
      href={href}
      aria-current={isActive ? "page" : undefined}
      className={isActive ? "font-medium text-gray-900" : "text-gray-600 hover:text-gray-900"}
    >
      {label}
    </Link>
  );
}

// Persistent nav across the two pages (docs/FRONTEND.md §2): search and the favourites board.
export function Header() {
  return (
    <header className="border-b border-gray-200">
      <nav className="mx-auto flex w-full max-w-2xl items-center justify-between px-4 py-3">
        <Link href="/" className="font-semibold text-gray-900">
          Weather
        </Link>
        <div className="flex gap-4 text-sm">
          <NavLink href="/" label="Search" />
          <NavLink href="/favourites" label="Favourites" />
        </div>
      </nav>
    </header>
  );
}
