import "@testing-library/jest-dom/vitest";
import { afterAll, afterEach, beforeAll } from "vitest";
import { server } from "./test/msw/server";

// MSW intercepts fetch at the network boundary for the whole suite. onUnhandledRequest:
// "error" makes a request to an unmocked URL fail loudly rather than hit the real network.
beforeAll(() => server.listen({ onUnhandledRequest: "error" }));
afterEach(() => server.resetHandlers());
afterAll(() => server.close());
