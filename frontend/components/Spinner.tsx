// A small inline loading spinner for in-flight fetches. Presentational only.

export function Spinner({ className }: { className?: string }) {
  return (
    <span
      role="status"
      aria-label="Loading"
      className={`inline-block h-5 w-5 animate-spin rounded-full border-2 border-gray-300 border-t-gray-600 ${className ?? ""}`}
    />
  );
}
