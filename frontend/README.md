# Weather App — Frontend

Next.js (App Router) UI and a thin **backend-for-frontend (BFF)** proxy for the weather
app. The browser talks only to this Next.js origin; a catch-all route handler at
[`app/api/[...path]/route.ts`](app/api/[...path]/route.ts) forwards every `/api/v1/*`
request to the Spring Boot backend server-to-server, so there is no browser CORS. See
[`docs/FRONTEND.md`](../docs/FRONTEND.md) for the full design.

## Getting started

The UI needs the Spring backend running (see the root `README`/`CLAUDE.md` — start Postgres
with `docker compose up -d`, then `./mvnw spring-boot:run` from `backend/`). Then:

```bash
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

### Configuration

| Env var | Default | Purpose |
|---|---|---|
| `BACKEND_URL` | `http://localhost:8080` | Origin the BFF proxy forwards to. The default matches the local Spring backend, so no `.env` is needed for local dev. |
| `PROXY_TIMEOUT_MS` | `10000` | How long the BFF waits for the backend before returning `504 UPSTREAM_TIMEOUT`. |

To point at a different backend, set it in `.env.local` (git-ignored):

```
BACKEND_URL=http://localhost:8080
```

## Testing

```bash
npm test          # run the Vitest suite once
npm run test:watch
npm run lint
npx tsc --noEmit  # type-check
```

Tests use **Vitest + React Testing Library + MSW**: MSW mocks the backend at the network
boundary, so the fetch client and the BFF proxy run their real logic against a faked wire.
