# TEST: UNI-100

Command (scenario): `cd server && .\mvnw.cmd test -Dtest=TapRideScenarioTest,RideQueryScenarioTest,Ring1WaiverCalculatorTest`

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | UP-RIDE-04..05; bus 6 km | function | Tap IN stop1, OUT stop2 BUS, wallet 100k | Hold from stop1; release 4050; fare 5700 | Đạt | TapRideScenarioTest#T1 | 02/11/2026 ac2ce6b |
| T2 | UP-RIDE-06 | function | Tap IN only bus | No FARE_RELEASE | Đạt | TapRideScenarioTest#T2 | 02/11/2026 ac2ce6b |
| T3 | UP-RIDE-03 | function | Time pass, IN+OUT metro — kiểm thử thủ công demo vé tháng (UNI-31) | Balance unchanged; ride COMPLETED | Chờ người chạy | ca thủ công/static — không có runner | 02/11/2026 ac2ce6b |
| T4 | UP-RIDE-07; UNI-58 Q5 | function | Bus IN at RING1 stop in window | FareAmountVnd 0, WAIVED | Đạt | TapRideScenarioTest#T4 | 02/11/2026 ac2ce6b |
| T5 | UP-RIDE-02 | function | Same deviceSeq replay | One tap row; no double hold | Đạt | TapRideScenarioTest#T5 | 02/11/2026 ac2ce6b |
| T6 | Locked 8.595; R1 | function | Metro wallet IN G1 OUT G2 | FARE_HOLD then FARE_RELEASE; net debit 8595 VND | Đạt | TapRideScenarioTest#T6 | 02/11/2026 ac2ce6b |
| T7 | RideQuery | function | Ticket with completed rides in window | RouteUsage boardings + distance for allocation | Đạt | RideQueryScenarioTest#T7; e2e/gate-context.spec.ts#T7 /gate shows title and four context selects for staff | 02/11/2026 ac2ce6b |
| T8 | Q1 fraud | function | Two taps &lt; min travel seconds | One tblFraudAlert IMPOSSIBLE_TRAVEL | Đạt | TapRideScenarioTest#T8 | 02/11/2026 ac2ce6b |

## Unit behaviors

| Id | Behavior | Oracle | Bug if missing | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|
| U1 | Ring1 waiver date window | `Ring1WaiverCalculator` true 2026-07-01..2027-06-30 | Wrong free rides | Đạt | Ring1WaiverCalculatorTest#U1 | 02/11/2026 ac2ce6b |
| U2 | Ride weight milli one boarding | Same as `DtiAllocationCalculator.weightMilli(1,700,8000,850)` = 8595000 | DTi wrong | Đạt | Ring1WaiverCalculatorTest#U2 | 02/11/2026 ac2ce6b |

## Screens (Vitest only, Q4 a)

| Id | Spec | Kind | Expected | Result |
|---|---|---|---|---|
| S1 | Gate tap UI | screen | Submit calls POST `/taps` | Đạt (approve ui 2026-11-02) |
