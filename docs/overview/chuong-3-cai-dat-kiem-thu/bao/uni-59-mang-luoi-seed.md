Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: `.vibe/UNI-59/TEST.md`, PLAN.md

# Chương 3 — Cài đặt và thử nghiệm: UNI-59

## 3.1 Kiến trúc

Controller → NetworkCatalogService → repository; `NetworkQueryImpl` → `RouteVariantStop` / `Stop` / `RouteOperator` repositories. Seed: `NetworkDemoSeeder` (`@Order(40)`).

## 3.2 Cài đặt Server API

- `GET /routes`, `GET /stops`, `GET /afc-devices` (public, tag Network, nhóm OpenAPI `2-do`).
- Env: `SEED_NETWORK_DEMO` → `unipass.seed.network-demo.enabled`.

## 3.3 Cài đặt Client UI

Không có trong task này.

## 3.4 Test cases

| Id | Việc | Kết quả |
|---|---|---|
| T1 | 8 điểm, mã Q4 | Đạt |
| T2 | Cumulative + Zone buýt | Đạt |
| T3 | Device tại BUS_S01 OUTSIDE | Đạt |
| T4 | distance S01→S02 = 6000 | Đạt |
| T5 | distanceToTerminal S01 = 15000 | Đạt |
| T6 | Seq ngược → INVALID_STOP_SEQUENCE | Đạt |
| T7 | zoneCode OUTSIDE / RING1 | Đạt |
| T8 | Operator Transerco / Metro | Đạt |
| T9 | Metro 700 / 12500 | Đạt |
| T10 | GET catalog 200 | Đạt |
| T11 | Không CUD | Đạt |
| U1–U5 | NetworkQueryImpl Mockito | Đạt |

Lệnh: `./mvnw.cmd test "-Dtest=NetworkQueryImplTest,NetworkCatalogScenarioTest,NetworkDemoSeederTest,NotConnectedNetworkQueryTest,FakeNetworkQueryTest"` → Tests run: 23, Failures: 0 (02/11/2026).

## 3.5 Giao diện kết quả

Không màn hình. Swagger nhóm Measure hiển thị tag Network.

**Kết đoạn.** Seed Q4 và `NetworkQuery` thật đã khớp TEST.md; sẵn sàng dán khi `approve 4`.
