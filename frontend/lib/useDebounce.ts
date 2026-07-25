import { useEffect, useState } from "react";

// Returns a value that only updates once `delayMs` has passed with no further change. Used to
// hold the search query steady between keystrokes so the suggestions SWR key changes once the
// user pauses, not on every character (docs/FRONTEND.md §5).
export function useDebounce<T>(value: T, delayMs: number): T {
  const [debounced, setDebounced] = useState(value);

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delayMs);
    return () => clearTimeout(timer);
  }, [value, delayMs]);

  return debounced;
}
