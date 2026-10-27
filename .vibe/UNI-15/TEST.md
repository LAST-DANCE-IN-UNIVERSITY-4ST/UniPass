# Test cases: UNI-15

Spec: `.vibe/UNI-15/SPECS.md`. Result empty until step 4.

## Generated cases

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | UP-NET-07, Q-SEED2 | function | After DataSeeder | 1 route `BUS_01`, 1 route `METRO_2A` | PASS |
| T2 | UP-NET-07, Q-SEED2 | function | Count stops | 18 unique StopCode | PASS |
| T3 | UP-NET-02, Q-SEED2 | function | Read `M2A_01`, `BUS01_01` | ZoneCode `RING1` | PASS |
| T4 | UP-NET-05, Q-SEED2, 04 §1 | function | NetworkQuery distance M2A_01→M2A_02 on METRO_2A OUT | **700** m | PASS |
| T5 | UP-NET-05, Q-SEED2, 04 §1 | function | NetworkQuery distance M2A_01→M2A_12 on METRO_2A OUT | **12500** m | PASS |
| T6 | UP-NET-05, Q-SEED2 | function | NetworkQuery distance BUS01_01→BUS01_04 on BUS_01 OUT | **6000** m (cum 6000 − 0) | PASS |
| T7 | UP-NET-03, Q58 | function | NetworkQuery organizationIdOfRoute(`BUS_01`) | OrganizationCode `TRANSERCO` | PASS |
| T8 | UP-NET-03, Q58 | function | NetworkQuery organizationIdOfRoute(`METRO_2A`) | OrganizationCode `METRO_HN` | PASS |
| T9 | Q58 | function | Count organizations | 5 codes FMC, SOXD, STC, TRANSERCO, METRO_HN; no org named SYSTEM | PASS |
| T10 | Q-SYS | function | SYSTEM user | UUID `00000000-0000-7000-8000-000000000001`, UserType SERVICE, PasswordHash null | PASS |
| T11 | Q-DEV2 | function | Devices | Serials GATE-M2A-01, GATE-M2A-12, BUS-VAL-01, GATE-DEMO; GATE-DEMO org METRO_HN stop M2A_01; BUS-VAL-01 stop BUS01_01 | PASS |
| T12 | Q-VAR | function | Variants | Each route one OUT Version 1; TotalDistanceM bus 12000, metro 12500 | PASS |
| T13 | Q-API | function | GET `/routes` without auth | 401 | PASS |
| T14 | Q-API | function | GET `/stops/{stopCode}` M2A_02 with auth | 200, ZoneCode RING1 | PASS |

## Unit behaviors

| Id | Spec section | Given | When | Then | Oracle | Catches |
|---|---|---|---|---|---|---|
| U1 | §1.4 UP-NET-05 | cumOrigin=0, cumDestination=700 | `metresBetween` | 700 | SPECS §1.9 / Q-SEED2 / 04 §1 | Signed subtraction without abs; using wrong endpoints |
| U2 | §1.4 | cumOrigin=700, cumDestination=0 | `metresBetween` | 700 | SPECS §1.4 abs | Direction-dependent distance |
| U3 | §1.4 Q-SEED2 | cumOrigin=0, cumDestination=12500 | `metresBetween` | 12500 | Q-SEED2 / 04 §1 | Wrong end-of-line cum |
| U4 | §1.4 Q-SEED2 | cumOrigin=0, cumDestination=6000 | `metresBetween` | 6000 | Q-SEED2 bus BUS01_04 | Bus hold distance wrong for later task |
| U5 | UP-NET-02 | Stop seeded RING1 | `zoneCode` | `RING1` | SPECS §1.2 | Defaulting all OUTSIDE |
| U6 | UP-NET-03 Q58 | Route BUS_01 | `organizationIdOfRoute` | id of TRANSERCO | Q58 | Hard-coded org or Metro on bus |

## Unit-test run

| Command | Result |
|---|---|
| `.\mvnw.cmd test "-Dtest=CumulativeDistanceCalculatorTest,NetworkQueryTest"` | PASS (U1–U6 + T4/T5 mocks) |

## Scenario run

| Command | Result |
|---|---|
| `.\mvnw.cmd test "-Dtest=NetworkSeedIT"` (env from `.env`) | PASS — Tests run: 11, Failures: 0 |
