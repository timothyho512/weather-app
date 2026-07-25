import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { AlertBadge } from "./AlertBadge";
import type { Alert } from "@/lib/types";

function alert(overrides: Partial<Alert> = {}): Alert {
  return {
    type: "HEAT",
    severity: "WARNING",
    date: "2026-07-24",
    message: "High temperature expected: up to 34°C on Thu.",
    ...overrides,
  };
}

describe("AlertBadge", () => {
  it("shows the human-readable label for the alert type", () => {
    render(<AlertBadge alert={alert({ type: "HIGH_WIND" })} />);
    expect(screen.getByText("High wind")).toBeInTheDocument();
  });

  it("exposes the full alert message and severity in the accessible name", () => {
    render(<AlertBadge alert={alert({ type: "HEAT", severity: "WARNING" })} />);
    const badge = screen.getByRole("img");
    expect(badge).toHaveAccessibleName(/warning/i);
    expect(badge).toHaveAccessibleName(/up to 34°C/);
  });

  it("styles a WATCH differently from a WARNING", () => {
    const { container: watch } = render(<AlertBadge alert={alert({ severity: "WATCH" })} />);
    const { container: warning } = render(<AlertBadge alert={alert({ severity: "WARNING" })} />);
    expect(watch.firstElementChild?.className).not.toBe(
      warning.firstElementChild?.className,
    );
  });

  it("gives different alert types distinct colours", () => {
    const { container: heat } = render(<AlertBadge alert={alert({ type: "HEAT" })} />);
    const { container: frost } = render(<AlertBadge alert={alert({ type: "FROST" })} />);
    expect(heat.firstElementChild?.className).not.toBe(
      frost.firstElementChild?.className,
    );
  });
});
