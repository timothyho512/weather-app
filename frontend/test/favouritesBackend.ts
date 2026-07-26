import { http, HttpResponse } from "msw";
import { server } from "./msw/server";
import type { FavouriteWeather } from "@/lib/types";

/**
 * A stateful favourites backend that serves the plain list *and* the `?expand=weather` view from
 * one store, plus DELETE. Because both keys read the same store, a removal is reflected on every
 * key that reads it — which is exactly what lets a test prove the board and the ⭐/chips stay in
 * sync (the real backend behaves this way too).
 */
export function stubEnrichedFavourites(
  initial: FavouriteWeather[],
  opts: { deleteFails?: boolean } = {},
) {
  let store = [...initial];
  let deleteCalls = 0;

  server.use(
    http.get("*/api/v1/favourites", ({ request }) => {
      const expand = new URL(request.url).searchParams.get("expand");
      if (expand === "weather") {
        return HttpResponse.json({ favourites: store });
      }
      // The plain list drops the weather-only fields, mirroring GET /favourites.
      const plain = store.map((f) => ({
        id: f.id,
        label: f.label,
        latitude: f.latitude,
        longitude: f.longitude,
        createdAt: f.createdAt,
      }));
      return HttpResponse.json({ favourites: plain });
    }),
    http.post("*/api/v1/favourites", async ({ request }) => {
      const body = (await request.json()) as {
        label: string;
        latitude: number;
        longitude: number;
      };
      const created = {
        id: `fav-${store.length + 1}`,
        ...body,
        createdAt: "2026-07-22T18:00:00Z",
      };
      // The enriched store gains the place with a default healthy current, so the board can render
      // it after the star's cross-key invalidation triggers a refetch.
      store = [
        ...store,
        {
          ...created,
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
        },
      ];
      return HttpResponse.json(created, { status: 201 });
    }),
    http.delete("*/api/v1/favourites/:id", ({ params }) => {
      deleteCalls += 1;
      if (opts.deleteFails) {
        return HttpResponse.json(
          { timestamp: "t", status: 500, code: "INTERNAL_ERROR", message: "boom" },
          { status: 500 },
        );
      }
      store = store.filter((f) => f.id !== params.id);
      return new HttpResponse(null, { status: 204 });
    }),
  );

  return { count: () => store.length, deleteCalls: () => deleteCalls };
}
