import type { LocationSuggestion } from "@/lib/types";
import { ErrorState } from "./ErrorState";
import { Spinner } from "./Spinner";
import { SuggestionItem } from "./SuggestionItem";

/** The DOM id of the option at `index`, shared by the listbox and the input's aria-activedescendant. */
export function optionId(listboxId: string, index: number): string {
  return `${listboxId}-option-${index}`;
}

interface SuggestionDropdownProps {
  listboxId: string;
  suggestions: LocationSuggestion[];
  isLoading: boolean;
  error: unknown;
  highlightedIndex: number;
  canShowMore: boolean;
  onSelect: (location: LocationSuggestion) => void;
  onHighlight: (index: number) => void;
  onShowMore: () => void;
}

// The suggestions popup — a presentational listbox. The parent (SearchBar) owns the fetch and the
// keyboard/highlight state; this just renders the three states (docs/FRONTEND.md §5) and the
// options, with the highlighted one marked aria-selected.
export function SuggestionDropdown({
  listboxId,
  suggestions,
  isLoading,
  error,
  highlightedIndex,
  canShowMore,
  onSelect,
  onHighlight,
  onShowMore,
}: SuggestionDropdownProps) {
  if (isLoading) {
    return (
      <div className="flex justify-center p-4">
        <Spinner />
      </div>
    );
  }

  if (error) {
    return <ErrorState message="Couldn't load suggestions. Please try again." />;
  }

  if (suggestions.length === 0) {
    return <p className="p-3 text-sm text-gray-500">No matches found.</p>;
  }

  return (
    <>
      <ul id={listboxId} role="listbox" className="divide-y divide-gray-100">
        {suggestions.map((suggestion, index) => (
          <SuggestionItem
            key={suggestion.id}
            id={optionId(listboxId, index)}
            suggestion={suggestion}
            highlighted={index === highlightedIndex}
            onSelect={onSelect}
            onHighlight={() => onHighlight(index)}
          />
        ))}
      </ul>
      {canShowMore && (
        <button
          type="button"
          // Keep focus on the input so keyboard navigation continues after revealing more.
          onMouseDown={(event) => event.preventDefault()}
          onClick={onShowMore}
          className="w-full border-t border-gray-100 p-3 text-center text-sm font-medium text-blue-600 hover:bg-gray-50"
        >
          More matching locations
        </button>
      )}
    </>
  );
}
