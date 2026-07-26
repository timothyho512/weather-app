import { renderHook, waitFor } from "@testing-library/react";
import { SWRConfig } from "swr";
import { http, HttpResponse } from "msw";
import { describe, it, expect, vi } from "vitest";
import type { ReactNode } from "react";
import { server } from "../test/msw/server";
import { LONDON } from "../test/fixtures";
import { fetcher } from "./api";
import { useLocationSuggestions } from "./useLocationSuggestions";

function wrapper({ children }: { children: ReactNode }) {
  return (
    <SWRConfig value={{ provider: () => new Map(), dedupingInterval: 0, fetcher: (k: string) => fetcher(k) }}>
      {children}
    </SWRConfig>
  );
}

describe("useLocationSuggestions", () => {
  it("fetches and returns suggestions for a query at or above the minimum length", async () => {
    server.use(
      http.get("*/api/v1/locations", () => HttpResponse.json({ results: [LONDON] })),
    );

    const { result } = renderHook(() => useLocationSuggestions("lon"), { wrapper });

    await waitFor(() => expect(result.current.suggestions).toEqual([LONDON]));
    expect(result.current.active).toBe(true);
  });

  it("trims the query before keying/fetching, so whitespace variants share one entry", async () => {
    let sentQuery: string | null = null;
    server.use(
      http.get("*/api/v1/locations", ({ request }) => {
        sentQuery = new URL(request.url).searchParams.get("query");
        return HttpResponse.json({ results: [LONDON] });
      }),
    );

    const { result } = renderHook(() => useLocationSuggestions("  lon  "), { wrapper });

    await waitFor(() => expect(result.current.suggestions).toEqual([LONDON]));
    expect(sentQuery).toBe("lon");
  });

  it("fetches a wide set (limit 100) so low-ranked matches can be revealed client-side", async () => {
    let sentLimit: string | null = null;
    server.use(
      http.get("*/api/v1/locations", ({ request }) => {
        sentLimit = new URL(request.url).searchParams.get("limit");
        return HttpResponse.json({ results: [LONDON] });
      }),
    );

    const { result } = renderHook(() => useLocationSuggestions("lon"), { wrapper });

    await waitFor(() => expect(result.current.suggestions).toEqual([LONDON]));
    expect(sentLimit).toBe("100");
  });

  it("does not fetch for a query below the minimum length", async () => {
    // No handler registered: onUnhandledRequest "error" would fail the test if it fetched.
    const onError = vi.fn();
    server.events.on("request:start", onError);

    const { result } = renderHook(() => useLocationSuggestions("l"), { wrapper });

    expect(result.current.active).toBe(false);
    expect(result.current.suggestions).toEqual([]);
    expect(onError).not.toHaveBeenCalled();
    server.events.removeListener("request:start", onError);
  });
});
