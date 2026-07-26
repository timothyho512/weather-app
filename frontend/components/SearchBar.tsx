"use client";

import { useCallback, useEffect, useId, useRef, useState, type KeyboardEvent } from "react";
import { useDebounce } from "@/lib/useDebounce";
import { useLocationSuggestions } from "@/lib/useLocationSuggestions";
import type { LocationSuggestion } from "@/lib/types";
import { SearchInput } from "./SearchInput";
import { SuggestionDropdown, optionId } from "./SuggestionDropdown";

const DEBOUNCE_MS = 250;
const NONE = -1;

// The combobox: owns the query, its debounce, and the keyboard/highlight state, then coordinates
// the input and the (presentational) suggestion listbox. Implements the ARIA combobox pattern —
// focus stays on the input, which points at the highlighted option via aria-activedescendant
// (docs/FRONTEND.md §5: "Dropdown open / highlighted index").
export function SearchBar({
  onSelect,
}: {
  onSelect: (location: LocationSuggestion) => void;
}) {
  const [query, setQuery] = useState("");
  const [open, setOpen] = useState(false);
  const [highlighted, setHighlighted] = useState(NONE);
  const debouncedQuery = useDebounce(query, DEBOUNCE_MS);
  const { active, isLoading, error, suggestions } = useLocationSuggestions(debouncedQuery);
  const listboxId = useId();
  const containerRef = useRef<HTMLDivElement>(null);

  const showDropdown = open && active;

  function change(value: string) {
    setQuery(value);
    setOpen(true);
    setHighlighted(NONE);
  }

  const close = useCallback(() => {
    setOpen(false);
    setHighlighted(NONE);
  }, []);

  // Close the dropdown when the user clicks anywhere outside it (Escape and selection already
  // close it). Listening on mousedown — not blur — keeps focus handling out of it and still fires
  // before a click elsewhere would; the ref lets a click *inside* (a suggestion) pass through.
  useEffect(() => {
    if (!showDropdown) {
      return;
    }
    function onPointerDown(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        close();
      }
    }
    document.addEventListener("mousedown", onPointerDown);
    return () => document.removeEventListener("mousedown", onPointerDown);
  }, [showDropdown, close]);

  function choose(location: LocationSuggestion) {
    onSelect(location);
    setQuery("");
    close();
  }

  function onKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (!showDropdown) {
      return;
    }
    const count = suggestions.length;
    switch (event.key) {
      case "ArrowDown":
        event.preventDefault();
        if (count > 0) setHighlighted((i) => (i + 1) % count);
        break;
      case "ArrowUp":
        event.preventDefault();
        if (count > 0) setHighlighted((i) => (i <= 0 ? count - 1 : i - 1));
        break;
      case "Enter":
        if (highlighted >= 0 && highlighted < count) {
          event.preventDefault();
          choose(suggestions[highlighted]);
        }
        break;
      case "Escape":
        event.preventDefault();
        close();
        break;
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <SearchInput
        value={query}
        onChange={change}
        onKeyDown={onKeyDown}
        role="combobox"
        aria-expanded={showDropdown}
        aria-controls={listboxId}
        aria-autocomplete="list"
        aria-activedescendant={
          highlighted >= 0 ? optionId(listboxId, highlighted) : undefined
        }
      />
      {showDropdown && (
        <div className="absolute z-10 mt-1 w-full overflow-hidden rounded-lg border border-gray-200 bg-white shadow-lg">
          <SuggestionDropdown
            listboxId={listboxId}
            suggestions={suggestions}
            isLoading={isLoading}
            error={error}
            highlightedIndex={highlighted}
            onSelect={choose}
            onHighlight={setHighlighted}
          />
        </div>
      )}
    </div>
  );
}
