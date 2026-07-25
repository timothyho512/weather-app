import type { HourlyEntry } from "@/lib/types";
import { formatHour, formatProbability, formatTemperature } from "@/lib/format";
import { WeatherIcon } from "./WeatherIcon";

// The next-24h strip: horizontally scrollable cells (docs/FRONTEND.md §3).
export function HourlyStrip({ hours }: { hours: HourlyEntry[] }) {
  return (
    <section aria-label="Hourly forecast" className="flex gap-3 overflow-x-auto pb-2">
      {hours.map((hour) => (
        <HourCell key={hour.time} hour={hour} />
      ))}
    </section>
  );
}

function HourCell({ hour }: { hour: HourlyEntry }) {
  return (
    <div className="flex w-16 shrink-0 flex-col items-center gap-1 rounded-lg border border-gray-100 py-2 text-center">
      <span className="text-xs text-gray-500">{formatHour(hour.time)}</span>
      <WeatherIcon code={hour.weatherCode} size={22} className="text-gray-700" />
      <span className="text-sm font-medium">{formatTemperature(hour.temperature)}</span>
      <span className="text-xs text-blue-500">
        {formatProbability(hour.precipitationProbability)}
      </span>
    </div>
  );
}
