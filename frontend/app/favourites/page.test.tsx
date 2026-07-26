import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse, delay } from "msw";
import { describe, it, expect, vi } from "vitest";
import { server } from "../../test/msw/server";
import { renderWithSwr } from "../../test/renderWithSwr";
import { stubEnrichedFavourites } from "../../test/favouritesBackend";
import { LONDON_FAVOURITE, londonWeather } from "../../test/fixtures";
import { FavouriteChips } from "../../components/FavouriteChips";
import { FavouriteStar } from "../../components/FavouriteStar";
import FavouritesPage from "./page";

describe("FavouritesPage", () => {
  it("renders a card for each saved place", async () => {
    stubEnrichedFavourites([londonWeather()]);
    renderWithSwr(<FavouritesPage />);

    expect(
      await screen.findByRole("heading", { name: /London/ }),
    ).toBeInTheDocument();
  });

  it("shows the empty state when there are no favourites", async () => {
    stubEnrichedFavourites([]);
    renderWithSwr(<FavouritesPage />);

    expect(await screen.findByText(/haven't saved any places/i)).toBeInTheDocument();
  });

  it("shows an error message when the board fails to load", async () => {
    server.use(
      http.get("*/api/v1/favourites", () =>
        HttpResponse.json(
          { timestamp: "t", status: 502, code: "UPSTREAM_ERROR", message: "boom" },
          { status: 502 },
        ),
      ),
    );
    renderWithSwr(<FavouritesPage />);

    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("does not flash the empty state while the board is still loading", async () => {
    server.use(
      http.get("*/api/v1/favourites", async () => {
        await delay(30);
        return HttpResponse.json({ favourites: [londonWeather()] });
      }),
    );
    renderWithSwr(<FavouritesPage />);

    expect(screen.queryByText(/haven't saved any places/i)).not.toBeInTheDocument();
    expect(await screen.findByRole("heading", { name: /London/ })).toBeInTheDocument();
  });

  it("removing a card keeps the home chips in sync", async () => {
    stubEnrichedFavourites([londonWeather()]);
    renderWithSwr(
      <>
        <FavouritesPage />
        <FavouriteChips onSelect={vi.fn()} />
      </>,
    );

    // Both the board card and the home chip show London (they read different keys, one store).
    // The chip's name is the full label, which distinguishes it from the "Remove London" button.
    await screen.findByRole("heading", { name: /London/ });
    expect(
      await screen.findByRole("button", { name: LONDON_FAVOURITE.label }),
    ).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: /remove london/i }));

    // The card goes, and the chip (a separate cache key) syncs to empty rather than drifting.
    await waitFor(() =>
      expect(screen.queryByRole("heading", { name: /London/ })).not.toBeInTheDocument(),
    );
    expect(await screen.findByText(/tap ⭐ to save/i)).toBeInTheDocument();
  });

  it("starring a place keeps the board in sync (the mirror of removal)", async () => {
    stubEnrichedFavourites([]);
    renderWithSwr(
      <>
        <FavouritesPage />
        <FavouriteStar
          location={{
            label: LONDON_FAVOURITE.label,
            latitude: LONDON_FAVOURITE.latitude,
            longitude: LONDON_FAVOURITE.longitude,
          }}
        />
      </>,
    );

    // The board starts empty; the star adds a place via the *plain* key.
    await screen.findByText(/haven't saved any places/i);
    await userEvent.click(screen.getByRole("button", { name: /add to favourites/i }));

    // The board (a separate enriched key) picks it up — proving the star invalidated it too.
    expect(
      await screen.findByRole("heading", { name: /London/ }),
    ).toBeInTheDocument();
  });
});
