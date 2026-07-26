import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, it, expect, vi } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { LONDON } from "../test/fixtures";
import { SearchBar } from "./SearchBar";

function stubLocations() {
  server.use(
    http.get("*/api/v1/locations", () => HttpResponse.json({ results: [LONDON] })),
  );
}

describe("SearchBar", () => {
  it("debounces typing, shows suggestions, and reports the clicked location", async () => {
    stubLocations();
    const onSelect = vi.fn();
    renderWithSwr(<SearchBar onSelect={onSelect} />);

    await userEvent.type(screen.getByRole("combobox"), "lon");

    // findBy polls through the debounce (250ms) and the SWR fetch.
    await userEvent.click(await screen.findByRole("option", { name: LONDON.label }));

    expect(onSelect).toHaveBeenCalledWith(LONDON);
  });

  it("clears the query after a selection so the dropdown collapses", async () => {
    stubLocations();
    renderWithSwr(<SearchBar onSelect={vi.fn()} />);

    await userEvent.type(screen.getByRole("combobox"), "lon");
    await userEvent.click(await screen.findByRole("option", { name: LONDON.label }));

    expect(screen.getByRole("combobox")).toHaveValue("");
    expect(screen.queryByRole("option")).not.toBeInTheDocument();
  });

  it("highlights with ArrowDown and selects the highlighted option with Enter", async () => {
    stubLocations();
    const onSelect = vi.fn();
    renderWithSwr(<SearchBar onSelect={onSelect} />);

    await userEvent.type(screen.getByRole("combobox"), "lon");
    await screen.findByRole("option", { name: LONDON.label });

    await userEvent.keyboard("{ArrowDown}");
    expect(screen.getByRole("option", { name: LONDON.label })).toHaveAttribute(
      "aria-selected",
      "true",
    );

    await userEvent.keyboard("{Enter}");
    expect(onSelect).toHaveBeenCalledWith(LONDON);
  });

  it("closes the dropdown when clicking outside it", async () => {
    stubLocations();
    renderWithSwr(
      <div>
        <SearchBar onSelect={vi.fn()} />
        <button type="button">elsewhere</button>
      </div>,
    );

    await userEvent.type(screen.getByRole("combobox"), "lon");
    await screen.findByRole("option", { name: LONDON.label });

    await userEvent.click(screen.getByRole("button", { name: "elsewhere" }));

    expect(screen.queryByRole("option")).not.toBeInTheDocument();
  });

  it("closes the dropdown on Escape", async () => {
    stubLocations();
    renderWithSwr(<SearchBar onSelect={vi.fn()} />);

    await userEvent.type(screen.getByRole("combobox"), "lon");
    await screen.findByRole("option", { name: LONDON.label });

    await userEvent.keyboard("{Escape}");

    expect(screen.queryByRole("option")).not.toBeInTheDocument();
  });

  it("marks the combobox expanded only while suggestions are shown", async () => {
    stubLocations();
    renderWithSwr(<SearchBar onSelect={vi.fn()} />);
    const combobox = screen.getByRole("combobox");

    expect(combobox).toHaveAttribute("aria-expanded", "false");

    await userEvent.type(combobox, "lon");
    await screen.findByRole("option", { name: LONDON.label });

    expect(combobox).toHaveAttribute("aria-expanded", "true");
  });
});
