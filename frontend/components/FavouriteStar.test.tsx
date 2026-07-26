import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import useSWR from "swr";
import { describe, it, expect } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { FAVOURITES_WEATHER_KEY } from "@/lib/api";
import { FavouriteStar } from "./FavouriteStar";
import type {
  EnrichedFavouritesResponse,
  Favourite,
  FavouriteWeather,
  SelectedLocation,
} from "@/lib/types";

const LONDON: SelectedLocation = {
  label: "London, England, United Kingdom",
  latitude: 51.50853,
  longitude: -0.12574,
};

function londonFavourite(): Favourite {
  return { id: "fav-1", ...LONDON, createdAt: "2026-07-22T18:00:00Z" };
}

/** A stateful favourites backend so SWR's post-mutation revalidation sees the change. */
function stubFavourites(initial: Favourite[], opts: { postFails?: boolean } = {}) {
  let store = [...initial];
  server.use(
    http.get("*/api/v1/favourites", () => HttpResponse.json({ favourites: store })),
    http.post("*/api/v1/favourites", async ({ request }) => {
      if (opts.postFails) {
        return HttpResponse.json(
          { timestamp: "t", status: 500, code: "INTERNAL_ERROR", message: "boom" },
          { status: 500 },
        );
      }
      const body = (await request.json()) as Omit<Favourite, "id" | "createdAt">;
      const created: Favourite = { id: "fav-new", createdAt: "2026-07-22T18:00:00Z", ...body };
      store = [...store, created];
      return HttpResponse.json(created, { status: 201 });
    }),
    http.delete("*/api/v1/favourites/:id", ({ params }) => {
      store = store.filter((f) => f.id !== params.id);
      return new HttpResponse(null, { status: 204 });
    }),
  );
  return { count: () => store.length };
}

describe("FavouriteStar", () => {
  it("adds the location as a favourite and reflects it as pressed", async () => {
    const backend = stubFavourites([]);
    renderWithSwr(<FavouriteStar location={LONDON} />);

    const star = await screen.findByRole("button", { name: /add to favourites/i });
    await userEvent.click(star);

    await waitFor(() =>
      expect(screen.getByRole("button")).toHaveAttribute("aria-pressed", "true"),
    );
    expect(backend.count()).toBe(1);
  });

  it("removes an already-favourited location", async () => {
    const backend = stubFavourites([londonFavourite()]);
    renderWithSwr(<FavouriteStar location={LONDON} />);

    const star = await screen.findByRole("button", { name: /remove from favourites/i });
    await userEvent.click(star);

    await waitFor(() =>
      expect(screen.getByRole("button")).toHaveAttribute("aria-pressed", "false"),
    );
    expect(backend.count()).toBe(0);
  });

  it("rolls back to not-favourited when the add fails", async () => {
    const backend = stubFavourites([], { postFails: true });
    renderWithSwr(<FavouriteStar location={LONDON} />);

    const star = await screen.findByRole("button", { name: /add to favourites/i });
    await userEvent.click(star);

    // Optimistically pressed, then rolled back after the POST rejects.
    await waitFor(() =>
      expect(screen.getByRole("button")).toHaveAttribute("aria-pressed", "false"),
    );
    expect(backend.count()).toBe(0);
  });

  it("updates the board's weather-key cache immediately, without waiting on a refetch", async () => {
    // The ⭐ removes on the plain key; the board reads the weather key. Freeze the weather-key GET at
    // the pre-removal list to stand in for "the refetch hasn't landed yet" — so the only way the
    // board's reader can drop London is a synchronous cross-key cache write (no stale flash when the
    // user navigates to the board).
    let plainStore: Favourite[] = [londonFavourite()];
    const frozenWeather: FavouriteWeather = {
      ...londonFavourite(),
      status: "OK",
      current: {
        time: "2026-07-22T19:00",
        temperature: 20,
        apparentTemperature: 19,
        humidity: 50,
        weatherCode: 0,
        windSpeed: 10,
        precipitation: 0,
      },
      alerts: [],
    };
    server.use(
      http.get("*/api/v1/favourites", ({ request }) => {
        const expand = new URL(request.url).searchParams.get("expand");
        if (expand === "weather") {
          return HttpResponse.json({ favourites: [frozenWeather] }); // frozen-stale weather key
        }
        return HttpResponse.json({ favourites: plainStore });
      }),
      http.delete("*/api/v1/favourites/:id", ({ params }) => {
        plainStore = plainStore.filter((f) => f.id !== params.id);
        return new HttpResponse(null, { status: 204 });
      }),
    );

    renderWithSwr(
      <>
        <FavouriteStar location={LONDON} />
        <WeatherKeyProbe />
      </>,
    );

    await screen.findByRole("button", { name: /remove from favourites/i });
    await screen.findByText(LONDON.label);

    await userEvent.click(screen.getByRole("button", { name: /remove from favourites/i }));

    await waitFor(() => expect(screen.queryByText(LONDON.label)).not.toBeInTheDocument());
  });
});

// Observes the weather-enriched favourites key so a test can assert the cross-key cache write landed.
function WeatherKeyProbe() {
  const { data } = useSWR<EnrichedFavouritesResponse>(FAVOURITES_WEATHER_KEY);
  return (
    <ul>
      {(data?.favourites ?? []).map((f) => (
        <li key={f.id}>{f.label}</li>
      ))}
    </ul>
  );
}
