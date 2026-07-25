import { describeWeatherCode } from "@/lib/weatherCodes";

interface WeatherIconProps {
  code: number;
  size?: number;
  className?: string;
}

/**
 * Renders the Tabler icon for a WMO weather code with the description as its accessible name.
 * Reused by the current hero, hourly strip, daily list, and favourite cards — so the code →
 * icon mapping lives in one place ([lib/weatherCodes]).
 */
export function WeatherIcon({ code, size = 24, className }: WeatherIconProps) {
  const { label, Icon } = describeWeatherCode(code);
  return <Icon size={size} className={className} role="img" aria-label={label} />;
}
