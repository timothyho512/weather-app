import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse, delay } from "msw";
import { describe, it, expect, vi } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { LONDON_FAVOURITE } from "../test/fixtures";
import { FavouriteChips } from "./FavouriteChips";

describe("FavouriteChips", () => {
  it("renders a chip per favourite and selects that place on click", async () => {
    server.use(
      http.get("*/api/v1/favourites", () =>
        HttpResponse.json({ favourites: [LONDON_FAVOURITE] }),
      ),
    );
    const onSelect = vi.fn();
    renderWithSwr(<FavouriteChips onSelect={onSelect} />);

    await userEvent.click(await screen.findByRole("button", { name: /London/ }));

    expect(onSelect).toHaveBeenCalledWith({
      label: LONDON_FAVOURITE.label,
      latitude: LONDON_FAVOURITE.latitude,
      longitude: LONDON_FAVOURITE.longitude,
    });
  });

  it("shows a hint to save a place when there are no favourites", async () => {
    server.use(
      http.get("*/api/v1/favourites", () => HttpResponse.json({ favourites: [] })),
    );
    renderWithSwr(<FavouriteChips onSelect={vi.fn()} />);

    expect(await screen.findByText(/tap ⭐ to save/i)).toBeInTheDocument();
  });

  it("does not flash the empty hint while favourites are still loading", async () => {
    server.use(
      http.get("*/api/v1/favourites", async () => {
        await delay(30);
        return HttpResponse.json({ favourites: [LONDON_FAVOURITE] });
      }),
    );
    renderWithSwr(<FavouriteChips onSelect={vi.fn()} />);

    // Synchronously after render the fetch is in flight — the "no favourites" hint must not show.
    expect(screen.queryByText(/tap ⭐ to save/i)).not.toBeInTheDocument();

    // Once loaded, the chip appears and the hint never did.
    expect(await screen.findByRole("button", { name: /London/ })).toBeInTheDocument();
    expect(screen.queryByText(/tap ⭐ to save/i)).not.toBeInTheDocument();
  });
});
