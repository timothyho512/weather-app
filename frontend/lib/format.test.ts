import { describe, it, expect } from "vitest";
import { formatTemperature, formatHour, formatDay, formatProbability } from "./format";

describe("formatTemperature", () => {
  it("rounds to a whole degree with a degree sign", () => {
    expect(formatTemperature(25.8)).toBe("26°");
    expect(formatTemperature(-0.4)).toBe("0°");
  });
});

describe("formatHour", () => {
  it("shows the local hour and minute from an offset-naive timestamp", () => {
    // The backend passes Open-Meteo's local, offset-naive time through unchanged; we must not
    // shift it by the viewer's timezone.
    expect(formatHour("2026-07-22T19:00")).toBe("19:00");
    expect(formatHour("2026-07-22T06:00")).toBe("06:00");
  });
});

describe("formatDay", () => {
  it("renders the short weekday for a date, independent of the viewer's timezone", () => {
    expect(formatDay("2026-07-22")).toBe("Wed");
    expect(formatDay("2026-07-24")).toBe("Fri");
  });
});

describe("formatProbability", () => {
  it("shows a percentage, and an em dash when the value is unknown", () => {
    expect(formatProbability(40)).toBe("40%");
    expect(formatProbability(0)).toBe("0%");
    expect(formatProbability(null)).toBe("—");
  });
});
