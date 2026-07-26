import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { describe, it, expect, beforeEach } from "vitest";
import { server } from "../test/msw/server";
import { renderWithSwr } from "../test/renderWithSwr";
import { HEAT_ALERT, LONDON_FAVOURITE, londonWeather } from "../test/fixtures";
import { FavouriteCard } from "./FavouriteCard";

describe("FavouriteCard", () => {
  beforeEach(() => {
    // The nested remove button reads the favourites key on mount; keep MSW from erroring.
    server.use(
      http.get("*/api/v1/favourites", () => HttpResponse.json({ favourites: [] })),
    );
  });

  it("shows the place, its current temperature and condition", () => {
    renderWithSwr(<FavouriteCard favourite={londonWeather()} />);

    expect(screen.getByRole("heading", { name: LONDON_FAVOURITE.label })).toBeInTheDocument();
    expect(screen.getByText("26°")).toBeInTheDocument();
    expect(screen.getByText("Overcast")).toBeInTheDocument();
  });

  it("links through to the forecast on / carrying the coordinates", () => {
    renderWithSwr(<FavouriteCard favourite={londonWeather()} />);

    const href = screen.getByRole("link", { name: /London/ }).getAttribute("href") ?? "";
    expect(href).toContain("latitude=51.50853");
    expect(href).toContain("longitude=-0.12574");
  });

  it("marks the card weather unavailable when the weather failed", () => {
    renderWithSwr(
      <FavouriteCard favourite={londonWeather({ status: "UNAVAILABLE", current: null })} />,
    );

    expect(screen.getByText(/weather unavailable/i)).toBeInTheDocument();
    expect(screen.queryByText("26°")).not.toBeInTheDocument();
  });

  it("renders an alert badge for each alert", () => {
    renderWithSwr(<FavouriteCard favourite={londonWeather({ alerts: [HEAT_ALERT] })} />);

    expect(screen.getByRole("img", { name: /heat warning/i })).toBeInTheDocument();
  });
});
