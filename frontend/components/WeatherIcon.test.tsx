import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { WeatherIcon } from "./WeatherIcon";

describe("WeatherIcon", () => {
  it("renders an accessible icon labelled with the weather description", () => {
    render(<WeatherIcon code={0} />);
    expect(screen.getByRole("img", { name: "Clear sky" })).toBeInTheDocument();
  });

  it("labels an unknown code with the neutral fallback", () => {
    render(<WeatherIcon code={1234} />);
    expect(screen.getByRole("img", { name: "Unknown" })).toBeInTheDocument();
  });
});
