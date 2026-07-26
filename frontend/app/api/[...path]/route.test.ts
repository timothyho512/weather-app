import { describe, it, expect, beforeAll, afterEach } from "vitest";
import { gzipSync } from "node:zlib";
import { http, HttpResponse, delay } from "msw";
import { server } from "../../../test/msw/server";
import { GET, POST, DELETE } from "./route";

const BACKEND = "http://backend.test";

beforeAll(() => {
  process.env.BACKEND_URL = BACKEND;
});

afterEach(() => {
  delete process.env.PROXY_TIMEOUT_MS;
});

function frontendRequest(path: string, init?: RequestInit): Request {
  return new Request(`http://localhost:3000${path}`, init);
}

describe("BFF proxy", () => {
  it("forwards the path and query string to the backend and returns its body and status", async () => {
    let seen: URL | undefined;
    server.use(
      http.get(`${BACKEND}/api/v1/forecast`, ({ request }) => {
        seen = new URL(request.url);
        return HttpResponse.json({ location: { timezone: "Europe/London" } });
      }),
    );

    const response = await GET(
      frontendRequest("/api/v1/forecast?latitude=51.5&longitude=-0.13"),
    );

    expect(seen?.pathname).toBe("/api/v1/forecast");
    expect(seen?.searchParams.get("latitude")).toBe("51.5");
    expect(seen?.searchParams.get("longitude")).toBe("-0.13");
    expect(response.status).toBe(200);
    await expect(response.json()).resolves.toEqual({
      location: { timezone: "Europe/London" },
    });
  });

  it("forwards a POST body and content-type, preserving the 201 and Location header", async () => {
    let received: unknown;
    server.use(
      http.post(`${BACKEND}/api/v1/favourites`, async ({ request }) => {
        received = await request.json();
        return HttpResponse.json(
          { id: "abc" },
          { status: 201, headers: { Location: "/api/v1/favourites/abc" } },
        );
      }),
    );

    const response = await POST(
      frontendRequest("/api/v1/favourites", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ label: "London", latitude: 51.5, longitude: -0.13 }),
      }),
    );

    expect(received).toEqual({ label: "London", latitude: 51.5, longitude: -0.13 });
    expect(response.status).toBe(201);
    expect(response.headers.get("Location")).toBe("/api/v1/favourites/abc");
  });

  it("passes a 204 No Content through unchanged", async () => {
    server.use(
      http.delete(`${BACKEND}/api/v1/favourites/:id`, () => new HttpResponse(null, { status: 204 })),
    );

    const response = await DELETE(
      frontendRequest("/api/v1/favourites/abc", { method: "DELETE" }),
    );

    expect(response.status).toBe(204);
  });

  it("strips transfer-framing and hop-by-hop headers from the upstream response", async () => {
    // undici transparently decodes a gzipped upstream body but leaves content-encoding/-length
    // describing the *pre-decode* bytes. Relaying them makes the browser double-decode
    // (ERR_CONTENT_DECODING_FAILED) over a wrong length; hop-by-hop headers describe one hop only.
    const gz = gzipSync(Buffer.from(JSON.stringify({ location: { timezone: "Europe/London" } })));
    server.use(
      http.get(`${BACKEND}/api/v1/forecast`, () =>
        new HttpResponse(gz, {
          headers: {
            "content-type": "application/json",
            "content-encoding": "gzip",
            "content-length": String(gz.length),
            connection: "keep-alive",
          },
        }),
      ),
    );

    const response = await GET(
      frontendRequest("/api/v1/forecast?latitude=51.5&longitude=-0.13"),
    );

    expect(response.status).toBe(200);
    expect(response.headers.get("content-encoding")).toBeNull();
    expect(response.headers.get("content-length")).toBeNull();
    expect(response.headers.get("connection")).toBeNull();
    // Resource headers (not transfer framing) are preserved.
    expect(response.headers.get("content-type")).toMatch(/application\/json/);
  });

  it("passes an upstream error status and ApiError body through unchanged", async () => {
    server.use(
      http.get(`${BACKEND}/api/v1/forecast`, () =>
        HttpResponse.json(
          {
            timestamp: "2026-07-22T19:30:00Z",
            status: 502,
            code: "UPSTREAM_ERROR",
            message: "The weather provider is currently unavailable.",
          },
          { status: 502 },
        ),
      ),
    );

    const response = await GET(
      frontendRequest("/api/v1/forecast?latitude=51.5&longitude=-0.13"),
    );

    expect(response.status).toBe(502);
    await expect(response.json()).resolves.toMatchObject({ code: "UPSTREAM_ERROR" });
  });

  it("returns 504 UPSTREAM_TIMEOUT when the backend does not respond within the budget", async () => {
    // A 5ms budget always fires before the mocked backend's long delay, so the abort — not
    // the response — wins the race deterministically.
    process.env.PROXY_TIMEOUT_MS = "5";
    server.use(
      http.get(`${BACKEND}/api/v1/forecast`, async () => {
        await delay(1000);
        return HttpResponse.json({});
      }),
    );

    const response = await GET(
      frontendRequest("/api/v1/forecast?latitude=51.5&longitude=-0.13"),
    );

    expect(response.status).toBe(504);
    await expect(response.json()).resolves.toMatchObject({ code: "UPSTREAM_TIMEOUT" });
  });

  it("returns a clean 502 ApiError when the backend is unreachable, leaking nothing", async () => {
    server.use(
      http.get(`${BACKEND}/api/v1/forecast`, () => HttpResponse.error()),
    );

    const response = await GET(
      frontendRequest("/api/v1/forecast?latitude=51.5&longitude=-0.13"),
    );

    expect(response.status).toBe(502);
    const body = await response.json();
    expect(body.code).toBe("UPSTREAM_ERROR");
    expect(body.message).not.toMatch(/backend\.test|fetch|ECONN/i);
  });
});
