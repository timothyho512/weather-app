import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

// jsdom + React Testing Library for component behaviour; MSW mocks the API at the
// network boundary (see test/msw). Matches the backend rule: test behaviour, mock
// the real boundary — never internal implementation. The "@/*" import alias is
// resolved natively from tsconfig.json (resolve.tsconfigPaths).
export default defineConfig({
  plugins: [react()],
  resolve: {
    tsconfigPaths: true,
  },
  test: {
    environment: "jsdom",
    // A concrete origin so client fetches resolve to absolute URLs MSW can match.
    environmentOptions: { jsdom: { url: "http://localhost:3000" } },
    globals: true,
    setupFiles: ["./vitest.setup.ts"],
    css: true,
  },
});
