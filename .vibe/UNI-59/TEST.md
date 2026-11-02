# TEST — UNI-59

Expected metres/money from SPECS Q4 / UNI-27 only.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | 1.6 Q4 | function | Seed bật; đếm stop | 8 điểm; StopCode đúng Q4 | Đạt | NetworkDemoSeederTest#T1 | 02/11/2026 56afc5f |
| T2 | 1.6 Q4 | function | Bus variant | S01=0, S02=6000, S03=15000 OUTSIDE; VD1 RING1 | Đạt | NetworkDemoSeederTest#T2 | 02/11/2026 56afc5f |
| T3 | 1.6 | function | Device demo | Gắn `BUS_S01` OUTSIDE | Đạt | NetworkDemoSeederTest#T3 | 02/11/2026 56afc5f |
| T4 | 1.4 | function | distanceMetres bus S01→S02 | 6000 | Đạt | NetworkDemoSeederTest#T4 | 02/11/2026 56afc5f |
| T5 | 1.4 | function | distanceToTerminalMetres từ S01 | 15000 | Đạt | NetworkDemoSeederTest#T5 | 02/11/2026 56afc5f |
| T6 | 1.4 Q7 | function | fromSeq > toSeq | `INVALID_STOP_SEQUENCE` | Đạt | NetworkDemoSeederTest#T6 | 02/11/2026 56afc5f |
| T7 | 1.2 | function | zoneCode BUS_S01 / STOP_VD1_01 | OUTSIDE / RING1 | Đạt | NetworkDemoSeederTest#T7 | 02/11/2026 56afc5f |
| T8 | 1.3 Q5 | function | operatorOrganizationId bus/metro trong hiệu lực | Transerco / Metro org id | Đạt | NetworkDemoSeederTest#T8 | 02/11/2026 56afc5f |
| T9 | 1.5 Q4 | function | metro G01→G02 / G01→G12 | 700 / 12500 | Đạt | NetworkDemoSeederTest#T9 | 02/11/2026 56afc5f |
| T10 | Q3 | function | GET /routes, /stops, /afc-devices | 200; ≥1 route bus+metro; 8 stops; ≥1 device | Đạt | NetworkCatalogScenarioTest#T10 | 02/11/2026 56afc5f |
| T11 | Q1 | function | Không POST/PUT/DELETE network catalog | Không mapping CUD (kiểm controller chỉ GET) | Đạt | NetworkCatalogScenarioTest#T11 | 02/11/2026 56afc5f |

## Unit behaviors

| Id | Spec | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | 1.4 | Variant bus seed | distance S01→S02 | 6000 | Q4 | Sai cumulative |
| U2 | 1.4 | Variant bus | distanceToTerminal S01 | 15000 | Q4 / UNI-27 | Hold sai |
| U3 | Q7 | Seq 3→1 | distanceMetres | INVALID_STOP_SEQUENCE | UNI-58 Q12 | Abs lặng |
| U4 | 1.2 | Stop VD1 | zoneCode | RING1 | Q4 | Nhầm OUTSIDE |
| U5 | 1.3 | Route bus, hôm nay | operatorOrganizationId | org Transerco | Q5 | Thiếu RouteOperator |

## Unit-test run

| Command | Result |
|---|---|
| `./mvnw.cmd test "-Dtest=NetworkQueryImplTest,NotConnectedNetworkQueryTest,FakeNetworkQueryTest"` (cùng lần chạy T: 23 tests) | Đạt — U1–U5 trong `NetworkQueryImplTest`; NotConnected + Fake smoke |
