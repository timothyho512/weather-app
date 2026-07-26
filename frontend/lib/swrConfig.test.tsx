import type { ReactNode } from "react";
import { render, screen, waitFor } from "@testing-library/react";
import useSWR, { SWRConfig } from "swr";
import { http, HttpResponse } from "msw";
import { describe, it, expect } from "vitest";
import { server } from "../test/msw/server";
import { ApiClientError, fetcher } from "./api";
import { ERROR_RETRY_COUNT, shouldRetryOnError } from "./swrConfig";

describe("shouldRetryOnError", () => {
  it("does not retry a 4xx client error — it can't succeed on a repeat", () => {
    expect(shouldRetryOnError(new ApiClientError(400, "VALIDATION_ERROR", "bad"))).toBe(false);
    expect(shouldRetryOnError(new ApiClientError(404, "NOT_FOUND", "nope"))).toBe(false);
  });

  it("retries a 5xx / upstream error so the UI recovers when the backend returns", () => {
    expect(shouldRetryOnError(new ApiClientError(502, "UPSTREAM_ERROR", "down"))).toBe(true);
    expect(shouldRetryOnError(new ApiClientError(500, "INTERNAL_ERROR", "boom"))).toBe(true);
  });

  it("retries a network/unknown error thrown before any status is known", () => {
    expect(shouldRetryOnError(new TypeError("fetch failed"))).toBe(true);
  });
});

// A minimal fetcher of one key, so a test can count how many times the endpoint is hit.
function Probe() {
  const { error } = useSWR("/api/v1/favourites");
  return <span>{error ? "error" : "loading"}</span>;
}

function retryWrapper({ children }: { children: ReactNode }) {
  return (
    <SWRConfig
      value={{
        provider: () => new Map(),
        dedupingInterval: 0,
        errorRetryInterval: 5, // tiny so the capped retries flush fast in-test (prod keeps the default)
        fetcher: (key: string) => fetcher(key),
        shouldRetryOnError,
        errorRetryCount: ERROR_RETRY_COUNT,
      }}
    >
      {children}
    </SWRConfig>
  );
}

function stubStatus(status: number, code: string) {
  let calls = 0;
  server.use(
    http.get("*/api/v1/favourites", () => {
      calls += 1;
      return HttpResponse.json({ timestamp: "t", status, code, message: "x" }, { status });
    }),
  );
  return { calls: () => calls };
}

describe("SWR retry policy (wired)", () => {
  it("fires exactly one request for a 4xx — no retry loop", async () => {
    const backend = stubStatus(400, "VALIDATION_ERROR");
    render(<Probe />, { wrapper: retryWrapper });

    await screen.findByText("error");
    // No retry is scheduled; give any stray timer a chance and confirm it stayed at one.
    await new Promise((resolve) => setTimeout(resolve, 60));
    expect(backend.calls()).toBe(1);
  });

  it("retries a 5xx but stops at the cap — bounded, not the infinite loop", async () => {
    const backend = stubStatus(502, "UPSTREAM_ERROR");
    render(<Probe />, { wrapper: retryWrapper });

    await waitFor(() => expect(backend.calls()).toBe(1 + ERROR_RETRY_COUNT), { timeout: 2000 });
    // Wait past when a further retry would have fired — it must remain capped.
    await new Promise((resolve) => setTimeout(resolve, 150));
    expect(backend.calls()).toBe(1 + ERROR_RETRY_COUNT);
  });
});
