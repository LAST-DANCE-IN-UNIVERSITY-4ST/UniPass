# Test cases: UNI-51

## Generated cases

| Id | Spec | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | Q3, Q5 | function | `listRoutes("", 1, 10)` | page=1 size=10 total≥2 | PASS |
| T2 | Q3 | function | `listRoutes("METRO", …)` | chỉ METRO_2A | PASS |
| T3 | Q3 | function | `listStops("M2A_02", …)` | zone RING1 | PASS |
| T4 | Q3 | function | `listDevices("GATE", …)` | serial GATE | PASS |
| T5 | Q7 a | function | variant `q=La` | cum 700 | PASS |
| T6 | Q5b | function | size=51 | INVALID_KEY | PASS |
| T7 | Q3 | function | page=0 | INVALID_KEY | PASS |
| T8 | Q4 | (debounce unit) | — | xem U7 | PASS (U7) |
| T9 | Q4 | screen | sau 300ms gõ METRO | URL có q=METRO&page=1 | PASS |
| T10 | Q4 | screen | click page 2 | URL có page=2 | PASS |
| T11 | Q6 a | screen | Tra cứu / click hàng | Drawer exact GET | PASS |

## Unit behaviors

| Id | Spec | Then | Result |
|---|---|---|---|
| U1–U6 | Q3/Q5b/Q7 | CatalogPageSupport | PASS |
| U7 | Q4 | debounce 300ms | PASS |
| U1–U4,U8–U10 FE service | paging query | PASS |

## Unit-test run

| Command | Result |
|---|---|
| `.\mvnw.cmd test "-Dtest=CatalogPageSupportTest,NetworkCatalogPagingTest"` | PASS |
| `npm test -- tests/unit/network tests/components/network` | PASS (16) |
| `node scripts/export-openapi.mjs` | wrote docs/api |
