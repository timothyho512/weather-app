import { describe, it, expect } from "vitest";
import { describeWeatherCode } from "./weatherCodes";

describe("describeWeatherCode", () => {
  it("maps clear sky (0) to a labelled icon", () => {
    const { label, Icon } = describeWeatherCode(0);
    expect(label).toBe("Clear sky");
    expect(Icon).toBeTypeOf("object"); // Tabler icons are forwardRef objects
  });

  it("maps representative codes across the WMO families to their labels", () => {
    expect(describeWeatherCode(3).label).toBe("Overcast");
    expect(describeWeatherCode(45).label).toBe("Fog");
    expect(describeWeatherCode(53).label).toBe("Moderate drizzle");
    expect(describeWeatherCode(65).label).toBe("Heavy rain");
    expect(describeWeatherCode(75).label).toBe("Heavy snow");
    expect(describeWeatherCode(82).label).toBe("Violent rain showers");
    expect(describeWeatherCode(95).label).toBe("Thunderstorm");
    expect(describeWeatherCode(99).label).toBe("Thunderstorm with heavy hail");
  });

  it("falls back to a usable label and icon for an unknown code instead of throwing", () => {
    const { label, Icon } = describeWeatherCode(1234);
    expect(label).toBe("Unknown");
    expect(Icon).toBeDefined();
  });
});
