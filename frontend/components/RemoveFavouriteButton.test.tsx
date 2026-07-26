import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect } from "vitest";
import { renderWithSwr } from "../test/renderWithSwr";
import { stubEnrichedFavourites } from "../test/favouritesBackend";
import { LONDON_FAVOURITE, londonWeather } from "../test/fixtures";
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
});
