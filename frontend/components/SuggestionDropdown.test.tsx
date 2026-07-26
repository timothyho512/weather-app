import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi } from "vitest";
import { LONDON } from "../test/fixtures";
import { SuggestionDropdown } from "./SuggestionDropdown";

// Presentational listbox: the parent supplies suggestions and state, so these tests pass props
// directly — no fetch, no MSW. (The fetch/min-length behaviour lives in useLocationSuggestions.)
const baseProps = {
  listboxId: "lb",
  suggestions: [LONDON],
  isLoading: false,
  error: undefined,
  highlightedIndex: -1,
  canShowMore: false,
  onSelect: vi.fn(),
  onHighlight: vi.fn(),
  onShowMore: vi.fn(),
};

describe("SuggestionDropdown", () => {
  it("renders an option per suggestion and selects it on click", async () => {
    const onSelect = vi.fn();
    render(<SuggestionDropdown {...baseProps} onSelect={onSelect} />);

    await userEvent.click(screen.getByRole("option", { name: LONDON.label }));

    expect(onSelect).toHaveBeenCalledWith(LONDON);
  });

  it("marks the highlighted option aria-selected", () => {
    render(<SuggestionDropdown {...baseProps} highlightedIndex={0} />);
    expect(screen.getByRole("option", { name: LONDON.label })).toHaveAttribute(
      "aria-selected",
      "true",
    );
  });

  it("shows a spinner while loading", () => {
    render(<SuggestionDropdown {...baseProps} suggestions={[]} isLoading />);
    expect(screen.getByRole("status", { name: /loading/i })).toBeInTheDocument();
  });

  it("shows an error state (not an empty message) when the lookup failed", () => {
    render(<SuggestionDropdown {...baseProps} suggestions={[]} error={new Error("x")} />);
    expect(screen.getByRole("alert")).toBeInTheDocument();
  });

  it("shows an empty message when there are no matches", () => {
    render(<SuggestionDropdown {...baseProps} suggestions={[]} />);
    expect(screen.getByText(/no matches/i)).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("renders the 'More' control and reports clicks when more can be shown", async () => {
    const onShowMore = vi.fn();
    render(<SuggestionDropdown {...baseProps} canShowMore onShowMore={onShowMore} />);

    await userEvent.click(screen.getByRole("button", { name: /more matching locations/i }));

    expect(onShowMore).toHaveBeenCalledOnce();
  });

  it("omits the 'More' control when nothing more can be shown", () => {
    render(<SuggestionDropdown {...baseProps} canShowMore={false} />);
    expect(
      screen.queryByRole("button", { name: /more matching locations/i }),
    ).not.toBeInTheDocument();
  });
});
