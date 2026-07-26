import Link from "next/link";
import type { FavouriteWeather } from "@/lib/types";
import { describeWeatherCode } from "@/lib/weatherCodes";
import { formatTemperature } from "@/lib/format";
import { WeatherIcon } from "./WeatherIcon";
import { AlertBadge } from "./AlertBadge";
import { RemoveFavouriteButton } from "./RemoveFavouriteButton";

// One place on the board (docs/FRONTEND.md §3): label, current temp + condition, and any alert
// badges. The card body links through to the full forecast on "/" (carrying the coordinates in the
// URL so the destination can seed its selection); the remove control sits *beside* the link, not
// inside it, to avoid a button nested in an anchor.
export function FavouriteCard({ favourite }: { favourite: FavouriteWeather }) {
  const { id, label, latitude, longitude, current, alerts } = favourite;
  const unavailable = favourite.status === "UNAVAILABLE" || current === null;

  return (
    <article className="relative flex flex-col gap-3 rounded-xl border border-gray-200 p-4">
      <Link
        href={{ pathname: "/", query: { label, latitude, longitude } }}
        className="flex flex-col gap-3 pr-8 hover:opacity-80"
      >
        <h2 className="font-medium text-gray-900">{label}</h2>

        {unavailable ? (
          <p className="text-sm text-gray-400">Weather unavailable</p>
        ) : (
          <div className="flex items-center gap-3">
            <WeatherIcon code={current.weatherCode} size={36} className="text-gray-700" />
            <div>
              <p className="text-2xl font-light">{formatTemperature(current.temperature)}</p>
              <p className="text-sm text-gray-600">
                {describeWeatherCode(current.weatherCode).label}
              </p>
            </div>
          </div>
        )}

        {alerts.length > 0 && (
          <div className="flex flex-wrap gap-1">
            {alerts.map((alert) => (
              <AlertBadge key={`${alert.type}-${alert.severity}-${alert.date}`} alert={alert} />
            ))}
          </div>
        )}
      </Link>

      <div className="absolute right-2 top-2">
        <RemoveFavouriteButton id={id} label={label} />
      </div>
    </article>
  );
}
