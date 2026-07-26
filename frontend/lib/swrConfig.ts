import { ApiClientError } from "./api";

// How many times to retry a failed fetch before giving up. SWR's default is unbounded, which hammers
// a hard-down backend forever; a small cap backs off and stops, and the UI still recovers via the
// error state's "Try again" and revalidateOnReconnect (docs/FRONTEND.md §5).
export const ERROR_RETRY_COUNT = 3;

/**
 * Retry only failures a repeat could actually fix. A 4xx (bad request, not-found) is deterministic —
 * retrying it is pure noise — so we don't. A 5xx/upstream failure or a network error is transient, so
 * we retry (bounded by {@link ERROR_RETRY_COUNT}) and the view self-heals when the backend returns.
 */
export function shouldRetryOnError(error: unknown): boolean {
  if (error instanceof ApiClientError) {
    return error.status >= 500;
  }
  return true; // network/parse failure before any status — transient, worth retrying
}
