# API Contract

The REST contract between the Next.js frontend and the Spring Boot backend.
Companion to [DESIGN.md](DESIGN.md).

**Status:** agreed.

---

## Conventions

- **Base path:** `/api/v1` — the API is **versioned** so breaking changes can ship as
  `/api/v2` without breaking existing clients.
- **Format:** JSON, UTF-8. Field names are **camelCase** (idiomatic for the JS client).
  URL paths are lowercase.
- **Nouns, plural collections** — resources are things (`/locations`, `/favourites`);
  the HTTP method is the verb. Filters/search go in query params, ids in the path.
- **Units:** metric (°C, km/h, mm, %). A `units` block is echoed in the forecast
  response so the UI is self-describing (and a future imperial toggle is easy).
- **Timezones:** Open-Meteo `time`/`date` values are **local to the queried location**
  and offset-naive (e.g. `2026-07-22T19:00`). We pass them through unchanged and also
  return the location's `timezone`, so the client renders local time without guessing.
  Server-owned timestamps (e.g. `createdAt`) are UTC ISO-8601 with `Z`.
- **Integration (BFF):** the browser calls `/api/v1/*` on the **Next.js** origin; a thin
  Next.js proxy forwards to Spring Boot **server-to-server** (`BACKEND_URL`). So there is
  **no browser CORS**, and Spring need not be exposed to the browser. The contract below
  is identical whether Spring is hit via the proxy or directly — the proxy preserves the
  path. Methods used: `GET, POST, DELETE`.
- **IDs:** favourites use a server-generated UUID string.

---

## Error model

All errors share one shape. Internal details (stack traces, DB/upstream messages) are
never leaked — the client gets a machine-readable `code` and a safe `message`.

```json
{
  "timestamp": "2026-07-22T19:30:00Z",
  "status": 404,
  "code": "LOCATION_NOT_FOUND",
  "message": "No location found for the given search."
}
```

| HTTP | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Missing/blank/oversized param, lat/lon out of range, invalid body |
| 404 | `FAVOURITE_NOT_FOUND` | Unknown favourite id |
| 409 | `FAVOURITE_EXISTS` | A favourite already exists at those coordinates |
| 502 | `UPSTREAM_ERROR` | Open-Meteo returned an error or was unreachable |
| 504 | `UPSTREAM_TIMEOUT` | Open-Meteo did not respond within the timeout |
| 500 | `INTERNAL_ERROR` | Unexpected server fault (generic message, no detail) |

---

## Shared objects

**`current`** — used by `/forecast` and by the `?expand=weather` favourites view:
```json
{
  "time": "2026-07-22T19:00",
  "temperature": 25.8,
  "apparentTemperature": 24.1,
  "humidity": 39,
  "weatherCode": 3,
  "windSpeed": 13.3,
  "precipitation": 0.0
}
```

**`alert`** — derived, app-computed (not an official warning):
```json
{
  "type": "HEAT",
  "severity": "WARNING",
  "date": "2026-07-24",
  "message": "High temperature expected: up to 34°C on Thu."
}
```
- `type`: `FROST` · `HEAT` · `HIGH_WIND` · `HEAVY_RAIN` · `SEVERE`
- `severity`: `WATCH` · `WARNING`
- `date`: the day within the forecast window it applies to

`weatherCode` is the raw WMO code; mapping it to icon/text is a **frontend** concern.

---

## Endpoints

```
GET    /api/v1/locations?query=lon&limit=10
GET    /api/v1/forecast?latitude=51.5&longitude=-0.13
GET    /api/v1/favourites
GET    /api/v1/favourites?expand=weather
POST   /api/v1/favourites
DELETE /api/v1/favourites/{id}
```

---

## 1. `GET /api/v1/locations` — autocomplete suggestions

Search-as-you-type. Proxies Open-Meteo geocoding (partial/fuzzy match), re-ranks by
population, and builds null-tolerant labels.

**Query params**

| Param | Type | Req | Rules |
|---|---|---|---|
| `query` | string | yes | non-blank, ≤ 100 chars |
| `limit` | int | no | default 10, 1–100 |

**Request:** `GET /api/v1/locations?query=london&limit=100`

