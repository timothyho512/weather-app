import type { Alert, AlertSeverity, AlertType } from "@/lib/types";

// One alert → a coloured pill (docs/FRONTEND.md). Colour encodes the hazard type; the
// severity (WATCH vs WARNING) shifts the intensity. The visible text is a short label; the
// full message and severity live in the accessible name so screen-reader users get the detail
// without the pill needing to spell it all out on screen.

const TYPE_LABELS: Record<AlertType, string> = {
  FROST: "Frost",
  HEAT: "Heat",
  HIGH_WIND: "High wind",
  HEAVY_RAIN: "Heavy rain",
  SEVERE: "Severe",
};

const TYPE_COLOURS: Record<AlertType, string> = {
  FROST: "text-sky-700 border-sky-300 bg-sky-50",
  HEAT: "text-orange-700 border-orange-300 bg-orange-50",
  HIGH_WIND: "text-teal-700 border-teal-300 bg-teal-50",
  HEAVY_RAIN: "text-blue-700 border-blue-300 bg-blue-50",
  SEVERE: "text-red-700 border-red-300 bg-red-50",
};

// A WARNING is louder than a WATCH: solid ring + weight vs. a plain outline.
const SEVERITY_STYLES: Record<AlertSeverity, string> = {
  WATCH: "font-medium",
  WARNING: "font-semibold ring-1 ring-inset",
};

export function AlertBadge({ alert }: { alert: Alert }) {
  const label = TYPE_LABELS[alert.type];
  const accessibleName = `${label} ${alert.severity.toLowerCase()}: ${alert.message}`;

  return (
    <span
      role="img"
      aria-label={accessibleName}
      title={alert.message}
      className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs ${TYPE_COLOURS[alert.type]} ${SEVERITY_STYLES[alert.severity]}`}
    >
      {label}
    </span>
  );
}
