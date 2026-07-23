# Frontend Design

Companion to [DESIGN.md](DESIGN.md), [API.md](API.md), [DATA_MODEL.md](DATA_MODEL.md).
Next.js (App Router) + React. Covers routes, page content/states, and the component tree.

**Status:** frontend design complete (Steps 1–4).

---

## 1. Integration — Next.js as a thin BFF

The browser only talks to the **Next.js** origin; a thin catch-all proxy forwards to
Spring Boot server-to-server (`BACKEND_URL`). No browser CORS. Full rationale and the
diagram are in [DESIGN.md §4.1](DESIGN.md). Components stay **client components** (the app
is interactive); we are *not* using React Server Components for data fetching yet — that
is a documented extension.

---

## 2. Routes

| Route | Page | Job |
|---|---|---|
| `/` | search + forecast | **Depth** — search one place, see its full forecast; ⭐ to save |
| `/favourites` | the board | **Breadth** — all saved places at a glance, with **alerts** |

One page *creates* favourites (the ⭐ on a forecast); the other *consumes* them and
surfaces alerts. They link back and forth. A persistent header/nav switches between them.

---

## 3. Page content & states

### `/` — three states
- **Empty** (nothing searched): a prominent search bar + a one-line prompt, and a
  lightweight **"your favourites" quick-pick row** — the saved place *names* as clickable
  chips (no weather, no alerts; purely navigation). Clicking a chip loads that forecast
  (straight to `/forecast` using the stored coords — no typing, no geocoding). No
  favourites yet → a hint: *"Search a city and tap ⭐ to save it."*
- **Loaded** (a place selected): compact search bar on top, then the forecast:
  - location header (label) + **⭐ favourite toggle** (this is where favourites are added)
  - **current** conditions hero (temp, feels-like, condition, humidity, wind, precip)
  - **hourly** strip — next 24 h, horizontal scroll
  - **daily** list — 7 days
- **Loading / error**: skeleton while fetching; clean message if the upstream is down.

### `/favourites` — the board
- Grid of **favourite cards**: label, current temp + condition icon, and any **alert
  badges** (frost / heat / high-wind / heavy-rain / severe), from
  `GET /favourites?expand=weather`.
- Card click → opens that place's full forecast on `/`. Each card has a **remove** control.
- **Partial degradation**: a card whose weather failed still lists the place, marked
  *"weather unavailable"*.
- **Empty state**: *"You haven't saved any places yet"* + a button to go search.

---

## 4. Component tree

### File structure
```
app/
  layout.tsx              root layout — <Header/> nav + providers
  page.tsx                "/"            search + forecast
  favourites/page.tsx     "/favourites"  the board
  api/[...path]/route.ts  the BFF — thin catch-all proxy to Spring Boot
components/                (the tree below)
lib/
  api.ts                  typed fetch wrappers → /api/v1/...
  weatherCodes.ts         WMO code → { label, Tabler icon }
  types.ts                TS types mirroring the API contract
```

### `/` — search + forecast
```
SearchPage (page.tsx)                 holds selected location in state
├─ SearchBar                          onSelect(location)
│  ├─ SearchInput                     debounced text input
│  └─ SuggestionDropdown        [fetch] GET /locations?query=   (as you type)
│     └─ SuggestionItem               one "City, Region, Country"
├─ EmptyState                         shown when nothing is selected
│  └─ FavouriteChips             [fetch] GET /favourites   (names only)
│     └─ FavouriteChip                click → selects that location
└─ ForecastView                 [fetch] GET /forecast?lat&lon   (on select)
   ├─ LocationHeader
   │  └─ FavouriteStar          [mutate] POST / DELETE /favourites
   ├─ CurrentConditions               the hero
   ├─ HourlyStrip → HourCell ×24
   └─ DailyList  → DailyRow ×7
```

### `/favourites` — the board
```
FavouritesPage (favourites/page.tsx)  [fetch] GET /favourites?expand=weather
├─ FavouritesEmptyState               when you have none
└─ FavouriteCard ×N
   ├─ WeatherIcon + current temp
   ├─ AlertBadge ×M                   type/severity → colour + text
   └─ RemoveFavouriteButton     [mutate] DELETE /favourites/{id}
```

### Shared components
- `WeatherIcon` — `code → Tabler icon`; used in current, hourly, daily, cards.
- `AlertBadge` — one alert → coloured pill.
- `Spinner` / `SkeletonForecast` — loading states.
- `ErrorState` — upstream-down / retry message.

### Data-fetching boundaries
| Component | Endpoint | When |
|---|---|---|
| `SuggestionDropdown` | `GET /locations?query=` | debounced, per keystroke |
| `ForecastView` | `GET /forecast?lat&lon` | on selecting a place |
| `FavouriteChips` | `GET /favourites` | home load |
| `FavouritesPage` | `GET /favourites?expand=weather` | favourites load |
| `FavouriteStar` / `RemoveFavouriteButton` | `POST` / `DELETE /favourites` | on toggle |

---

## 5. State & data-fetching

**Data library: SWR.** Caching, request dedup, loading/error flags, and optimistic
mutations out of the box. Used at the data boundary; UI state stays local.

### Server data (SWR cache — client-side, per tab)
One cache entry per request URL:

| SWR key | Holds |
|---|---|
| `/api/v1/favourites` | the favourites list — the **shared** resource |
| `/api/v1/favourites?expand=weather` | the board's enriched cards |
| `/api/v1/forecast?latitude=…&longitude=…` | a forecast, one entry per viewed place |
| `/api/v1/locations?query=…` | suggestions, one entry per distinct query |

What it saves: round-trips to **our own backend** — instant UI on revisit, page switches,
and repeated queries; plus **dedup**, so the star and chips share one favourites request
(which is also what keeps them in sync). Per-tab, cleared on refresh. It does **not** save
Open-Meteo calls — that is Spring's cache (below).

### The shared favourites resource
The ⭐ star, the home chips, and the board all read the `"/api/v1/favourites"` key.
Add/remove uses SWR `mutate()` to **optimistically** update that cached list, fires
`POST`/`DELETE`, then revalidates; on failure it rolls back and shows a message. Shared
cache ⇒ no drift, no prop-drilling, no global state manager.

### Local UI state — plain `useState`
Everything else is local and unshared:
- `SearchPage` — the selected location (`{label, lat, lon}` | null → empty vs forecast).
- `SearchInput` — query string + debounce (~250 ms, min 2–3 chars); the dropdown is SWR
  keyed on the debounced query (identical queries cached, stale ones dropped).
- Dropdown open / highlighted index.

No Redux / global store — SWR (server data) + `useState` (UI state) is the whole model.

### Every fetch handles three outcomes
SWR exposes `data` / `isLoading` / `error`, so each fetch renders **loading**
(skeleton/spinner), **error** (clean retry message), and **empty** (no suggestions / no
favourites) — never happy-path only.

### Two caches, one hierarchy
The **client SWR cache** (this tab) is separate from the **Spring forecast cache**
(server, shared, deferred). Each guards a different hop: SWR spares the browser→backend
call; Spring spares the backend→Open-Meteo call. A refresh empties SWR but Spring still
serves without hitting Open-Meteo; a second user gets nothing from your SWR cache but hits
Spring's warm cache. See [DESIGN.md NFR #5](DESIGN.md).
