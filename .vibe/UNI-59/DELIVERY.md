# DELIVERY — UNI-59

## 1. Tóm tắt

Bảo-01 mạng lưới P0: migration `tblRouteOperator` (V19), entity/repository tuyến–điểm–thiết bị, seed demo 1 buýt + 1 metro + 8 điểm (Q4: OUTSIDE cho bài 6 km; RING1 sau terminal), `NetworkQueryImpl` (cự ly SeqNo, zoneCode, operatorOrganizationId), GET public `/routes`, `/stops`, `/afc-devices` (không CUD). Overview + `docs/api` nhóm Đo.

## 2. File đã stage

```text
.vibe/UNI-59/PLAN.md
.vibe/UNI-59/SESSION.md
.vibe/UNI-59/SPECS.md
.vibe/UNI-59/TEST.md
.vibe/UNI-59/DELIVERY.md
docs/api/README.md
docs/api/do.md
docs/api/openapi.json
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-59-mang-luoi-seed.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-59-mang-luoi-seed.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-59-mang-luoi-seed.md
server/src/main/java/vn/unipass/config/OpenApiConfig.java
server/src/main/java/vn/unipass/config/SecurityConfig.java
server/src/main/java/vn/unipass/constant/ResponseMessage.java
server/src/main/java/vn/unipass/controller/NetworkCatalogController.java
server/src/main/java/vn/unipass/database/NetworkDemoSeeder.java
server/src/main/java/vn/unipass/dto/response/network/AfcDeviceResponse.java
server/src/main/java/vn/unipass/dto/response/network/RouteResponse.java
server/src/main/java/vn/unipass/dto/response/network/StopResponse.java
server/src/main/java/vn/unipass/entity/AfcDevice.java
server/src/main/java/vn/unipass/entity/Route.java
server/src/main/java/vn/unipass/entity/RouteOperator.java
server/src/main/java/vn/unipass/entity/RouteOperatorId.java
server/src/main/java/vn/unipass/entity/RouteVariant.java
server/src/main/java/vn/unipass/entity/RouteVariantStop.java
server/src/main/java/vn/unipass/entity/RouteVariantStopId.java
server/src/main/java/vn/unipass/entity/Stop.java
server/src/main/java/vn/unipass/exception/ErrorCode.java
server/src/main/java/vn/unipass/repository/AfcDeviceRepository.java
server/src/main/java/vn/unipass/repository/RouteOperatorRepository.java
server/src/main/java/vn/unipass/repository/RouteRepository.java
server/src/main/java/vn/unipass/repository/RouteVariantRepository.java
server/src/main/java/vn/unipass/repository/RouteVariantStopRepository.java
server/src/main/java/vn/unipass/repository/StopRepository.java
server/src/main/java/vn/unipass/service/NetworkCatalogService.java
server/src/main/java/vn/unipass/service/NetworkQuery.java
server/src/main/java/vn/unipass/service/impl/NetworkCatalogServiceImpl.java
server/src/main/java/vn/unipass/service/impl/NetworkQueryImpl.java
server/src/main/java/vn/unipass/service/impl/NotConnectedNetworkQuery.java
server/src/main/resources/application.properties
server/src/main/resources/db/migration/V19__route_operator.sql
server/src/test/java/vn/unipass/network/NetworkCatalogScenarioTest.java
server/src/test/java/vn/unipass/network/NetworkDemoSeederTest.java
server/src/test/java/vn/unipass/network/NetworkScenarioSupport.java
server/src/test/java/vn/unipass/service/impl/NetworkQueryImplTest.java
server/src/test/java/vn/unipass/service/impl/NotConnectedNetworkQueryTest.java
server/src/test/java/vn/unipass/wallet/FakeNetworkQuery.java
server/src/test/java/vn/unipass/wallet/FakeNetworkQueryTest.java
```

UNI-58 (docs/contract) còn untracked/unstaged — không nằm trong commit này.

## 3. Commit message đề xuất

```text
UNI-59: seed mạng demo và NetworkQuery thật (cự ly, zone, nhà vận hành)
```

## 4. Chạy / deploy

1. `docker compose up -d postgres mailpit`
2. Flyway áp `V19` khi start server
3. Đặt `SEED_NETWORK_DEMO=true` trong `.env` rồi start Spring Boot (seed 1 lần khi chưa có `BUS_S01`)
4. Kiểm: `GET /api/v1/routes`, `/stops`, `/afc-devices`

## 5. Biến môi trường (tên)

| Tên | Vai trò |
|---|---|
| `SEED_NETWORK_DEMO` | `true` → chạy `NetworkDemoSeeder` |

## 6. Kết quả test (bước 4)

| Lệnh | Kết quả |
|---|---|
| `./mvnw.cmd test "-Dtest=NetworkQueryImplTest,NetworkCatalogScenarioTest,NetworkDemoSeederTest,NotConnectedNetworkQueryTest,FakeNetworkQueryTest"` | 23 tests, Failures: 0 |
| T1–T11 | Đạt (`test-report.mjs --check` ok) |
| U1–U5 | Đạt (`NetworkQueryImplTest`) |

## 7. Thay đổi thiết kế cần báo team

Không có (không drop/rename/move cột). Thêm bảng P0 `tblRouteOperator` bằng migration mới V19 (Q6).
