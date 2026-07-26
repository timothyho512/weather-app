# Weather Forecast Web Application

A full-stack weather application for searching locations, viewing multi-day forecasts, saving
favourites, and surfacing app-derived weather alerts. The project uses a Next.js frontend and thin
backend-for-frontend (BFF), a Java/Spring Boot API, PostgreSQL persistence, and the keyless
Open-Meteo API.

The implementation emphasises clean object-oriented design: dependencies point inward, external
systems sit behind ports, caching is added with decorators, alert rules use the Strategy pattern,
and expected failures are translated into a single safe API error contract.

## Features

- Debounced, keyboard-accessible city autocomplete with population-ranked suggestions.
- Reachable low-ranked namesakes: the client fetches up to 100 candidates, shows 10 initially, and
  reveals more without another request.
- Current conditions including temperature, apparent temperature, humidity, wind, precipitation,
  and weather condition.
- Rolling 24-hour forecast and seven-day daily forecast.
- PostgreSQL-backed favourite locations, identified by coordinates rather than display labels.
- Favourites dashboard with concurrent forecast loading and per-location failure isolation.
- App-derived heat, frost, high-wind, heavy-rain, and severe-weather alerts.
- Two cache layers: per-tab SWR caching and bounded in-memory Caffeine caches around Open-Meteo.
- Optimistic favourite mutations with rollback, bounded retries for transient reads, and safe error
  responses that do not expose internal or upstream details.

## Architecture

```mermaid
flowchart LR
    Browser["Browser<br/>React + SWR"] -->|"same-origin /api/v1/*"| BFF["Next.js BFF<br/>thin proxy"]
    BFF -->|"server-to-server"| Web["Spring MVC<br/>controllers + error advice"]

    subgraph Spring["Spring Boot application"]
        Web --> Services["Application services"]
        Services --> GeoCache["CachingGeocodingClient<br/>GeocodingClient port"]
        Services --> ForecastCache["CachingForecastClient<br/>ForecastClient port"]
        Services --> Repository["JpaFavouriteRepository<br/>FavouriteRepository port"]
        Services --> Alerts["AlertService<br/>strategy rules"]

        GeoCache --> GeoAdapter["OpenMeteoGeocodingClient"]
        ForecastCache --> ForecastAdapter["OpenMeteoForecastClient"]
    end

    GeoAdapter -->|HTTPS| OpenMeteo["Open-Meteo"]
    ForecastAdapter -->|HTTPS| OpenMeteo
    Repository -->|JDBC| Postgres[(PostgreSQL)]
```

The browser only calls the Next.js origin. The BFF forwards `/api/v1/*` requests to Spring, so the
backend address stays server-side and no browser-to-Spring CORS flow is required. Spring services
depend on three interfaces at genuine external seams: geocoding, forecasting, and favourite
persistence.

The caching clients implement the same ports as the real Open-Meteo adapters. Spring injects each
caching decorator as the primary implementation; a cache miss delegates to the real adapter, while
a hit avoids the upstream request entirely.

## Technology choices

| Area | Technology | Rationale |
|---|---|---|
| Frontend | Next.js 16, React 19, TypeScript | Interactive UI, routing, and a small server-side BFF in one application. |
| Client data | SWR | Request deduplication, in-memory caching, loading/error state, and optimistic mutations. |
| Styling | Tailwind CSS 4, Tabler Icons | Lightweight responsive styling and accessible SVG icons. |
| Backend | Java 21, Spring Boot 4.1 | Strong typing, constructor injection, validation, and a clear layered architecture. |
| HTTP integration | Spring `RestClient` | Small synchronous adapters with explicit connection and read timeouts. |
| Persistence | PostgreSQL 17, Spring Data JPA | Durable favourite storage with database-enforced coordinate uniqueness. |
| Schema | Flyway | Versioned schema ownership; Hibernate validates rather than creates tables. |
| Server cache | Caffeine | Fast bounded in-process caching without adding distributed infrastructure. |
| Concurrency | Java virtual threads | Concurrent favourites forecast fan-out without a manually tuned platform thread pool. |
| Testing | JUnit, Spring test slices, Testcontainers | Unit, web-contract, and real-Postgres repository coverage. |
| Frontend testing | Vitest, React Testing Library, MSW | Component behavior and network-boundary tests without a live backend. |

## Prerequisites

- Docker Desktop with Docker Compose.
- JDK 21 or newer.
- Node.js 20.9 or newer and npm.
- Internet access for dependencies, Open-Meteo requests, and the configured Google fonts.

No API key or `.env` file is required for local development. Maven is downloaded automatically by
the included Maven wrapper.

The default local ports are:

| Service | Address |
|---|---|
| Next.js | `http://localhost:3000` |
| Spring Boot | `http://localhost:8080` |
| Spring health check | `http://localhost:8080/actuator/health` |
| PostgreSQL | `localhost:5435` |

## Run locally

Start the three application processes in separate terminals.

### 1. Start PostgreSQL

From the repository root:

```bash
docker compose up -d
```

The Compose service uses local-only demo credentials and persists its data in the
`weather-pgdata` named volume.

### 2. Start the Spring API

```bash
cd backend
./mvnw spring-boot:run
```

Flyway applies the database migration during startup. Wait until Spring reports that the
application has started, or check `http://localhost:8080/actuator/health`.

### 3. Start the Next.js application

From another terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open `http://localhost:3000`.

To stop PostgreSQL without deleting saved favourites:

```bash
docker compose down
```

