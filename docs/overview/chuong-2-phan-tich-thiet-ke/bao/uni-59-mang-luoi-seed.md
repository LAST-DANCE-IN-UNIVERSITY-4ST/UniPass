Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: `.vibe/UNI-59/SPECS.md` APPROVED, PLAN.md

# Chương 2 — Phân tích và thiết kế: Mạng lưới seed (UNI-59)

## 2.1 Yêu cầu chức năng

| UC | Mô tả | Nguồn |
|---|---|---|
| Seed mạng demo | 2 tuyến, 8 điểm, RouteOperator PRIMARY, 1 thiết bị tại BUS_S01 | UP-NET-07, Q4–Q5 |
| Đọc cự ly | `distanceMetres` / `distanceToTerminalMetres` theo SeqNo | UP-NET-05, UNI-58 |
| Đọc vùng / NV | `zoneCode`, `operatorOrganizationId` | UP-NET-02/03 |
| List catalog | GET `/routes`, `/stops`, `/afc-devices` public | Q3 b |
| Không CUD | Không POST/PUT/DELETE catalog | Q1 a |

UP-NET-04 (đổi điểm → variant mới) hoãn (Q2 c).

## 2.2 Nghiệp vụ khóa (Q4)

Buýt OUT: `BUS_S01` 0 m OUTSIDE, `BUS_S02` 6000 m OUTSIDE, `BUS_S03` 15000 m terminal OUTSIDE; `STOP_VD1_01/02` 16000/17000 m RING1. Metro: `METRO_G01/G02/G12` = 0 / 700 / 12500 m OUTSIDE. Seq ngược → `INVALID_STOP_SEQUENCE`.

## 2.3 Phân tích động

Seed chạy khi bật cờ env. Thu/`RideWallet` gọi `NetworkQuery` bean; test ví vẫn `@Primary FakeNetworkQuery`. Cổng demo đọc GET list không đăng nhập.

## 2.4 Lớp thiết kế & CSDL

Entity: `Route`, `RouteVariant`, `Stop`, `RouteVariantStop`, `RouteOperator`, `AfcDevice`. Service: `NetworkQueryImpl`, `NetworkCatalogServiceImpl`. Controller chỉ `@GetMapping`. Bảng mới: `tblRouteOperator` (V19).

**Kết đoạn.** Thiết kế UNI-59 là seed + query đọc; list HTTP phục vụ cổng, không mở CRUD.
