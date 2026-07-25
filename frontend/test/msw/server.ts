import { setupServer } from "msw/node";

// A single MSW server shared across the suite. Tests register per-case handlers with
// server.use(...); the setup file resets them between tests so cases stay isolated.
export const server = setupServer();