**On `limit` and reachability.** Open-Meteo searches by place name and supports an optional
`countryCode` filter, but it has no `admin1`/region filter. This application currently exposes
only `query` and `limit`, so a search like `london` is global and returns Londons across England,
Ontario, Ohio, …, Arkansas, ranked by population. The genuinely useful namesakes sit below the top
few, so the client fetches a wide set (up to `100`) in **one** call, displays the top 10, and reveals
the rest on demand ("More matching locations") purely client-side — no further requests. `100` is
Open-Meteo's hard ceiling: it caps geocoding responses at 100 and offers no pagination, so a match
ranked beyond 100 is **not reachable**. That's an accepted provider limitation; richer free-text
search or a match past 100 would require a different geocoder. Passing through `countryCode` and
adding explicit region refinement are possible future improvements; see [FRONTEND.md](FRONTEND.md).

**200**
```json
{
  "results": [
    {
      "id": 2643743,
      "name": "London",
      "admin1": "England",
      "country": "United Kingdom",
      "countryCode": "GB",
      "label": "London, England, United Kingdom",
      "latitude": 51.50853,
      "longitude": -0.12574,
      "timezone": "Europe/London",
      "population": 8961989
    }
  ]
}
```
- `admin1`, `country`, `countryCode`, `population` may be `null` (Open-Meteo omits them
  for some places). `label` is composed server-side and degrades gracefully
  (`"Lo, Belgium"` or just `"Lo"`).
- An empty match set is **`200` with `"results": []`** — an empty suggestion list is not
  an error, just an empty state the UI renders.

**Errors:** `400` (blank/oversized `query`, bad `limit`) · `502`/`504` (geocoding upstream).

---

## 2. `GET /api/v1/forecast` — forecast for a resolved point

Returns current conditions + next-24h hourly + 7-day daily. No alerts here (alerts are
favourites-only).

**Query params**

| Param | Type | Req | Rules |
|---|---|---|---|
| `latitude` | double | yes | −90 … 90 |
| `longitude` | double | yes | −180 … 180 |

**Request:** `GET /api/v1/forecast?latitude=51.5085&longitude=-0.1257`

**200**
```json
{
  "location": {
    "latitude": 51.5,
    "longitude": -0.13,
    "timezone": "Europe/London",
    "timezoneAbbreviation": "GMT+1",
    "elevation": 23.0
  },
  "units": {
    "temperature": "°C",
    "windSpeed": "km/h",
    "precipitation": "mm",
    "humidity": "%"
  },
  "current": {
    "time": "2026-07-22T19:00",
    "temperature": 25.8,
    "apparentTemperature": 24.1,
    "humidity": 39,
    "weatherCode": 3,
    "windSpeed": 13.3,
    "precipitation": 0.0
  },
  "hourly": [
    { "time": "2026-07-22T19:00", "temperature": 25.8, "weatherCode": 3, "precipitationProbability": 5 }
  ],
  "daily": [
    {
      "date": "2026-07-22",
      "weatherCode": 3,
      "temperatureMax": 26.7,
      "temperatureMin": 17.1,
      "precipitationProbabilityMax": 10,
      "windSpeedMax": 20.5
    }
  ]
}
```
- `hourly`: exactly **24 entries** — the next 24 hours, sliced from the current hour
  (Open-Meteo returns full calendar days; the slice is service logic).
- `daily`: exactly **7 entries**.
- `precipitationProbability` (hourly) and `precipitationProbabilityMax` (daily) may be
  **`null`** — Open-Meteo can genuinely have no probability for a period; we pass the unknown
  through rather than fabricate `0`, and the UI renders it as `—`.
- The display **name** isn't here — the client already holds the chosen label from the
  suggestion. Open-Meteo's forecast endpoint doesn't return a place name.

**Errors:** `400` (missing/out-of-range lat/lon) · `502`/`504` (forecast upstream).
No `404`: any valid coordinate has a forecast.

---

## 3. `GET /api/v1/favourites` — list favourites (optionally enriched)

The plain call returns the stored records. The `expand=weather` variant is the
**favourites dashboard**: it fetches each forecast **in parallel**, runs the alert rules
engine over each, and enriches every item in place with current conditions + alerts.

**Query params**

| Param | Type | Req | Rules |
|---|---|---|---|
| `expand` | string | no | `weather` — enrich each favourite with `status`, `current`, `alerts` |

