// The loading placeholder for the forecast view (docs/FRONTEND.md §3): a hero block, a row of
// hourly cells, and a list of daily rows, all pulsing. Presentational only — its shape mirrors
// ForecastView so the layout doesn't jump when the real data arrives.

function Block({ className }: { className: string }) {
  return <div className={`animate-pulse rounded bg-gray-200 ${className}`} />;
}

const HOURLY_CELLS = 6;
const DAILY_ROWS = 7;

export function SkeletonForecast() {
  return (
    <div aria-hidden className="flex flex-col gap-6">
      {/* current-conditions hero */}
      <Block className="h-28 w-full" />

      {/* hourly strip */}
      <div className="flex gap-3 overflow-hidden">
        {Array.from({ length: HOURLY_CELLS }).map((_, i) => (
          <Block key={i} className="h-24 w-16 shrink-0" />
        ))}
      </div>

      {/* daily list */}
      <div className="flex flex-col gap-2">
        {Array.from({ length: DAILY_ROWS }).map((_, i) => (
          <Block key={i} className="h-10 w-full" />
        ))}
      </div>
    </div>
  );
}
