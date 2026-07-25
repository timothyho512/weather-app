"use client";

import useSWR from "swr";
import { forecastKey } from "@/lib/api";
import type { Forecast, SelectedLocation } from "@/lib/types";
import { CurrentConditions } from "./CurrentConditions";
import { DailyList } from "./DailyList";
import { ErrorState } from "./ErrorState";
import { HourlyStrip } from "./HourlyStrip";
import { LocationHeader } from "./LocationHeader";
import { SkeletonForecast } from "./SkeletonForecast";

// The forecast for the selected place. Fetches by coordinate and renders the three states every
// fetch must handle (docs/FRONTEND.md §5): loading (skeleton), error (retryable message), and
// loaded (header + hero + hourly + daily). The header/star always show, since the place is
// already chosen even while its weather loads.
export function ForecastView({ location }: { location: SelectedLocation }) {
  const { data, isLoading, error, mutate } = useSWR<Forecast>(
    forecastKey(location.latitude, location.longitude),
  );

  return (
    <div className="flex flex-col gap-6">
      <LocationHeader location={location} />
      {isLoading && <SkeletonForecast />}
      {error && (
        <ErrorState
          message="Couldn't load the forecast. Please try again."
          onRetry={() => mutate()}
        />
      )}
      {data && (
        <>
          <CurrentConditions current={data.current} units={data.units} />
          <HourlyStrip hours={data.hourly} />
          <DailyList days={data.daily} />
        </>
      )}
    </div>
  );
}
