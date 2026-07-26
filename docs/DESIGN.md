# Weather Forecast Web App — Design

> Design document for the graduate engineering exercise: a web app that integrates
> with a free weather API and displays forecasts for user-searched locations.
> This captures the requirements, architecture, and the decisions (with trade-offs)
> made along the way. It is the reference for the interview walkthrough.

**Status:** design complete — ready to implement.

---

## 1. Overview

Build a small full-stack web application that lets a user search for a location,
see its weather **forecast** (not just current conditions), save **favourite**
locations, and get **weather alerts** derived from the forecast for those favourites.

**Stack**

| Layer | Choice | Why |
|---|---|---|
| Frontend | Next.js + React | Routing for two views + familiarity; also a thin **BFF** (see §4.1) |
| Backend | Java + Spring Boot 4 | Brief welcomes Java; fits the layered/DI engineering focus |
| Database | Postgres (via Docker) | Production-grade; what a bank actually runs |
| Weather API | Open-Meteo | Free, **no API key** → clone-and-run; provides geocoding + forecast |

**Guiding principle:** two altitudes. We name what a *real* weather service would
need, then explicitly scope down to what *this exercise* needs and say why. Building
the big version would violate "simplest thing that works."

**Assumptions (stated, not hidden)**
- Single-user demo, low load — no capacity target (see NFRs).
- No authentication in scope → favourites are a single shared store.
- Units are metric (°C, km/h).

---

## 2. Functional requirements

### Core (from the brief)

| # | Requirement | Decision |
|---|---|---|
| FR1 | Search a location by meaningful criteria | **City name only.** No lat/long (power-user path), no postcode (unreliable in Open-Meteo). Country is handled by the disambiguation dropdown, not a separate input. |
| FR2 | Resolve the search term to a concrete point | **Real-time autocomplete** (see below). |
| FR3 | Show a multi-day **forecast** | **Three tiers:** current / hourly-24h / daily-7day (see below). |
| FR4 | Present it in a web UI | Next.js/React, responsive. |
| FR5 | Handle errors gracefully | Invalid/unknown location, upstream API unavailable, no results, empty input. |

### Standout features

| # | Requirement | Decision |
|---|---|---|
| FR6 | Favourite locations | **Server-side**, persisted in Postgres. |
| FR7 | Weather alerts | **Derived** from the forecast, **passive** (computed when favourites load), scoped **only to favourites**. |

### FR2 — autocomplete, in detail
- The dropdown reacts in real time as the user types (search-as-you-type).
- Source is Open-Meteo's geocoding endpoint, which does **partial/fuzzy matching**
  on the string typed so far (documented behaviour: 1 char → empty, 2 chars →
  exact-ish, 3+ chars → fuzzy). There is **no static city list and no second API**.
- Fire after **2–3 characters**, **debounced ~250 ms** — shaped to the rule above,
  and it protects the rate limit.
- Each suggestion is labelled **`City, Region, Country`** — that *is* the country
  disambiguation (London, England, GB vs London, Ontario, CA).
- **Reachability of low-ranked namesakes** — since Open-Meteo matches the city name only
  (no region filter) and ranks by population, "London, Ohio" sits well below "London, GB".
  The client fetches a wide set (`limit=100`, the provider ceiling) in one call, shows the
  top 10, and reveals more on demand — client-side, no extra requests ([API.md §1](API.md),
  [FRONTEND.md §5](FRONTEND.md)). Beyond 100 is unreachable (no upstream pagination).
- **Re-rank results — exact name matches first, then by population.** Places named
  *exactly* what was typed sort ahead of longer/partial hits ("London" before
  "Londonderry"/"London Colney"), each group ordered by population. Only exact matches jump
  the queue, so a partial query still surfaces the biggest city (Open-Meteo doesn't always
  return the obvious city first — "manc" buried Manchester). Business logic in the service.
- **Null-tolerant labels** — some results lack `admin1` or even `country`; the
  mapper must not crash (label falls back to "Lo, Belgium" or "Lo").
- Pressing Enter with nothing selected picks the **top** suggestion (keyboard users).
- The user cannot submit ambiguous free text — they pick a concrete suggestion.

**Consequence:** autocomplete splits the API in two — a `/locations` suggestions
call (fires while typing) and a `/forecast` call (for a picked point). This kills the
2-hop latency concern (geocoding already happened during typing) and makes
favourites/alerts replay trivial (we store the resolved `{lat, lon, label}`).

