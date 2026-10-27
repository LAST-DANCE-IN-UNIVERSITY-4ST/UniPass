# Test cases: UNI-50

Spec: `.vibe/UNI-50/SPECS.md` APPROVED.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | Q2 a; nav | screen | STAFF mở shell | Nav có «Mạng lưới» → `/network`; tổng 8 mục STAFF | PASS |
| T2 | Q1 a; §1.1 | screen | Fake `GET /routes` trả `BUS_01`, `METRO_2A` | Bảng tuyến hiện đủ 2 mã | PASS |
| T3 | Q1 a; §1.1 | screen | Fake `GET /stops` có `M2A_02` `zoneCode=RING1` | Bảng điểm hiện `M2A_02` và `RING1` | PASS |
| T4 | Q1 a; §1.1 | screen | Fake `GET /afc-devices` có `GATE-M2A-01` | Bảng thiết bị hiện serial đó | PASS |
| T5 | Q5 a; 04 §1 / UNI-15 | screen | Chọn `METRO_2A`; fake variant OUT: cum `700`, `12500` | Bảng điểm hiện **700** và **12500** | PASS |
| T6 | Q4 a | screen | `GET /routes` networkError | Hiện câu i18n mất mạng | PASS |
| T7 | Q4 a | screen | `GET /routes` fail 500 message server | Hiện đúng message server | PASS |
| T8 | Q1 b; Q2b | screen | Chọn tuyến + điểm + thiết bị | Hiện lựa chọn; không gọi endpoint quẹt | PASS |
| T9 | Q3 a; UNI-44 | function | `isAllowedRoute("/network", "PASSENGER")` | `false` | PASS |
| T10 | Q3 a | function | `isAllowedRoute("/network", "STAFF")` | `true` | PASS |
| T11 | Q7 a | screen | Click hàng `METRO_2A` | Drawer gọi `GET /routes/METRO_2A`, hiện org | PASS |
| T12 | Q7 a | screen | Tra cứu stop `NOPE` | Hiện message 404 server | PASS |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.1 | Fake routes | `listRoutes()` | `routeCode` đúng | `docs/api/do.md` | Path/envelope sai |
| U2 | §1.1 | Fake stops | `listStops()` | Có `zoneCode` | StopResponse | Bỏ zone |
| U3 | §1.1 | Fake devices | `listAfcDevices()` | Có `deviceSerial` | AfcDeviceResponse | Path sai |
| U4 | Q5 a | Fake variant cum 700 | `listVariantStops("METRO_2A","OUT")` | `cumulativeDistanceM === 700` | 04 §1 | Đổi số / path |
| U5 | Q4 a | `ApiError(0,"")` | `networkErrorMessage` | Text mạng i18n | Q4 a | Nuốt lỗi mạng |
| U6 | Q4 a | `ApiError(404,"Không tìm thấy tuyến")` | `networkErrorMessage` | Message server | Q4 a | Che message |
| U7 | Q2 a | — | `getNavItemsForUserType("STAFF")` | 8 href gồm `/network` | Q2 a | Quên nav |
| U8 | Q7 a | Fake `GET /routes/METRO_2A` | `getRoute` | `routeCode` đúng | docs/api/do.md | Path sai |
| U9 | Q7 a | Fake `GET /stops/M2A_02` | `getStop` | `zoneCode` RING1 | docs/api/do.md | Bỏ zone |
| U10 | Q7 a | Fake 404 | `getRoute("NOPE")` | `ApiError` status 404 | ROUTE_NOT_FOUND | Nuốt 404 |

## Unit-test run

| Command | Result |
|---|---|
| `cd frontend && npm test -- tests/unit/network tests/components/network tests/unit/layout/navConfig.test.ts tests/components/layout/SidebarNavigation.test.tsx` | PASS (6 files, 27 tests, sau Q7 a, 2026-10-27) |
