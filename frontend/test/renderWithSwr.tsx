import type { ReactElement, ReactNode } from "react";
import { render } from "@testing-library/react";
import { SWRConfig } from "swr";
import { fetcher } from "@/lib/api";

// Renders a component inside a fresh SWR cache so each test is isolated (no entry leaks between
// tests) and dedup is off (a mutation's revalidation isn't swallowed). Uses the real fetcher, so
// requests go through lib/api and are intercepted by MSW — the true network boundary.
function Wrapper({ children }: { children: ReactNode }) {
  return (
    <SWRConfig
      value={{
        provider: () => new Map(),
        dedupingInterval: 0,
        fetcher: (key: string) => fetcher(key),
      }}
    >
      {children}
    </SWRConfig>
  );
}

export function renderWithSwr(ui: ReactElement) {
  return render(ui, { wrapper: Wrapper });
}
