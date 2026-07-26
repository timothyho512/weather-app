// The BFF (docs/FRONTEND.md §1): a thin catch-all that forwards every /api/v1/* request
// the browser makes to the Spring backend, server-to-server. Because the browser only ever
// talks to this same-origin proxy, there is no CORS, and Spring never faces the browser.
// The proxy is deliberately dumb: it preserves method, path, query, and body, and passes the
// backend's status and body straight back. It adds only what a raw relay can't:
//   - a fixed upstream host (BACKEND_URL), never taken from the request;
//   - a request timeout, so a hung backend fails fast rather than hanging the user;
//   - a firewall that maps a dead/slow backend to the contract's ApiError, leaking nothing.

import type { ApiError } from "@/lib/types";

const DEFAULT_BACKEND_URL = "http://localhost:8080";
const DEFAULT_TIMEOUT_MS = 10_000;

// Hop-by-hop headers are meaningful only for a single transport hop and must not be relayed
// to the next one (RFC 9110 §7.6.1). Most runtimes manage these, but stripping them keeps the
// proxy correct across environments rather than trusting each host to do it.
const HOP_BY_HOP_HEADERS = [
  "host",
  "connection",
  "keep-alive",
  "proxy-authenticate",
  "proxy-authorization",
  "te",
  "trailer",
  "transfer-encoding",
  "upgrade",
];

// On the response we drop the hop-by-hop set for the same reason, plus the transfer-framing pair:
// undici transparently decodes the upstream body but leaves content-encoding/content-length
// describing the *pre-decode* bytes. We re-frame the (already-decoded) body on the way out, so
// relaying that stale framing would make the browser double-decode a wrong-length body
// (ERR_CONTENT_DECODING_FAILED). Resource headers (content-type, Location, …) are untouched.
const RESPONSE_STRIP_HEADERS = [...HOP_BY_HOP_HEADERS, "content-encoding", "content-length"];

/** Read at request time (not module load) so tests and serverless runtimes can set it. */
function backendUrl(): string {
  return process.env.BACKEND_URL ?? DEFAULT_BACKEND_URL;
}

function timeoutMs(): number {
  const configured = Number(process.env.PROXY_TIMEOUT_MS);
  return Number.isFinite(configured) && configured > 0 ? configured : DEFAULT_TIMEOUT_MS;
}

function apiErrorResponse(status: number, code: string, message: string): Response {
  const body: ApiError = { timestamp: new Date().toISOString(), status, code, message };
  return Response.json(body, { status });
}

/** Copy the client's headers minus the hop-by-hop set (notably Host, which names our origin). */
function forwardHeaders(request: Request): Headers {
  const headers = new Headers(request.headers);
  for (const name of HOP_BY_HOP_HEADERS) {
    headers.delete(name);
  }
  return headers;
}

/** Copy the upstream headers minus transfer framing and hop-by-hop (see RESPONSE_STRIP_HEADERS). */
function responseHeaders(upstream: Response): Headers {
  const headers = new Headers(upstream.headers);
  for (const name of RESPONSE_STRIP_HEADERS) {
    headers.delete(name);
  }
  return headers;
}

async function proxy(request: Request): Promise<Response> {
  const incoming = new URL(request.url);
  // The backend's path equals the frontend's (API.md: "the proxy preserves the path"), so the
  // raw pathname+query is forwarded verbatim — faithful, and no prefix to hard-code.
  const target = new URL(incoming.pathname + incoming.search, backendUrl());

  // GET/HEAD carry no body. For the rest, buffer the body (arrayBuffer, not a stream) so the
  // outgoing fetch doesn't require the half-duplex streaming option.
  const hasBody = request.method !== "GET" && request.method !== "HEAD";

  let upstream: Response;
  try {
    upstream = await fetch(target, {
      method: request.method,
      headers: forwardHeaders(request),
      body: hasBody ? await request.arrayBuffer() : undefined,
      redirect: "manual",
      signal: AbortSignal.timeout(timeoutMs()),
    });
  } catch (error) {
    // No backend response to relay. A timeout maps to the contract's 504 (the same code the
    // backend uses for a slow Open-Meteo); any other transport failure is a 502. Neither
    // exposes the underlying cause.
    if (error instanceof Error && error.name === "TimeoutError") {
      return apiErrorResponse(504, "UPSTREAM_TIMEOUT", "The weather service did not respond in time.");
    }
    return apiErrorResponse(502, "UPSTREAM_ERROR", "The weather service is currently unavailable.");
  }

  // Stream the backend's response straight back — status, body, and resource headers (e.g. Location
  // on a 201) preserved; only transfer-framing and hop-by-hop headers are dropped (they describe the
  // hop we just terminated, not the body we forward). The contract is identical whether Spring is
  // hit here or directly.
  return new Response(upstream.body, {
    status: upstream.status,
    statusText: upstream.statusText,
    headers: responseHeaders(upstream),
  });
}

export const GET = proxy;
export const POST = proxy;
export const DELETE = proxy;
