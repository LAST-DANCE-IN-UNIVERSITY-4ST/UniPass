# Delivery: UNI-15

## 1. Task summary

Module Đo — mạng lưới demo:

- Seed idempotent: tài khoản `SYSTEM`, 5 tổ chức (FMC, SOXD, STC, TRANSERCO, METRO_HN), tuyến `BUS_01` + `METRO_2A` (OUT v1), 18 điểm ZoneCode, 4 thiết bị AFC.
- Interface `NetworkQuery`: cự ly tích lũy `|cum↓−cum↑|`, `zoneCode`, `organizationIdOfRoute`.
- REST chỉ đọc (JWT): `/routes`, `/stops`, `/afc-devices` (+ variant stops).
- Overview 3 chương + OpenAPI nhóm `2-do`.

Không làm: UP-NET-04, CRUD admin, UI cổng, token thiết bị.

## 2. Files staged

```text
.vibe/UNI-15/SESSION.md
.vibe/UNI-15/SPECS.md
.vibe/UNI-15/PLAN.md
.vibe/UNI-15/TEST.md
.vibe/UNI-15/DELIVERY.md
server/src/main/java/vn/unipass/constant/NetworkSeedConstants.java
server/src/main/java/vn/unipass/constant/ResponseMessage.java
server/src/main/java/vn/unipass/config/OpenApiConfig.java
server/src/main/java/vn/unipass/controller/NetworkController.java
server/src/main/java/vn/unipass/database/DataSeeder.java
server/src/main/java/vn/unipass/dto/response/network/
server/src/main/java/vn/unipass/entity/Organization.java
server/src/main/java/vn/unipass/entity/Route.java
server/src/main/java/vn/unipass/entity/RouteVariant.java
server/src/main/java/vn/unipass/entity/RouteVariantStop.java
server/src/main/java/vn/unipass/entity/RouteVariantStopId.java
server/src/main/java/vn/unipass/entity/Stop.java
server/src/main/java/vn/unipass/entity/AfcDevice.java
server/src/main/java/vn/unipass/enums/OrganizationType.java
server/src/main/java/vn/unipass/enums/ZoneCode.java
server/src/main/java/vn/unipass/enums/RouteStatus.java
server/src/main/java/vn/unipass/enums/StopStatus.java
server/src/main/java/vn/unipass/enums/DeviceType.java
server/src/main/java/vn/unipass/enums/DeviceStatus.java
server/src/main/java/vn/unipass/enums/DirectionCode.java
server/src/main/java/vn/unipass/repository/OrganizationRepository.java
server/src/main/java/vn/unipass/repository/RouteRepository.java
server/src/main/java/vn/unipass/repository/RouteVariantRepository.java
server/src/main/java/vn/unipass/repository/StopRepository.java
server/src/main/java/vn/unipass/repository/RouteVariantStopRepository.java
server/src/main/java/vn/unipass/repository/AfcDeviceRepository.java
server/src/main/java/vn/unipass/service/NetworkQuery.java
server/src/main/java/vn/unipass/service/NetworkCatalogService.java
server/src/main/java/vn/unipass/service/impl/NetworkQueryImpl.java
server/src/main/java/vn/unipass/service/impl/NetworkCatalogServiceImpl.java
server/src/main/java/vn/unipass/service/calculator/CumulativeDistanceCalculator.java
server/src/test/java/vn/unipass/network/NetworkSeedIT.java
server/src/test/java/vn/unipass/service/NetworkQueryTest.java
server/src/test/java/vn/unipass/service/calculator/CumulativeDistanceCalculatorTest.java
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-15-mang-luoi.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-15-mang-luoi.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-15-mang-luoi.md
docs/api/openapi.json
docs/api/do.md
docs/api/README.md
docs/api/thu.md
docs/api/chia-duyet.md
```

**Chưa stage (ngoài PLAN UNI-15):** Flyway slim V03/V05/V10/V12, docs/database + SRS tinh gọn 26/10, `.gitignore`, `README.md`, `docker/pgadmin/`. Nên commit riêng hoặc gộp thủ công nếu remote chưa có schema slim.

## 3. Commit message

```text
UNI-15: seed mạng lưới demo và NetworkQuery đọc cự ly ZoneCode
```

## 4. Deploy / run

1. Đảm bảo DB đã migrate schema slim (V03…); nếu checksum cũ: drop DB local rồi `docker compose up`.
2. `docker compose --profile api up -d --build`
3. Chờ `http://localhost:8080/actuator/health/readiness`
4. Đăng nhập lấy JWT → `GET {API_BASE_PATH}/routes`, `/stops`, `/afc-devices`
5. Swagger: tag **Network**, nhóm Measure (`2-do`)

## 5. Env names (no values)

`POSTGRES_HOST`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `API_BASE_PATH`, `JWT_SECRET_KEY`, `JWT_ACCESS_TOKEN_EXPIRATION`, `SERVER_PORT`

## 6. Step 4 test results

| Command | Result |
|---|---|
| `.\mvnw.cmd test "-Dtest=CumulativeDistanceCalculatorTest,NetworkQueryTest"` | PASS |
| `.\mvnw.cmd test "-Dtest=NetworkSeedIT"` | PASS (11 tests) |
| `node scripts/export-openapi.mjs` | wrote docs/api |

Verdict SPECS §6: `KHỚP SPEC`.
