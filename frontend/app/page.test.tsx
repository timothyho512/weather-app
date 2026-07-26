import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, it, expect, beforeEach, vi } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { LONDON, sampleForecast } from "../test/fixtures";
import SearchPage from "./page";

// Stand in for Next's router-backed hook: the page reads the initial selection from the URL, so the
// test controls those params directly rather than mounting a real router.
const nav = vi.hoisted(() => ({ params: new URLSearchParams() }));
vi.mock("next/navigation", () => ({ useSearchParams: () => nav.params }));

describe("SearchPage", () => {
  beforeEach(() => {
    nav.params = new URLSearchParams();
    server.use(
      http.get("*/api/v1/favourites", () => HttpResponse.json({ favourites: [] })),
      http.get("*/api/v1/locations", () => HttpResponse.json({ results: [LONDON] })),
      http.get("*/api/v1/forecast", () => HttpResponse.json(sampleForecast())),
    );
  });

  it("starts on the empty state, then shows a forecast after a place is searched and picked", async () => {
    renderWithSwr(<SearchPage />);

    // Empty state first.
    expect(await screen.findByText(/tap ⭐ to save/i)).toBeInTheDocument();

    // Search and select.
    await userEvent.type(screen.getByRole("combobox"), "lon");
    await userEvent.click(await screen.findByRole("option", { name: LONDON.label }));

    // The forecast replaces the empty state.
    expect(
      await screen.findByRole("heading", { name: LONDON.label }),
    ).toBeInTheDocument();
    expect(screen.getByText("Overcast")).toBeInTheDocument();
    expect(screen.queryByText(/tap ⭐ to save/i)).not.toBeInTheDocument();
  });

  it("deep-links straight to a forecast when the URL carries a place (a favourite card link)", async () => {
    nav.params = new URLSearchParams({
      label: LONDON.label,
      latitude: String(LONDON.latitude),
      longitude: String(LONDON.longitude),
    });

    renderWithSwr(<SearchPage />);

    // No searching needed — the place from the URL loads its forecast immediately.
    expect(
      await screen.findByRole("heading", { name: LONDON.label }),
    ).toBeInTheDocument();
    expect(screen.getByText("Overcast")).toBeInTheDocument();
  });

  it("stays on the empty state when the URL has a label but no coordinates", async () => {
    // A partial/hand-typed URL: missing lat/lon must fall back to the empty state, not seed a
    // forecast for (0, 0) — Number(null) is 0, not NaN, so the guard must check presence.
    nav.params = new URLSearchParams({ label: LONDON.label });

    renderWithSwr(<SearchPage />);

    expect(await screen.findByText(/tap ⭐ to save/i)).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: LONDON.label })).not.toBeInTheDocument();
  });
});
