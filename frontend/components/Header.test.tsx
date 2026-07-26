import { render, screen } from "@testing-library/react";
import { describe, it, expect } from "vitest";
import { vi } from "vitest";
import { Header } from "./Header";

// Stand in for Next's router-backed hook: the header marks whichever link matches the current
// route, so the test controls the path directly rather than mounting a real router.
const nav = vi.hoisted(() => ({ pathname: "/" }));
vi.mock("next/navigation", () => ({ usePathname: () => nav.pathname }));

describe("Header", () => {
  it("marks the Search link as the current page on /", () => {
    nav.pathname = "/";
    render(<Header />);

    expect(screen.getByRole("link", { name: "Search" })).toHaveAttribute(
      "aria-current",
      "page",
    );
    expect(screen.getByRole("link", { name: "Favourites" })).not.toHaveAttribute(
      "aria-current",
    );
  });

  it("marks the Favourites link as the current page on /favourites", () => {
    nav.pathname = "/favourites";
    render(<Header />);

    expect(screen.getByRole("link", { name: "Favourites" })).toHaveAttribute(
      "aria-current",
      "page",
    );
    expect(screen.getByRole("link", { name: "Search" })).not.toHaveAttribute(
      "aria-current",
    );
  });
});
