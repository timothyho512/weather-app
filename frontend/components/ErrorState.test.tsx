import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi } from "vitest";
import { ErrorState } from "./ErrorState";

describe("ErrorState", () => {
  it("shows the error message as an alert", () => {
    render(<ErrorState message="The weather service is currently unavailable." />);
    expect(screen.getByRole("alert")).toHaveTextContent(
      "The weather service is currently unavailable.",
    );
  });

  it("calls onRetry when the retry button is clicked", async () => {
    const onRetry = vi.fn();
    render(<ErrorState message="Something went wrong." onRetry={onRetry} />);

    await userEvent.click(screen.getByRole("button", { name: /try again/i }));

    expect(onRetry).toHaveBeenCalledOnce();
  });

  it("omits the retry button when no handler is provided", () => {
    render(<ErrorState message="Something went wrong." />);
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