### 3a. Plain — `GET /api/v1/favourites`

**200**
```json
{
  "favourites": [
    {
      "id": "8f3c1a2e-...",
      "label": "London, England, United Kingdom",
      "latitude": 51.50853,
      "longitude": -0.12574,
      "createdAt": "2026-07-22T18:00:00Z"
    }
  ]
}
```
Empty list → `200` with `"favourites": []`.

### 3b. Enriched — `GET /api/v1/favourites?expand=weather`

Same collection; each favourite gains `status`, `current`, and `alerts`.

**200**
```json
{
  "favourites": [
    {
      "id": "8f3c1a2e-...",
      "label": "London, England, United Kingdom",
      "latitude": 51.50853,
      "longitude": -0.12574,
      "createdAt": "2026-07-22T18:00:00Z",
      "status": "OK",
      "current": {
        "time": "2026-07-22T19:00",
        "temperature": 25.8,
        "apparentTemperature": 24.1,
        "humidity": 39,
        "weatherCode": 3,
        "windSpeed": 13.3,
        "precipitation": 0.0
      },
      "alerts": [
        { "type": "HEAT", "severity": "WARNING", "date": "2026-07-24",
          "message": "High temperature expected: up to 34°C on Thu." }
      ]
    },
    {
      "id": "b7d9...",
      "label": "Tokyo, Japan",
      "latitude": 35.69,
      "longitude": 139.69,
      "createdAt": "2026-07-22T18:05:00Z",
      "status": "UNAVAILABLE",
      "current": null,
      "alerts": []
    }
  ]
}
```

**Partial degradation (the reliability story):** the fan-out is per-favourite. If one
location's forecast fails, that item is returned with `status: "UNAVAILABLE"`,
`current: null`, `alerts: []`, and the endpoint **still returns `200`** with the rest.
The dashboard never fails wholesale because one upstream call did.

- `status`: `OK` · `UNAVAILABLE` (only present on the enriched variant).
- The enriched view returns **current + alerts only** (lean payload); opening a favourite
  fetches the full forecast via `/api/v1/forecast`.

**Errors:** `500 INTERNAL_ERROR` only for an unexpected fault (e.g. the favourites store
itself is down). Upstream weather failures degrade per-item, they don't error the call.

---

## 4. `POST /api/v1/favourites` — add a favourite

**Body**
```json
{ "label": "London, England, United Kingdom", "latitude": 51.50853, "longitude": -0.12574 }
```

| Field | Type | Rules |
|---|---|---|
| `label` | string | non-blank, ≤ 200 chars |
| `latitude` | double | −90 … 90 |
| `longitude` | double | −180 … 180 |

**201** — body is the created favourite (as in §3a); `Location: /api/v1/favourites/{id}` header.

**Errors:** `400` (validation) · `409 FAVOURITE_EXISTS` (a favourite already exists at
those coordinates — uniqueness enforced on `(latitude, longitude)`).

---

## 5. `DELETE /api/v1/favourites/{id}` — remove a favourite

**Request:** `DELETE /api/v1/favourites/8f3c1a2e-...`

**204** — no content.

**Errors:** `404 FAVOURITE_NOT_FOUND` (unknown id).

---

## Design callouts (for the walkthrough)

1. **Versioned base path** (`/api/v1`) — breaking changes ship as `v2` without breaking
   existing clients.
2. **Field-expansion pattern** (`/favourites?expand=weather`) — the dashboard is the
   favourites collection *enriched*, not a separate resource. Matches how Stripe/GitHub
   model expansions; keeps the surface small.
3. **One error shape, machine `code` + safe `message`** — no internals leak (NFR #6).
4. **Partial degradation** in the enriched view — one dead upstream ≠ a dead dashboard
   (NFR #4).
5. **Split endpoints** (`/locations` vs `/forecast`) fall out of the autocomplete
   decision and remove the 2-hop latency.
6. **`current` shape is shared** between `/forecast` and the enriched favourites — one
   domain record, serialised in two places.
7. **Timezone passthrough** — we return the location's timezone rather than converting,
   so the client shows correct local time.
8. **Pragmatism over purity** — `/forecast?lat=&lon=` is a computed singleton (not a
   listable collection), which is the right call over forcing pure REST nesting.
