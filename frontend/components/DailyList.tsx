import type { DailyEntry } from "@/lib/types";
import { formatDay, formatProbability, formatTemperature } from "@/lib/format";
import { WeatherIcon } from "./WeatherIcon";

// The 7-day list (docs/FRONTEND.md §3): one row per day, weekday · icon · rain chance · lo/hi.
export function DailyList({ days }: { days: DailyEntry[] }) {
  return (
    <section aria-label="7-day forecast" className="flex flex-col divide-y divide-gray-100">
      {days.map((day) => (
        <DailyRow key={day.date} day={day} />
      ))}
    </section>
  );
}

function DailyRow({ day }: { day: DailyEntry }) {
  return (
    <div className="flex items-center gap-4 py-2 text-sm">
      <span className="w-10 font-medium text-gray-700">{formatDay(day.date)}</span>
      <WeatherIcon code={day.weatherCode} size={22} className="text-gray-700" />
      <span className="w-12 text-blue-500">
        {formatProbability(day.precipitationProbabilityMax)}
      </span>
      <span className="ml-auto tabular-nums text-gray-500">
        {formatTemperature(day.temperatureMin)}
      </span>
      <span className="tabular-nums font-medium text-gray-800">
        {formatTemperature(day.temperatureMax)}
      </span>
    </div>
  );
}
