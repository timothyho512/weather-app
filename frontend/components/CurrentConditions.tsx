import type { CurrentWeather, ForecastUnits } from "@/lib/types";
import { describeWeatherCode } from "@/lib/weatherCodes";
import { formatTemperature } from "@/lib/format";
import { WeatherIcon } from "./WeatherIcon";

// The current-conditions hero (docs/FRONTEND.md §3): big temperature, condition, and the
// supporting metrics. Units come from the forecast's self-describing `units` block.
export function CurrentConditions({
  current,
  units,
}: {
  current: CurrentWeather;
  units: ForecastUnits;
}) {
  const { label } = describeWeatherCode(current.weatherCode);

  return (
    <section className="flex flex-col gap-4 rounded-xl border border-gray-200 p-6 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex items-center gap-4">
        <WeatherIcon code={current.weatherCode} size={56} className="text-gray-700" />
        <div>
          <p className="text-5xl font-light">{formatTemperature(current.temperature)}</p>
          <p className="text-sm text-gray-600">{label}</p>
          <p className="text-sm text-gray-500">
            Feels like {formatTemperature(current.apparentTemperature)}
          </p>
        </div>
      </div>

      <dl className="grid grid-cols-3 gap-4 text-sm sm:text-right">
        <Metric label="Humidity" value={`${current.humidity}${units.humidity}`} />
        <Metric label="Wind" value={`${current.windSpeed} ${units.windSpeed}`} />
        <Metric label="Precip" value={`${current.precipitation} ${units.precipitation}`} />
      </dl>
    </section>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-gray-500">{label}</dt>
      <dd className="font-medium text-gray-800">{value}</dd>
    </div>
  );
}
