import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import useSWR from "swr";
import { describe, it, expect } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { stubEnrichedFavourites } from "../test/favouritesBackend";
import { LONDON_FAVOURITE, londonWeather } from "../test/fixtures";
import { FAVOURITES_KEY } from "@/lib/api";
import type { FavouritesResponse } from "@/lib/types";
import { RemoveFavouriteButton } from "./RemoveFavouriteButton";

describe("RemoveFavouriteButton", () => {
  it("removes the favourite, firing DELETE against the backend", async () => {
    const backend = stubEnrichedFavourites([londonWeather()]);
    renderWithSwr(<RemoveFavouriteButton id={LONDON_FAVOURITE.id} label="London" />);

    await userEvent.click(screen.getByRole("button", { name: /remove london/i }));

    await waitFor(() => expect(backend.count()).toBe(0));
    expect(backend.deleteCalls()).toBe(1);
  });

  it("keeps the favourite when the delete fails", async () => {
    const backend = stubEnrichedFavourites([londonWeather()], { deleteFails: true });
    renderWithSwr(<RemoveFavouriteButton id={LONDON_FAVOURITE.id} label="London" />);

    await userEvent.click(screen.getByRole("button", { name: /remove london/i }));

    // It attempted the delete, the server rejected, and nothing was removed.
    await waitFor(() => expect(backend.deleteCalls()).toBe(1));
    expect(backend.count()).toBe(1);
  });

  it("updates the plain-key cache immediately, without waiting on a refetch", async () => {
    // The board removes on the weather key; the ⭐/chips read the plain key. Freeze the plain-key
    // GET at the pre-removal list to stand in for "the refetch hasn't landed yet" — so the only way
    // the plain-key reader can drop London is a synchronous cross-key cache write (no stale flash
    // when the user navigates to a page that reads the plain key).
    server.use(
      http.get("*/api/v1/favourites", ({ request }) => {
        const expand = new URL(request.url).searchParams.get("expand");
        if (expand === "weather") {
          return HttpResponse.json({ favourites: [] }); // board's own key after DELETE
        }
        return HttpResponse.json({ favourites: [LONDON_FAVOURITE] }); // frozen-stale plain key
      }),
      http.delete("*/api/v1/favourites/:id", () => new HttpResponse(null, { status: 204 })),
    );

    renderWithSwr(
      <>
        <RemoveFavouriteButton id={LONDON_FAVOURITE.id} label="London" />
        <PlainKeyProbe />
      </>,
    );

    await screen.findByText(LONDON_FAVOURITE.label);

    await userEvent.click(screen.getByRole("button", { name: /remove london/i }));

    await waitFor(() =>
      expect(screen.queryByText(LONDON_FAVOURITE.label)).not.toBeInTheDocument(),
    );
  });
});

// Observes the plain favourites key so a test can assert the cross-key cache write landed.
function PlainKeyProbe() {
  const { data } = useSWR<FavouritesResponse>(FAVOURITES_KEY);
  return (
    <ul>
      {(data?.favourites ?? []).map((f) => (
        <li key={f.id}>{f.label}</li>
      ))}
    </ul>
  );
}
