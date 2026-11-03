# Spring integration scenarios (PostgreSQL)

Server tests live under `server/src/test/java/vn/unipass/`.

## Layers for T-rows

| T-row intent | Mechanism |
|---|---|
| Service + DB + transactions | `@SpringBootTest` extending `*ScenarioSupport`, inject `XxxService` |
| HTTP + auth session | Same support + `MockMvc` + `loginAs(user)` cookie |
| HTTP mapping only | `@WebMvcTest` + mocked service (when plan allows) |
| Pure calculator | **U-id** — plain JUnit, no Spring (not this document) |

## Scenario support pattern

Each domain package may define an abstract `*ScenarioSupport` that:

1. Creates a dedicated PostgreSQL database name for tests (e.g. `unipass_*_test`) once per JVM.
2. Points Flyway at that database via `@DynamicPropertySource`.
3. Enables required seed flags via `@TestPropertySource` when the spec needs demo data.
4. Exposes helpers: create passenger/wallet with random ids, `loginAs`, `send(method, path, cookie, body)` for MockMvc.
5. Provides `MutableClock` bean marked `@Primary` for time-based rules (QR TTL, validity windows).

Concrete scenario classes **extend** the support base for that domain — do not copy DB setup into every class.

## Service scenario tests

- Call **public service methods** from `service.impl` interfaces declared in `PLAN.md`.
- Assert:
  - return DTO fields from Expected column,
  - thrown `AppException` / `ErrorCode` for rejections,
  - SQL state via service or `JdbcTemplate` restricted to ids created in the test.
- For concurrency T-rows: `ExecutorService` + `Callable`; assert counts and final invariant from Expected.

## HTTP scenario tests

- Paths in requests: `/api/v1/...` (prefix not duplicated in controllers).
- Login: obtain session cookie via support helper; pass cookie on subsequent requests.
- Assert JSON with `jsonPath` or AssertJ on parsed body: HTTP status, `message`, `data.*`.
- Ownership tests: user A must not access user B’s resources — expect 403/404 per spec.

## PostgreSQL and Flyway

- Tests assume migrations in `server/src/main/resources/db/migration/` applied to the test database.
- Do not add Testcontainers unless step 2 approved it; local/docker PostgreSQL is the project standard (`docker-compose.yml`).
- Append-only tables (ledger): tests add rows; they do not assume an empty table globally.

## Crypto and config in scenarios

- When testing signing/hashing, use **test-only keys** wired through `@TestPropertySource` or support `@TestConfiguration` — not values from a developer’s real `.env`.
- Static T-rows may require grep: no default secrets in `application.properties`, no forbidden literals in `src/main` — record command output in `TEST.md` Result.

## Run

From repo root (recommended):

```bash
scripts/unipass.sh test MyScenarioTest,MyHttpScenarioTest
```

From `server/` with env loaded:

```bash
./mvnw test -Dtest=MyScenarioTest
```

Filter to classes listed in `PLAN.md` during task verify; full suite before merge when the plan says so.
