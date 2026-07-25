import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { describe, it, expect, beforeEach } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { sampleForecast } from "../test/fixtures";
import { ForecastView } from "./ForecastView";
import type { SelectedLocation } from "@/lib/types";

const LONDON: SelectedLocation = {
  label: "London, England, United Kingdom",
  latitude: 51.5,
  longitude: -0.13,
};

const forecast = sampleForecast;

describe("ForecastView", () => {
  // The header's ⭐ reads the shared favourites list, so every render needs it stubbed.
  beforeEach(() => {
    server.use(http.get("*/api/v1/favourites", () => HttpResponse.json({ favourites: [] })));
  });

  it("renders the location header and current conditions once loaded", async () => {
    server.use(http.get("*/api/v1/forecast", () => HttpResponse.json(forecast())));
    renderWithSwr(<ForecastView location={LONDON} />);

    expect(
      await screen.findByRole("heading", { name: LONDON.label }),
    ).toBeInTheDocument();
    expect(screen.getByText("Overcast")).toBeInTheDocument(); // current condition (hero only)
    expect(screen.getByText("Feels like 24°")).toBeInTheDocument();
    expect(screen.getByLabelText("Hourly forecast")).toBeInTheDocument();
    expect(screen.getByLabelText("7-day forecast")).toBeInTheDocument();
  });

  it("shows an error state when the forecast fetch fails", async () => {
    server.use(
      http.get("*/api/v1/forecast", () =>
        HttpResponse.json(
          { timestamp: "t", status: 502, code: "UPSTREAM_ERROR", message: "down" },
          { status: 502 },
        ),
      ),
    );
    renderWithSwr(<ForecastView location={LONDON} />);

    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