### FR3 — forecast tiers

| Tier | Role | Fields |
|---|---|---|
| **Current** | Hero, focal point (richest) | temp, feels-like, condition (icon+text), humidity, wind, precipitation |
| **Hourly** | Rolling **next 24 h** strip (not "rest of today" — that looks empty late in the day) | per hour: time, icon, temp, precipitation % |
| **Daily** | **7 days**, one row/card each (leanest) | day-of-week, icon, high/low, precipitation % |

WMO weather-code → human text/icon mapping is a **frontend** (presentation) concern.

### FR7 — weather alerts, in detail
- **Source: derived by us** from forecast data we already fetch. Open-Meteo does not
  expose official/severe-weather warnings; those need a keyed provider. Labelled
  "app-derived", not dressed up as official safety warnings.
- **Passive:** computed and shown when the favourites view loads. No scheduler, no
  push/email (that's the "how I'd make it proactive" extension).
- Implemented as a small **rules engine** in the service layer:
  `AlertService.evaluate(forecast) → List<Alert>` — a **pure function** over the daily
  forecast (no I/O, trivially unit-testable). This is the headline backend feature.

**Rules** — two kinds: numeric thresholds (two tiers → WATCH/WARNING) and WMO
weather-code categories. Thresholds are **named constants** (tunable defaults); the
categorical rules reuse the `weatherCode` we already fetch (no new fields).

| Type | Source | WATCH | WARNING |
|---|---|---|---|
| `HEAT` | daily `tempMax` | ≥ 30 °C | ≥ 35 °C |
| `FROST` | daily `tempMin` | ≤ 0 °C | ≤ −5 °C |
| `HIGH_WIND` | daily `windSpeedMax` | ≥ 45 km/h | ≥ 65 km/h |
| `HEAVY_RAIN` | `weatherCode` | moderate rain (63, 81) | heavy/violent rain (65, 82) |
| `SEVERE` | `weatherCode` | — | thunderstorm (95, 96, 99), freezing rain (66, 67), heavy snow (75, 86) |

WATCH = heads-up; WARNING = clearly hazardous.

**Behaviour**
- **Scan window: next 3 days** (`ALERT_WINDOW_DAYS = 3`, tunable) — alerts must be
  actionable; a warning 6 days out is noise.
- **One alert per type, aggregated** — if several days trigger the same type, emit a
  single alert with the **max severity** across those days and name the earliest day
  (e.g. *"Hard frost — down to −6 °C on Fri"*). Keeps the cards uncluttered.

**Algorithm**
```
evaluate(forecast):
  window = forecast.daily[0 .. ALERT_WINDOW_DAYS]
  for each alert type:
     matches = days in window where the rule fires
     if matches not empty:
        emit ONE Alert(type, max-severity-across-matches, earliest date, message)
  return alerts sorted by severity (WARNING first)
```

---

## 3. Non-functional requirements

NFRs are **living targets** — several (latency, fan-out cost) can only be confirmed
once there is running code to measure. Every NFR has a concrete target *and* a way to
check it; an NFR you can't verify is decoration.

| # | Category | Target (checkable) | Design lever / verification | Scope |
|---|---|---|---|---|
| 1 | Latency — search | Dropdown reacts < ~400 ms after typing pause | Debounce 250 ms + min chars; geocoding is fast. Devtools timing | now |
| 2 | Latency — forecast | Forecast renders < ~1 s | Single hop (geocode already done). Devtools | now |
| 3 | Latency — favourites | Dashboard < ~2 s for a handful | **Parallel fan-out** (N forecast calls concurrently, not sequential) | now (drives design) |
| 4 | Reliability | Upstream failure → clean error, never hang/crash | Timeouts (3 s/5 s); partial degradation (favourites list still loads from DB even if weather fails); error-path tests | now |
| 5 | Quota / rate limit | Don't burn calls needlessly (~10k/day free tier) | Debounce + min chars; **caching decorators at both Open-Meteo seams** (forecast 15 min TTL, geocoding 6 h) spare repeated upstream calls — the favourites fan-out re-requests the same points every load | now |
| 6 | Security | No secret leakage; reject junk input; no injection | Validate params (non-blank, length; lat∈[-90,90], lon∈[-180,180]); **no browser CORS** (browser hits the Next.js BFF; Spring is reached server-to-server, §4.1); sanitised error responses; JPA = parameterised SQL | now |
| 7 | Accessibility | Keyboard-usable autocomplete | Arrow/Enter/Escape + ARIA combobox roles; clear loading/error/empty states | now (light) |
| 8 | Maintainability / testability | Layered, DI, seams; meaningful tests | *The graded core.* Unit (service + alert rules + mapping), web slice (controller/errors), repo integration (Testcontainers). `mvn test` | now |
| 9 | Observability | Can see what happened; know if it's up | Structured logs + `/actuator/health` (metrics endpoints come free with actuator) | now (light) |
| 10 | Portability / config | Clone → `docker compose up` → run | All tunables in config, no magic numbers/hardcoded hosts | now |

### Capacity / scale
No throughput *number* is a requirement — inventing one would be building for
imagined scale. Instead:
- The binding constraint isn't our server, it's the **upstream Open-Meteo quota**
  (~10k calls/day) — addressed by debounce + the caching decorators at both seams.
- The service is **stateless** (all state in Postgres), so scaling = run more copies
  behind a load balancer. Protect this property (no in-app session/user state).
- If multi-instance: the in-process cache becomes a shared cache (Redis).

### Decisions inside the NFRs
- **Parallel fan-out** — committed (present need, not imagined).
- **Caching** — built as a **Decorator** over each Open-Meteo port (`CachingForecastClient`,
  `CachingGeocodingClient`), not Spring's `@Cacheable`: the pattern lives at a real seam, keeps
  the adapters single-responsibility, and makes the "called once, not twice" behaviour a plain
  unit test. Caffeine backs each cache (TTL + size cap); a `Ticker` is injected so TTL expiry is
  tested deterministically. Only successful fetches are cached — a transient failure is retried.
- **Observability** — health + logs only; Prometheus/Grafana + tracing are the
  "how I'd operate it in prod" extension.

---

## 4. Architecture

### 4.1 Container view

```
 ┌───────────────┐             ┌────────────────┐               ┌──────────────┐  HTTPS  ┌─────────────┐
 │  Browser      │ same-origin │ Next.js server │ server→server │ Spring Boot  │ ──────▶ │ Open-Meteo  │
 │  React client │ ─ /api/* ──▶│ BFF (thin      │ ─ BACKEND_URL▶│  API (Java)  │ ◀────── │ geocode +   │
 │               │ ◀───────────│ proxy)         │ ◀─────────────│              │         │ forecast    │
 └───────────────┘             └────────────────┘               │     JDBC     │         └─────────────┘
     └────────── the Next.js app ─────────┘                      └──────┬───────┘
                                                          ┌──────────────▼─────────┐
                                                          │  Postgres  (Docker)    │
                                                          │  favourites            │
                                                          └────────────────────────┘
```

**BFF integration.** The browser only ever talks to the **Next.js** origin (`/api/v1/*`),
so there is **no browser CORS**. The Next.js server (a thin proxy) forwards each call to
Spring Boot **server-to-server** via a server-side `BACKEND_URL`; Spring is never called
by the browser directly. Runtimes: the React client + the Next.js server (together the
Next.js app), the Java API, and Postgres. Still no state in the browser or the API
process — favourites live in Postgres (stateless service).

The proxy is a pass-through today; it becomes the home for session/token handling when
authentication is added (browser holds an httpOnly cookie, the backend token stays
server-side).

### 4.2 Backend layers (dependencies point inward)

```
  WEB (transport)          thin: parse input, call one service, format response
  ├─ WeatherController          GET /api/v1/locations   GET /api/v1/forecast
  ├─ FavouriteController        GET/POST/DELETE /api/v1/favourites  (+ ?expand=weather)
  └─ GlobalExceptionHandler     maps exceptions → clean JSON (no stack traces leak out)
                    │ calls
                    ▼
  SERVICE (logic)          business rules — concrete classes, no needless interfaces
  ├─ LocationService            geocode + re-rank by population + null-tolerant labels
  ├─ ForecastService            fetch + shape into current / hourly-24h / daily-7d
  ├─ AlertService               forecast → List<Alert>   (pure rules engine)
  └─ FavouriteService           CRUD + parallel fan-out + attach alerts
                    │ depends on INTERFACES (the seams)
                    ▼
  PORTS (interfaces)   ◀────implemented by────   ADAPTERS (infrastructure)
  ├─ GeocodingClient       ◀───   OpenMeteoGeocodingClient   ──▶ Open-Meteo
  ├─ ForecastClient        ◀───   OpenMeteoForecastClient    ──▶ Open-Meteo
  └─ FavouriteRepository   ◀───   JpaFavouriteRepository     ──▶ Postgres
```

- **Dependencies point inward.** Services talk only to interfaces; Spring MVC / JPA /
  HTTP-client code sits in the outer ring. Business logic never imports the framework.
- **Interfaces exist only at the three real seams** (2 external APIs + DB). Internal
  services stay concrete — no abstracting "just in case."

### 4.3 Request flows

Browser requests go to `/api/v1/*` on the **Next.js origin**, which the BFF proxies to
Spring. The steps below show the backend work; the (thin) BFF hop is omitted for brevity.

**A — search → forecast** (no alerts here; alerts are favourites-only):
```
type "lon" (debounced) → GET /api/v1/locations?query=lon
     → LocationService → GeocodingClient → Open-Meteo → ranked list → dropdown
pick "London, GB"       → GET /api/v1/forecast?latitude=51.5&longitude=-0.13
     → ForecastService → ForecastClient → Open-Meteo
     → build current + hourly(24h) + daily(7d) → render
```

**B — favourites dashboard** (backend fan-out):
```
open favourites → GET /api/v1/favourites?expand=weather
     FavouriteService:
       1. FavouriteRepository.findAll()          → [London, Paris, Tokyo]  (Postgres)
       2. for each, IN PARALLEL: ForecastClient.fetch(lat,lon)   ◀── fan-out
       3. for each forecast: AlertService.evaluate() → alerts
       4. enrich each favourite with {status, current, alerts}
     → render cards with current conditions + alert badges

add/remove → POST /api/v1/favourites {label,lat,lon}   |   DELETE /api/v1/favourites/{id}
```

---

## 5. Key decisions & trade-offs

| Decision | Chosen | Trade-off accepted |
|---|---|---|
| Weather API | Open-Meteo (keyless) | No official severe-weather warnings → alerts are app-derived |
| Frontend integration | Next.js **BFF**: browser → Next → Spring | Extra hop + thin proxy code; in exchange no browser CORS, backend URL hidden server-side, and an auth-ready seam |
| Favourites storage | Server-side, Postgres | Needs a DB; no auth → single shared store |
| Persistence tech | Postgres in Docker (over H2) | Interviewer needs Docker running to demo |
| Favourites fan-out | **Backend** (`/api/v1/favourites?expand=weather`) | Couples the favourites endpoint to forecast fetching |
| Alerts | Derived + passive | Not authoritative; not proactive |
| Caching | Decorator over each Open-Meteo seam (Caffeine, TTL + size cap) | In-memory, single-instance — a multi-instance deploy needs a shared cache (§6) |
| Schema management | Flyway migration (over JPA auto-create) | ~10 lines; controlled, versioned schema |

---

## 6. Revisit as it grows / extensions

- Shared cache (Redis) once multi-instance.
- Authentication → per-user favourites (handled at the Next.js BFF: httpOnly session
  cookie in the browser, backend token server-side; the thin proxy grows into
  per-endpoint handlers).
- Server-side rendering / aggregation at the BFF once pages or clients justify it.
- Concurrency cap on the fan-out for large favourite lists.
- Circuit breaker on Open-Meteo.
- Proactive alerts (scheduler + email/push).
- Imperial/metric unit toggle.
- Full containerisation of all three tiers ("how I'd deploy this").
- Metrics dashboards (Prometheus/Grafana) + tracing.

---

## 7. Next steps

Design phase **complete** — requirements, architecture, API ([API.md](API.md)), data
model ([DATA_MODEL.md](DATA_MODEL.md)), frontend ([FRONTEND.md](FRONTEND.md)), and alert
rules (FR7) are all settled. Remaining:

1. **Implementation** — backend outward from the ports, then the Next.js frontend.
2. A pass of **ADRs** documenting the key decisions above.
3. `docker-compose.yml` + README (run instructions), Open-Meteo attribution.
