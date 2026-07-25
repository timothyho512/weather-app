import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, it, expect, beforeEach } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { LONDON, sampleForecast } from "../test/fixtures";
import SearchPage from "./page";

describe("SearchPage", () => {
  beforeEach(() => {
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
});
