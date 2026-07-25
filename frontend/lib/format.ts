// Display formatters for weather values. Kept pure and framework-free so they're unit-tested
// directly and reused across the hero, hourly, daily, and card views.

const SHORT_WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

/** Whole degrees with a degree sign, e.g. 25.8 → "26°". (`-0` is normalised to "0°".) */
export function formatTemperature(celsius: number): string {
  const rounded = Math.round(celsius);
  return `${rounded === 0 ? 0 : rounded}°`;
}

/**
 * The HH:mm of an offset-naive local timestamp ("2026-07-22T19:00"). Read straight off the
 * string rather than via `Date`, so the viewer's timezone can never shift the location's local
 * time (docs/API.md: times are local to the queried place).
 */
export function formatHour(localTime: string): string {
  return localTime.slice(11, 16);
}

/**
 * Short weekday for a "YYYY-MM-DD" date. Built from a *local* Date (year, month, day) so it
 * names the same day regardless of the viewer's timezone — `new Date("2026-07-22")` would parse
 * as UTC midnight and can roll back a day in western zones.
 */
export function formatDay(date: string): string {
  const [year, month, day] = date.split("-").map(Number);
  return SHORT_WEEKDAYS[new Date(year, month - 1, day).getDay()];
}

/** A percentage, or an em dash when the probability is genuinely unknown (null). */
export function formatProbability(probability: number | null): string {
  return probability === null ? "—" : `${probability}%`;
}
