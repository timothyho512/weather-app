// The clean "upstream is down" message (docs/FRONTEND.md §3). Every fetch that can fail
// renders this on error rather than a blank or a raw exception. The retry is optional: SWR's
// mutate/revalidate is passed in where a retry makes sense (a forecast), omitted where it
// doesn't.

interface ErrorStateProps {
  message: string;
  onRetry?: () => void;
}

export function ErrorState({ message, onRetry }: ErrorStateProps) {
  return (
    <div role="alert" className="flex flex-col items-center gap-3 p-6 text-center">
      <p className="text-sm text-gray-600">{message}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="rounded-md border border-gray-300 px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-50"
        >
          Try again
        </button>
      )}
    </div>
  );
}
