# Plan: UNI-15 — Mạng lưới seed + NetworkQuery

Framework: **Spring Boot** (`unipass-spring-boot`, `unipass-backend`, `unipass-clean-code`)
Spec: `.vibe/UNI-15/SPECS.md` (APPROVED)
Không UI Next.js trong task này.

## 1. Functions

| Name | Spec | Input | Output | Errors |
|---|---|---|---|---|
| `ensureSystemUser` | §1.11, Q-SYS | — | SYSTEM row if missing | — |
| `seedNetworkCatalog` | §1.6–15, Q58, Q-SEED2, Q-DEV2 | — | 5 org, 2 route, 2 variant OUT v1, 18 stop, variant-stops, 4 devices | — |
| `NetworkQuery.distanceMetres` | §1.4, UP-NET-05 | variantId, originStopId, destinationStopId | `int` metres = \|cum↓ − cum↑\| | `ROUTE_NOT_FOUND` / `STOP_NOT_FOUND` if missing on variant |
| `NetworkQuery.zoneCode` | §1.2, UP-NET-02 | stopId | `RING1` \| `OUTSIDE` | `STOP_NOT_FOUND` |
| `NetworkQuery.organizationIdOfRoute` | §1.3, UP-NET-03 | routeId | organizationId | `ROUTE_NOT_FOUND` |
| `listRoutes` / `getRouteByCode` | §1.12, Q-API | — / routeCode | DTO list / one | `ROUTE_NOT_FOUND` |
| `listStops` / `getStopByCode` | Q-API | — / stopCode | DTO | `STOP_NOT_FOUND` |
| `listVariantStops` | Q-API, UP-NET-05 | routeCode, direction | ordered SeqNo + Cum | `ROUTE_NOT_FOUND` |
| `listDevices` | Q-API, Q-DEV | — | device DTOs | — |

Calculator (no I/O): `CumulativeDistanceCalculator.metresBetween(int cumOrigin, int cumDestination)` → `Math.abs` — SPECS §1.4.

## 2. Files to change / create (production only at step 3)

| File | Spec | Action |
|---|---|---|
| `entity/Organization.java`, `Route.java`, `RouteVariant.java`, `Stop.java`, `RouteVariantStop.java` (+ embeddable/id), `AfcDevice.java` | §3 | Create |
| `enums/OrganizationType.java`, `ZoneCode.java`, `RouteStatus.java`, `StopStatus.java`, `DeviceType.java`, `DeviceStatus.java`, `DirectionCode.java` | 02 §4 | Create (string enums) |
| `constant/NetworkSeedConstants.java` | Q58, Q-SEED2, Q-DEV2 | Codes, cum table, serials, SYSTEM UUID |
| `repository/*` for 6 tables | §3 | Create |
| `service/NetworkQuery.java` | §1.12 | Interface |
| `service/impl/NetworkQueryImpl.java` | §1.12 | Impl |
| `service/calculator/CumulativeDistanceCalculator.java` | §1.4 | Pure |
| `service/NetworkCatalogService.java` + `impl/NetworkCatalogServiceImpl.java` | Q-API | Read APIs |
| `controller/NetworkController.java` (or split routes/stops/devices) | Q-API | GET only, authenticated |
| `dto/response/network/*.java` | Q-API | Responses + `@Schema` |
| `database/DataSeeder.java` | Q-SYS, seed | Expand: SYSTEM → orgs → routes/stops/devices idempotent |
| `exception/ErrorCode.java` | — | Reuse `ROUTE_NOT_FOUND`, `STOP_NOT_FOUND`; add `DEVICE_NOT_FOUND` / `VARIANT_NOT_FOUND` if needed |
| `constant/ResponseMessage.java` | — | Success messages for network reads |
| `config/OpenApiConfig.java` | API docs | Tag Network; `2-do` paths `/routes/**`, `/stops/**`, `/afc-devices/**` (or `/network/**`) |
| `config/SecurityConfig.java` | Q-API | Do **not** add network paths to `PUBLIC_API_RESOURCES` (authenticated) |

Không sửa Flyway V03 (đã slim). Không UI frontend.

## 3. Tests (create at step 4 only)

| Kind | File | Command |
|---|---|---|
| Scenario / IT | `server/src/test/java/vn/unipass/network/NetworkSeedIT.java` | `.\mvnw.cmd -pl server test -Dtest=NetworkSeedIT` (from `server/`: `.\mvnw.cmd test -Dtest=NetworkSeedIT`) |
| Unit | `server/src/test/java/vn/unipass/service/calculator/CumulativeDistanceCalculatorTest.java` | `.\mvnw.cmd test -Dtest=CumulativeDistanceCalculatorTest` |
| Unit / service | `server/src/test/java/vn/unipass/service/NetworkQueryTest.java` | `.\mvnw.cmd test -Dtest=NetworkQueryTest` |
| Web slice (optional if PLAN time) | `NetworkControllerTest.java` | `@WebMvcTest` + `@MockitoBean` |

Exact verify command (all this task):

```text
cd server
.\mvnw.cmd test -Dtest=NetworkSeedIT,CumulativeDistanceCalculatorTest,NetworkQueryTest
```

## 4. Overview paths (write at step 4 after tests pass)

| Chapter | Path |
|---|---|
| 1 | `docs/overview/chuong-1-co-so/bao/uni-15-mang-luoi.md` |
| 2 | `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-15-mang-luoi.md` |
| 3 | `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-15-mang-luoi.md` |

Update `docs/overview/00-muc-luc.md`.

## 5. API docs

| Method | Path | Tag | Public? | Business errors |
|---|---|---|---|---|
| GET | `/routes` | Network | No (JWT authenticated) | — |
| GET | `/routes/{routeCode}` | Network | No | `ROUTE_NOT_FOUND` |
| GET | `/routes/{routeCode}/variants/{directionCode}/stops` | Network | No | `ROUTE_NOT_FOUND` |
| GET | `/stops` | Network | No | — |
| GET | `/stops/{stopCode}` | Network | No | `STOP_NOT_FOUND` |
| GET | `/afc-devices` | Network | No | — |

Group: `2-do` Measure. Export at step 4: `node scripts/export-openapi.mjs` → `docs/api/openapi.json`, `docs/api/2-do.md`, `docs/api/README.md`.

## 6. Seed data (literals from Answer)

- Orgs: FMC, SOXD, STC, TRANSERCO, METRO_HN (Q58)
- Routes: BUS_01→TRANSERCO ModeId 1 subsidized; METRO_2A→METRO_HN ModeId 2
- Variants: OUT Version 1; TotalDistanceM 12000 / 12500
- Stops + cum: Q-SEED2 tables
- Devices: GATE-M2A-01, GATE-M2A-12, BUS-VAL-01@BUS01_01, GATE-DEMO@M2A_01 METRO_HN (Q-DEV2)
- SYSTEM UUID `00000000-0000-7000-8000-000000000001`, login `system` (Q-SYS; UP-IAM-26)
