import { renderHook } from "@testing-library/react";
import { act } from "react";
import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import { useDebounce } from "./useDebounce";

describe("useDebounce", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("returns the initial value immediately", () => {
    const { result } = renderHook(() => useDebounce("lon", 250));
    expect(result.current).toBe("lon");
  });

  it("holds the previous value until the delay elapses", () => {
    const { result, rerender } = renderHook(({ value }) => useDebounce(value, 250), {
      initialProps: { value: "lon" },
    });

    rerender({ value: "lond" });
    expect(result.current).toBe("lon"); // not yet

    act(() => vi.advanceTimersByTime(250));
    expect(result.current).toBe("lond");
  });

  it("resets the timer on rapid changes, emitting only the last value", () => {
    const { result, rerender } = renderHook(({ value }) => useDebounce(value, 250), {
      initialProps: { value: "l" },
    });

    rerender({ value: "lo" });
    act(() => vi.advanceTimersByTime(200)); // < delay
    rerender({ value: "lon" });
    act(() => vi.advanceTimersByTime(200)); // still < delay since last change
    expect(result.current).toBe("l"); // nothing emitted yet

    act(() => vi.advanceTimersByTime(50)); // now 250 since last change
    expect(result.current).toBe("lon");
  });
});
