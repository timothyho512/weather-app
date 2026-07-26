"use client";

import { SWRConfig } from "swr";
import { fetcher } from "@/lib/api";
import { ERROR_RETRY_COUNT, shouldRetryOnError } from "@/lib/swrConfig";

// Global SWR configuration: one fetcher (the typed BFF client) so every useSWR call keys on a
// URL string and gets typed data back, plus one place to set app-wide fetch behaviour. The
// components stay free of fetcher wiring — they just name the key (docs/FRONTEND.md §5).
export function Providers({ children }: { children: React.ReactNode }) {
  return (
    <SWRConfig
      value={{
        fetcher: (key: string) => fetcher(key),
        revalidateOnFocus: false,
        // Don't retry a 4xx (won't recover) and cap retries on transient failures, so a down
        // backend isn't hammered forever — the UI recovers via the error state and reconnect.
        shouldRetryOnError,
        errorRetryCount: ERROR_RETRY_COUNT,
      }}
    >
      {children}
    </SWRConfig>
  );
}
