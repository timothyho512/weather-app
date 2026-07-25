import type { LocationSuggestion } from "@/lib/types";

// One row in the suggestion listbox. Per the ARIA combobox pattern, focus stays on the input —
// options are `role="option"` (not buttons/tabbable); the input's aria-activedescendant points
// at the highlighted one. Click selects; hovering highlights so mouse and keyboard agree.
export function SuggestionItem({
  suggestion,
  id,
  highlighted,
  onSelect,
  onHighlight,
}: {
  suggestion: LocationSuggestion;
  id: string;
  highlighted: boolean;
  onSelect: (location: LocationSuggestion) => void;
  onHighlight: () => void;
}) {
  return (
    <li
      id={id}
      role="option"
      aria-selected={highlighted}
      onClick={() => onSelect(suggestion)}
      onMouseMove={onHighlight}
      className={`cursor-pointer px-3 py-2 text-left text-sm ${
        highlighted ? "bg-gray-100" : ""
      }`}
    >
      {suggestion.label}
    </li>
  );
}
