# PLAN: UNI-100 — Module Đo full luồng

Framework: Spring Boot 3.4 (server) + Next.js App Router (frontend). Spec: `.vibe/UNI-100/SPECS.md` §1.

## API docs (step 3 annotations, step 4 export)

| Endpoint | Auth | Tag |
|---|---|---|
| POST `/taps` | Staff session (Q5 a) | Tap |
| GET `/fraud-alerts` | Staff session | Fraud |
| PATCH `/passengers/me/profile` (DOB) | Passenger session | Passenger |

## Backend functions

| Function | Input → Output | Errors | Spec |
|---|---|---|---|
| `TapService.processTap` | TapRequest → TapResponse | QR, wallet, tap pairing | §1.2 A–B |
| `RideQueryImpl.ridesOfTicketInWindow` | ticketId, dates → RouteUsage | — | §1.2 C.14 |
| `EntitlementServiceImpl.hasValidPriorityEntitlement` | passengerId, date → boolean | — | §1.2 C.16 |
| `EntitlementDerivationService.runDaily` | asOf → void | — | Q3 a, UP-PAX-03 |
| `FraudTravelAlertService.checkAfterTap` | medium, taps → optional alert | — | Q1 a |

## Files (production)

**Config:** `config/RideProperties.java`, `application.properties` (env names only)

**Enums:** `CoverageType`, `RideStatus`, `RideFareStatus`, `TapType`, `TapResultCode`, `DistanceSource`

**Domain + JDBC:** `domain/ride/TapRecord.java`, `RideRecord.java`, `TapEventJdbcRepository.java`, `RideJdbcRepository.java`

**Calculator:** `Ring1WaiverCalculator.java`, `RideWeightSnapshotCalculator.java`

**Service:** `TapService.java`, `impl/TapServiceImpl.java`, `impl/RideQueryImpl.java`, `impl/EntitlementServiceImpl.java`, `impl/EntitlementDerivationServiceImpl.java`, `impl/FraudTravelAlertServiceImpl.java`, `PassengerProfileService.java`, `impl/PassengerProfileServiceImpl.java`

**Entity/Repo:** `EntitlementType.java`, `PassengerEntitlement.java`, `FraudAlert.java`, repositories

**Seeder:** `database/EntitlementCatalogSeeder.java` (types + fraud model row 2 if missing)

**DTO/Mapper:** `dto/request/tap/TapRequest.java`, `dto/response/tap/TapResponse.java`, `dto/request/passenger/UpdatePassengerProfileRequest.java`, `dto/response/fraud/FraudAlertResponse.java`, mappers

**Controller:** `TapController.java`, `FraudAlertController.java`, `PassengerProfileController.java`

**Errors:** extend `ErrorCode`, `ResponseMessage` as needed

## Frontend

| File | Spec |
|---|---|
| `frontend/src/app/(dashboard)/card/page.tsx` + `features/card/*` | §1.2 F.22 |
| `frontend/src/features/gate/components/GateContextForm.tsx` + tap panel | §1.2 F.23 |
| `frontend/src/app/(dashboard)/fraud-alerts/page.tsx` + feature | Q2 a |
| `frontend/src/app/(dashboard)/profile/page.tsx` (DOB) | Q3 a |
| `services/tapService.ts`, `fraudAlertService.ts`, i18n keys | i18n rule |

## Tests (step 4)

| File | Command |
|---|---|
| `server/src/test/java/vn/unipass/ride/TapRideScenarioTest.java` | `cd server && .\mvnw.cmd test -Dtest=TapRideScenarioTest` |
| `server/src/test/java/vn/unipass/ride/RideQueryScenarioTest.java` | `-Dtest=RideQueryScenarioTest` |
| `server/src/test/java/vn/unipass/service/calculator/Ring1WaiverCalculatorTest.java` | unit |
| `frontend/src/features/gate/**/*.test.tsx` (Vitest, no Playwright) | Q4 a |

## Overview (step 4, after pass)

- `docs/overview/chuong-1-co-so/bao/uni-100-tap-ride.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-100-tap-ride.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-100-tap-ride.md`

## Metro ví (R1 human 2026-11-02)

Stored-value bus and metro: **FARE_HOLD on tap-in** (fare through end of route); **FARE_RELEASE on tap-out** (actual OD fare; surplus returned). Same pattern as UP-WAL-05/06.

## Schema

No migration. Seeder only.
