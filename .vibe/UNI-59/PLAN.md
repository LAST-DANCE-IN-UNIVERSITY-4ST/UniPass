# PLAN — UNI-59 Bảo-01: Mạng lưới + seed

Spec: `.vibe/UNI-59/SPECS.md` APPROVED (`approve 1` 2026-11-02)
Framework: **Spring Boot 3.4** (`unipass-spring-boot`, `unipass-backend`, `unipass-clean-code`)
Mode: UniBot `auto`

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 a | Không CRUD CUD; seed + NetworkQuery + GET list |
| Q2 c | UP-NET-04 hoãn |
| Q3 b | GET read-only routes / stops / devices (public cho demo cổng) |
| Q4 | 8 điểm; bảng mét SPECS Answer |
| Q5 | PRIMARY Transerco–buýt, Metro–metro; ValidFrom = ngày seed; ValidTo = +6 tháng |
| Q6 | Migration mới `V19__route_operator.sql` |
| Q7 | Mở rộng `NetworkQuery` in-place; `AppException` + ErrorCode |

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `NetworkQuery.distanceMetres` | variantId, fromSeq, toSeq | int metres; `INVALID_STOP_SEQUENCE` 422; `ROUTE_VARIANT_STOP_NOT_FOUND` 404 | 1.4, Q7 |
| `NetworkQuery.distanceToTerminalMetres` | variantId, fromSeq | int; same errors + no terminal → 404 | 1.4 |
| `NetworkQuery.zoneCode` | stopId | `RING1`\|`OUTSIDE`; `STOP_NOT_FOUND` | 1.2 |
| `NetworkQuery.operatorOrganizationId` | routeId, onDate | int orgId; `ROUTE_OPERATOR_NOT_FOUND` 404 | 1.3 |
| `NetworkCatalogService.listRoutes/Stops/Devices` | — | list DTOs | Q3 b |
| `NetworkDemoSeeder.run` | env flag | seed 1 bus + 1 metro + 8 stops + operators + device at BUS_S01 | 1.6, Q4 |

## 3. Files

| Path | Action |
|---|---|
| `server/.../db/migration/V19__route_operator.sql` | Create `tblRouteOperator` |
| `entity/Route.java`, `RouteVariant.java`, `Stop.java`, `RouteVariantStop.java`, `RouteOperator.java`, `AfcDevice.java` (+ id embeddables) | New |
| `repository/*` for above | New |
| `service/NetworkQuery.java` | Add `zoneCode`, `operatorOrganizationId` |
| `service/impl/NetworkQueryImpl.java` | New `@Service` bean |
| `service/impl/NotConnectedNetworkQuery.java` | Implement 2 method mới (refuse) |
| `test/.../FakeNetworkQuery.java` | Stub 2 method mới |
| `service/NetworkCatalogService.java` + `impl` | List read-only |
| `controller/NetworkCatalogController.java` | GET `/routes`, `/stops`, `/afc-devices` |
| `dto/response/network/*` | List item DTOs |
| `database/NetworkDemoSeeder.java` | Seed khi `SEED_NETWORK_DEMO=true` |
| `exception/ErrorCode.java` | `INVALID_STOP_SEQUENCE`, `ROUTE_VARIANT_STOP_NOT_FOUND`, `ROUTE_OPERATOR_NOT_FOUND` |
| `constant/ResponseMessage.java` | list success messages |
| `config/SecurityConfig.java` | public `/routes/**`, `/stops/**`, `/afc-devices/**` |
| `config/OpenApiConfig.java` | Tag Network |
| Tests: `NetworkQueryImplTest.java`, `NetworkCatalogScenarioTest.java` (or similar) | Step 4 |
| Overview 3 files `docs/overview/.../bao/uni-59-mang-luoi-seed.md` | Step 4 |

## 4. API docs

| Method | Path | Tag | Public | Errors |
|---|---|---|---|---|
| GET | `/routes` | Network | yes | — |
| GET | `/stops` | Network | yes | — |
| GET | `/afc-devices` | Network | yes | — |

Group `2-do`. Export `docs/api/` at step 4.

## 5. Overview paths

- `docs/overview/chuong-1-co-so/bao/uni-59-mang-luoi-seed.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-59-mang-luoi-seed.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-59-mang-luoi-seed.md`

## 6. Test command

```text
cd server && ./mvnw.cmd test "-Dtest=NetworkQueryImplTest,NetworkCatalogScenarioTest,NetworkDemoSeederTest,NotConnectedNetworkQueryTest,FakeNetworkQueryTest"
```

(Windows). Include regression if FakeNetworkQuery signature breaks wallet: add `RideWalletScenarioTest` filter only if needed.

## 7. Env

`SEED_NETWORK_DEMO` (boolean) — names only in DELIVERY.
