# Data Model

Companion to [DESIGN.md](DESIGN.md) and [API.md](API.md).

**What is persisted:** only **favourites**. Weather (geocoding, forecasts, alerts) is
fetched live from Open-Meteo per request and never stored — it goes stale in minutes,
and the planned cache is a short-TTL in-memory cache, not the database.

So the model is: one table + the transient domain records the services pass around.

---

## 1. `favourites` table

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | primary key | app-generated (`UUID.randomUUID()`); opaque, non-enumerable |
| `label` | `VARCHAR(200)` | not null | the resolved display label, e.g. `London, England, United Kingdom` |
| `latitude` | `NUMERIC(9,6)` | not null | exact-precision coordinate (see note) |
| `longitude` | `NUMERIC(9,6)` | not null | exact-precision coordinate |
| `created_at` | `TIMESTAMPTZ` | not null | UTC; set by the app via an injected `Clock` |
| | | **unique `(latitude, longitude)`** | prevents the same place being favourited twice |

**Why `NUMERIC(9,6)` and not `double precision`?** Latitude/longitude here double as a
natural key (the uniqueness constraint). Floating-point equality is fragile;
fixed-precision decimal makes equality exact and predictable. `9,6` covers the full
range (`-180.000000 … 180.000000`) at ~0.11 m resolution — far more than enough. We map
it to a `double` at the domain boundary (the API and domain use `double`).

**Why uniqueness on coordinates (not `label`)?** The same place always resolves to the
same coordinates from Open-Meteo, whereas labels can vary by language/formatting.
Coordinates are the stable identity.

**Why no extra indexes?** The unique constraint already creates an index on
`(latitude, longitude)`. The only query is "list all" on a tiny table — no other index
earns its place yet.

---

## 2. Flyway migration

Schema is owned by **Flyway**, not Hibernate auto-DDL — controlled, versioned, and
reviewable schema changes (what a bank expects).

`src/main/resources/db/migration/V1__create_favourites_table.sql`
```sql
CREATE TABLE favourites (
    id          UUID          PRIMARY KEY,
    label       VARCHAR(200)  NOT NULL,
    latitude    NUMERIC(9,6)  NOT NULL,
    longitude   NUMERIC(9,6)  NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_favourites_coordinates UNIQUE (latitude, longitude)
);
```

**Dependencies:** `flyway-core`, `flyway-database-postgresql` (Flyway 10+ needs the
DB-specific module), `postgresql`, `spring-boot-starter-data-jpa`.

**Config (`application.properties`):**
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/weather
spring.datasource.username=weather
spring.datasource.password=weather
# Flyway owns the schema; Hibernate only validates it matches the entity.
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```
`ddl-auto=validate` is deliberate: Hibernate never creates or alters tables, it only
checks the entity matches the Flyway-built schema — mismatches fail fast at startup.

---

## 3. Persistence mapping (the repository seam)

The core must not import JPA (dependency-inversion rule). So the database boundary is
three small pieces:

```
  domain                         infrastructure (adapter)
  ────────                       ─────────────────────────
  Favourite (record)            FavouriteEntity          @Entity, JPA-mapped
  FavouriteRepository  ◀──impl── JpaFavouriteRepository   maps entity ⇄ domain,
      (port, pure)                   │                    translates DB errors
                                     └── FavouriteJpaRepository  extends JpaRepository
```

**Domain port** (pure — no JPA types):
```java
public interface FavouriteRepository {
    Favourite save(Favourite favourite);          // throws FavouriteExistsException on dup
    List<Favourite> findAll();
    Optional<Favourite> findById(UUID id);
    boolean deleteById(UUID id);                   // false if it didn't exist → 404
}
```

**JPA entity** (infrastructure only):
```java
@Entity
@Table(name = "favourites",
       uniqueConstraints = @UniqueConstraint(
           name = "uq_favourites_coordinates", columnNames = {"latitude", "longitude"}))
class FavouriteEntity {
    @Id private UUID id;
    @Column(nullable = false, length = 200) private String label;
    @Column(nullable = false, precision = 9, scale = 6) private BigDecimal latitude;
    @Column(nullable = false, precision = 9, scale = 6) private BigDecimal longitude;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    // getters, protected no-args ctor for JPA
}
```

**Spring Data repository + adapter** (infrastructure):
```java
interface FavouriteJpaRepository extends JpaRepository<FavouriteEntity, UUID> {}

@Repository
class JpaFavouriteRepository implements FavouriteRepository {
    private final FavouriteJpaRepository jpa;   // injected
    // save(): domain→entity, jpa.save(); catch DataIntegrityViolationException
    //         → throw FavouriteExistsException; then entity→domain
    // findAll()/findById(): jpa call + map entity→domain
    // deleteById(): existsById ? (deleteById, true) : false
}
```

**Duplicate handling is race-safe.** We do *not* "check then insert" (that races under
concurrency). The DB **unique constraint** is the source of truth; the adapter catches
the resulting `DataIntegrityViolationException` and maps it to `FavouriteExistsException`,
which the web layer renders as `409 FAVOURITE_EXISTS`.

**Trade-off:** the port + adapter + entity + Spring-Data-interface is more types than
"just use `JpaRepository` in the service." Justified because the database is a real seam
(the standards' dependency-inversion rule) and it keeps the service unit-testable with a
fake repository. For a genuinely throwaway app you might collapse it; here the seam is
the point being demonstrated.

---

## 4. Transient domain records (not persisted)

The models services pass around in memory. Fields mirror the [API contract](API.md);
these are Java `record`s in the domain layer, decoupled from both the Open-Meteo JSON
(provider DTOs) and the web response DTOs.

| Record | Purpose |
|---|---|
| `Favourite(id, label, latitude, longitude, createdAt)` | a saved favourite (persisted via the mapping above) |
| `GeoLocation(id, name, admin1, country, countryCode, latitude, longitude, timezone, population)` | one geocoding suggestion (nullable admin1/country/…); `label` composed in the service |
| `Forecast(location, units, current, hourly[], daily[])` | a full forecast for a point |
| `CurrentWeather(time, temperature, apparentTemperature, humidity, weatherCode, windSpeed, precipitation)` | current conditions (shared by forecast + favourites view) |
| `HourlyForecast(time, temperature, weatherCode, precipitationProbability)` | one of 24 hourly entries |
| `DailyForecast(date, weatherCode, temperatureMax, temperatureMin, precipitationProbabilityMax, windSpeedMax)` | one of 7 daily entries |
| `Alert(type, severity, date, message)` | one derived alert; `type`/`severity` are enums |
| `FavouriteWeather(favourite, status, current, alerts[])` | an enriched favourite for the dashboard; `status` is `OK`/`UNAVAILABLE` |

Enums: `AlertType {FROST, HEAT, HIGH_WIND, HEAVY_RAIN, SEVERE}`,
`Severity {WATCH, WARNING}`, `FavouriteStatus {OK, UNAVAILABLE}`.

Note: `FavouriteWeather` is *flattened* into the favourite object in the JSON response
(the `?expand=weather` shape) — that flattening is a web-layer mapping concern, not a
domain one.

---

## 5. Testability notes

- `created_at` is set via an **injected `Clock`**, not `Instant.now()` — so tests assert
  timestamps deterministically (NFR: deterministic tests).
- The `FavouriteRepository` **port** lets `FavouriteService` be unit-tested with a fake
  (in-memory) implementation — no database needed for logic tests.
- The `JpaFavouriteRepository` **adapter** is tested against a **real Postgres** via
  Testcontainers — covering the mapping and the duplicate-constraint → exception path.
