"use client";

import type { ComponentProps } from "react";
import { IconSearch } from "@tabler/icons-react";

// A controlled search box. Deliberately dumb: it holds no state and does no debouncing — the
// parent (SearchBar) owns the query and the debounce. Extra props (role, aria-*, onKeyDown) pass
// straight to the <input> so the parent can layer the ARIA combobox behaviour on top.
interface SearchInputProps
  extends Omit<ComponentProps<"input">, "value" | "onChange"> {
  value: string;
  onChange: (value: string) => void;
}

export function SearchInput({
  value,
  onChange,
  placeholder = "Search for a city…",
  ...rest
}: SearchInputProps) {
  return (
    <div className="relative">
      <IconSearch
        aria-hidden
        size={18}
        className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-gray-400"
      />
      <input
        type="search"
        aria-label="Search for a city"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        className="w-full rounded-lg border border-gray-300 py-2.5 pl-10 pr-3 text-sm focus:border-gray-400 focus:outline-none"
        {...rest}
      />
    </div>
  );
}