## Test and build

Backend tests include Testcontainers integration tests and therefore require Docker to be running:

```bash
cd backend
./mvnw test
```

Run the frontend test suite, linting, type checking, and production build:

```bash
cd frontend
npm ci
npm test
npm run lint
npx tsc --noEmit
npm run build
```

Run the production frontend after a successful build:

```bash
npm start
```

## Environment variables

All local defaults work without environment variables. Spring Boot's relaxed binding allows the
properties below to be overridden with conventional uppercase environment names.

### Next.js BFF

| Variable | Default | Purpose |
|---|---|---|
| `BACKEND_URL` | `http://localhost:8080` | Spring origin used by the server-side BFF proxy. |
| `PROXY_TIMEOUT_MS` | `10000` | Maximum time the BFF waits for Spring before returning a safe timeout response. |

### Spring and PostgreSQL

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | Spring HTTP port. |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5435/weather` | PostgreSQL JDBC URL. |
| `SPRING_DATASOURCE_USERNAME` | `weather` | Local database username. |
| `SPRING_DATASOURCE_PASSWORD` | `weather` | Local database password. |

### Open-Meteo integration and caching

| Variable | Default | Purpose |
|---|---|---|
| `OPEN_METEO_GEOCODING_URL` | `https://geocoding-api.open-meteo.com/v1` | Geocoding API base URL. |
| `OPEN_METEO_FORECAST_URL` | `https://api.open-meteo.com/v1` | Forecast API base URL. |
| `OPEN_METEO_CONNECT_TIMEOUT` | `3s` | Upstream connection timeout. |
| `OPEN_METEO_READ_TIMEOUT` | `5s` | Upstream response timeout. |
| `OPEN_METEO_FORECAST_DAYS` | `7` | Number of daily forecast entries requested. |
| `OPEN_METEO_CACHE_FORECAST_TTL` | `15m` | Lifetime of a cached forecast. |
| `OPEN_METEO_CACHE_FORECAST_MAX_ENTRIES` | `500` | Maximum forecast cache size. |
| `OPEN_METEO_CACHE_GEOCODING_TTL` | `6h` | Lifetime of cached geocoding candidates. |
| `OPEN_METEO_CACHE_GEOCODING_MAX_ENTRIES` | `1000` | Maximum geocoding cache size. |

Production credentials should be supplied through the deployment environment rather than committed
to the repository.

## Key decisions and trade-offs

- **Thin BFF:** the browser gets a same-origin API and the Spring address remains private, at the
  cost of one additional network hop and a small proxy layer.
- **City autocomplete followed by coordinate selection:** coordinates provide a stable favourite
  identity and avoid repeated geocoding, but search quality remains bounded by the provider.
- **Wide suggestion fetch, narrow initial display:** fetching up to 100 candidates keeps obscure
  namesakes reachable while showing only 10 initially; this accepts a slightly larger but still
  small geocoding payload.
- **PostgreSQL favourites:** database constraints and persistence are realistic and testable, but
  they add local infrastructure to an otherwise stateless application.
- **Caching decorators:** caching is added without changing the services or HTTP adapters. Caffeine
  keeps the implementation small, but each Spring instance owns a separate cache.
- **Short forecast and long geocoding TTLs:** forecasts stay reasonably fresh while stable location
  searches avoid repeated calls. Values may remain stale until their configured TTL expires.
- **Passive derived alerts:** pure strategy classes are deterministic and easy to extend, but the
  alerts are application heuristics rather than official safety warnings.
- **Partial favourites degradation:** one failed forecast produces a `Weather unavailable` card
  instead of failing the entire dashboard, at the cost of a mixed-success response model.
- **Virtual-thread fan-out:** saved-location forecasts load concurrently with little thread-management
  code; the current single-user scope does not require a configurable concurrency limit.

## Known limitations

- There is no authentication or user model; all favourites belong to one shared demo collection.
- Location search accepts city names only. The UI does not yet expose Open-Meteo's country-code
  filter or support natural-language region queries such as `London Ohio`.
- Open-Meteo returns at most 100 geocoding results and offers no pagination, so matches outside that
  set are unreachable.
- Caffeine caches are process-local, disappear on restart, and are not shared across multiple Spring
  instances.
- Alerts are computed when favourites load. There is no scheduler, push notification, email, or
  official severe-weather feed.
- Units are metric and the interface is English-only.
- Failed favourite mutations roll back safely but do not yet show a toast explaining the failure.
- The application requires an internet connection and has not been packaged as a fully containerised
  production deployment.

## Future extensions

- Add authentication and associate favourites with individual users.
- Expose country refinement or adopt a geocoder designed for richer free-text location search.
- Replace per-instance caches with Redis for a multi-instance deployment.
- Add rate limiting, circuit breaking, metrics, tracing, and cache hit-rate instrumentation.
- Integrate an official severe-weather provider and deliver proactive notifications with a scheduler.
- Add imperial units, localisation, recent-search history, and user preferences.
- Add a mobile/PWA experience with carefully scoped offline behavior.
- Package the frontend, backend, and database as production containers and deploy them with managed
  PostgreSQL and HTTPS.

## Data attribution

Weather forecasts and geocoding data are provided by
[Open-Meteo.com](https://open-meteo.com/) under the
[Creative Commons Attribution 4.0 International licence](https://creativecommons.org/licenses/by/4.0/).
The application derives its alert labels from Open-Meteo forecast data; they are not official weather
warnings and do not imply endorsement by Open-Meteo.
