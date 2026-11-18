# Danh sách ca kiểm thử: UNI-84

Kết quả: `Chưa test` cho tới step 4. Số mong đợi lấy từ `SPECS.md`; các số mét và số chuyến là đầu vào do ca tự đặt, mong đợi là tổng hoặc số đếm của chính đầu vào đó (B6, Q5). Cước giữ số đã khóa 8.595 (metro 2A, ga 1 → 2, `CLAUDE.md`), không tính lại.

## Generated cases

| ID | Spec | Loại | Đầu vào | Kết quả mong đợi | Kết quả | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T01 | B6, Q3 | function | Dòng `SINGLE_RIDE` (tổ chức 1, tuyến 7, ngày 15/10/2026), `RideQuery` trả một nhóm cùng khóa với `distanceM = 3.500`, `ridesCount = 2` | `totalDistanceM = 3500` | Đạt | SettlementLineEnricherTest#UNI-84 T01 single ride line gets the metres its group&apos;s rides recorded | 12/11/2026 4a5e969 |
| T02 | Q5 | function | Như T01 | `aiBoardings = 2` (không còn là 1 cứng) | Đạt | SettlementLineEnricherTest#UNI-84 T02 single ride line gets the count of its group&apos;s rides, not a fixed 1 | 12/11/2026 4a5e969 |
| T03 | Q9 | function | Như T01, nhóm có `routeCode = "BUS_04"`, `routeName = "Buýt 04 Giáp Bát–Nhổn"` | `routeCode`, `routeName` của dòng đúng hai giá trị đó | Đạt | SettlementLineEnricherTest#UNI-84 T03 single ride line gets the route code and name of its group | 12/11/2026 4a5e969 |
| T04 | B8 | function | Dòng `SINGLE_RIDE` có `amountVnd = 8.595` (khóa 8.595), `RideQuery` trả nhóm có km | `amountVnd` vẫn `8595`; `ticketNo = "VL-261015"` | Đạt | SettlementLineEnricherTest#UNI-84 T04 the amount stays the locked 8,595 and the ticket number stays VL-261015 | 12/11/2026 4a5e969 |
| T05 | Q6 | function | Dòng `SINGLE_RIDE`, `RideQuery` không có nhóm nào khớp | `totalDistanceM = null`, `aiBoardings = null`, không ném lỗi | Đạt | SettlementLineEnricherTest#UNI-84 T05 no matching group leaves metres and rides null and does not throw | 12/11/2026 4a5e969 |
| T17 | Q10, B6a | function | Dòng `SINGLE_RIDE`, nhóm khớp có `ridesCount = 1`, `distanceM = 0` (chuyến lên và xuống cùng điểm dừng) | `totalDistanceM = 0` (không phải `null`), `aiBoardings = 1` | Đạt | SettlementLineEnricherTest#UNI-84 T17 a group whose rides recorded 0 metres gives 0, not null | 12/11/2026 4a5e969 |
| T18 | Q10, B6a | function | Dòng `SINGLE_RIDE`, nhóm khớp có `distanceM = null` (không chuyến nào có `DistanceM`) | `totalDistanceM = null` | Đạt | SettlementLineEnricherTest#UNI-84 T18 a group with no recorded distance has null metres; SingleRideUsageScenarioTest#UNI-84 T18 when no ride of the group recorded a distance the metres are null | 12/11/2026 4a5e969 |
| T19 | Q10 | scenario | Chuyến `STORED_VALUE` `COMPLETED` có `DistanceM = 0` và cước 3.000 | `RideQuery.singleRideUsages` (SQL thật) trả `distanceM = 0` (không phải `null`). Dòng sao kê nhận 0 do T17 kiểm | Đạt | SingleRideUsageScenarioTest#UNI-84 T19 a ride that recorded 0 metres gives 0, not null (boarded and alighted at the same stop) | 12/11/2026 4a5e969 |
| T06 | Q3 | function | Hai dòng `SINGLE_RIDE` khác tuyến cùng ngày, `RideQuery` trả hai nhóm với km khác nhau | Mỗi dòng nhận đúng km của tuyến mình, không lẫn | Đạt | SettlementLineEnricherTest#UNI-84 T06 two routes on one day each get the metres of their own route | 12/11/2026 4a5e969 |
| T07 | Q3 | function | Danh sách có 3 dòng `SINGLE_RIDE` ở 3 ngày khác nhau | `RideQuery.singleRideUsages` được gọi đúng 1 lần với ngày nhỏ nhất và lớn nhất | Đạt | SettlementLineEnricherTest#UNI-84 T07 three single ride lines on three days read RideQuery once over the first to the last day | 12/11/2026 4a5e969 |
| T08 | B6 | function | Danh sách chỉ có dòng vé tháng và dòng `DEDUCTION` | `RideQuery.singleRideUsages` không được gọi; km vé tháng giữ như trước (352.000 m trong ca sẵn có) | Đạt | SettlementLineEnricherTest#UNI-84 T08 lines that are not single rides do not call RideQuery and a pass line keeps its metres | 12/11/2026 4a5e969 |
| T09 | Q6 | function | Dòng vé tháng có `TotalDistanceM = 0` | `totalDistanceM = null` | Đạt | SettlementLineEnricherTest#UNI-84 T09 a pass line whose allocation recorded 0 metres has null metres | 12/11/2026 4a5e969 |
| T10 | B6, Q4 | scenario | Kỳ có chuyến `EXIT_INFERRED` và chuyến `COMPLETED` cùng (tổ chức, tuyến, ngày), đều thỏa B2 | `RideQuery.singleRideUsages` (SQL thật trên PostgreSQL) trả một nhóm có `distanceM` = Σ `DistanceM` của cả hai chuyến (1.000 + 2.500 = 3.500), `ridesCount = 2`, mã và tên tuyến đúng. Phần dòng sao kê nhận các giá trị này do T01 đến T03 kiểm | Đạt | SingleRideUsageScenarioTest#UNI-84 T10 a finished ride and a missed-alight ride of one group add up to their metres and count 2 rides | 12/11/2026 4a5e969 |
| T11 | B2, Q3 | scenario | Cùng nhóm có thêm một chuyến tiền mặt (`PaymentClass = CASH`) và một chuyến `FareStatus = PENDING` | Hai chuyến đó không vào km và không vào số chuyến | Đạt | SingleRideUsageScenarioTest#UNI-84 T11 a cash ride and a ride whose fare is still pending are not counted, and the fare sum covers the same rides | 12/11/2026 4a5e969 |
| T12 | B7, Q7 | function | `lineDistanceKm` với `totalDistanceM = null` / `undefined` | `null`, không có 22 hay 13 | Đạt | UNI-84 lineMetrics T12 lineDistanceKm gives null when the API sent no metres, never 22 or 13 | 12/11/2026 4a5e969 |
| T13 | B7 | function | `lineDistanceKm` với `totalDistanceM = 3500` | `3.5` | Đạt | UNI-84 lineMetrics T13 lineDistanceKm turns 3500 metres into 3.5 km | 12/11/2026 4a5e969 |
| T21 | Q10 | function | `lineDistanceKm` với `totalDistanceM = 0` | `0` (không phải `null`) | Đạt | UNI-84 lineMetrics T21 lineDistanceKm keeps 0 metres as 0, not null | 12/11/2026 4a5e969 |
| T14 | B7, Q7 | function | `sumKnown([10, null, 2.5])` | `12.5`; `sumKnown([null, null])` là `null` | Đạt | UNI-84 lineMetrics T14 sumKnown skips null values and is null when every value is null | 12/11/2026 4a5e969 |
| T15 | B5, B7, Q7 | screen | Mở sao kê có dòng `SINGLE_RIDE` với `totalDistanceM = null` và `aiBoardings = null` | Hai ô hiển thị "—"; tổng của bảng không cộng 22 hay 16 | Đạt | UNI-84 single-ride kilometres on the breakdown table T15 a line without metres and rides shows — and no invented 22 km or 16 rides | 12/11/2026 4a5e969 |
| T16 | B7 | screen | Dòng `SINGLE_RIDE` có `totalDistanceM = 3500`, `aiBoardings = 2` | Ô km hiện `3,5 km` (theo định dạng sẵn có của bảng), ô lượt hiện `2` | Đạt | UNI-84 single-ride kilometres on the breakdown table T16 a line with 3500 metres and 2 rides shows 3,5 km and 2 | 12/11/2026 4a5e969 |
| T20 | Q10 | screen | Dòng `SINGLE_RIDE` có `totalDistanceM = 0`, `aiBoardings = 1` | Ô km hiện `0 km`, không phải "—" | Đạt | UNI-84 single-ride kilometres on the breakdown table T20 a line that recorded 0 metres shows 0 km, not — | 12/11/2026 4a5e969 |
| T22 | B7 | function | `sumKnownKm([10, null, 2.55])` | `12.6` (một chữ số thập phân, bỏ giá trị `null`) | Đạt | UNI-84 lineMetrics T22 sumKnownKm keeps one decimal | 12/11/2026 4a5e969 |
| T23 | B9, Q11 | function | `RideQuery` trả nhóm có 5 chuyến, tên `Nguyễn Văn An`, `Trần Thị Bình`, `Lê Văn Chi`, `passengerCount = 5` | Dòng có `passengerNames` đúng 3 tên đó theo thứ tự và `passengerCount = 5` | Đạt | SettlementLineEnricherTest#UNI-84 T23 single ride line carries the rider names and the rider count of its group | 12/11/2026 4a5e969 |
| T24 | B10, Q13 | function | Nhóm chỉ có khách vãng lai: không tên, `passengerCount = 1` | `passengerNames` rỗng, `passengerCount = 1` | Đạt | SettlementLineEnricherTest#UNI-84 T24 a group of guests only has no names and a rider count of 1 | 12/11/2026 4a5e969 |
| T25 | B9 | function | Dòng vé lượt không khớp nhóm nào; dòng vé tháng | `passengerNames` và `passengerCount` đều `null` | Đạt | SettlementLineEnricherTest#UNI-84 T25 no matching group and a pass line carry no rider figure | 12/11/2026 4a5e969 |
| T26 | B9, Q11, Q14 | scenario | Bốn hành khách trong một nhóm, người thứ nhất đi hai lần (năm chuyến), SQL thật | Ba tên đầu theo chuyến đầu tiên của từng người (mỗi người một lần), `passengerCount = 4`, `ridesCount = 5` | Đạt | SingleRideUsageScenarioTest#UNI-84 T26 four riders, one of them twice: the first three names by first ride, one entry per person, count 4 | 12/11/2026 4a5e969 |
| T27 | B10, Q13 | scenario | Một hành khách có tên và hai chuyến không gắn hành khách | Một tên; `passengerCount = 2` (khách vãng lai tính một người) | Đạt | SingleRideUsageScenarioTest#UNI-84 T27 a named rider and a ride with no passenger: one name, and the guest counts as one more rider | 12/11/2026 4a5e969 |
| T28 | B10, Q13 | scenario | Chỉ có chuyến không gắn hành khách | Không tên; `passengerCount = 1` | Đạt | SingleRideUsageScenarioTest#UNI-84 T28 rides with no passenger only: no names and a rider count of 1 | 12/11/2026 4a5e969 |
| T33 | B2, B11 | scenario | Một hành khách chỉ có chuyến tiền mặt cùng nhóm với một chuyến điện tử | Chỉ người của chuyến điện tử được liệt kê; `passengerCount = 1` | Đạt | SingleRideUsageScenarioTest#UNI-84 T33 a rider whose only ride is a cash ride is not listed | 12/11/2026 4a5e969 |
| T29 | B9, B10 | function | `riderSummary` với 3 tên và `passengerCount = 5`; không tên và `passengerCount = 1`; dòng không có số liệu | `{names: 3 tên, others: 2}`; `{names: [], others: 1}`; `null` | Đạt | UNI-84 lineMetrics T29 riderSummary lists the names and counts the riders not listed; null when the line has no rider figure | 12/11/2026 4a5e969 |
| T30 | B9, Q11 | screen | Dòng vé lượt có tên `An`, `Bình`, `Chi` và `passengerCount = 5` | Cột Hành khách của dòng con hiện `An, Bình, Chi` và `và 2 người khác` | Đạt | UNI-84 single-ride kilometres on the breakdown table T30 a line with three named riders out of five shows the names and 'và 2 người khác' | 12/11/2026 4a5e969 |
| T31 | B10, Q13 | screen | Dòng vé lượt chỉ có khách vãng lai (`passengerNames = []`, `passengerCount = 1`) | Cột Hành khách hiện `Khách vãng lai` | Đạt | UNI-84 single-ride kilometres on the breakdown table T31 a line of guests only shows Khách vãng lai in the rider cell | 12/11/2026 4a5e969 |
| T32 | B9 | screen | Dòng vé lượt có một tên `Nguyễn Văn An`, `passengerCount = 1` | Hiện đúng tên đó, không có chữ "người khác" | Đạt | UNI-84 single-ride kilometres on the breakdown table T32 a line with one named rider shows that name and no 'người khác' | 12/11/2026 4a5e969 |

## Unit behaviors

| ID | Hành vi | Oracle | Lỗi bắt được |
|---|---|---|---|
| UB-01 | Km của dòng vé lượt bằng tổng `DistanceM` của đúng nhóm (tổ chức, tuyến, ngày) | Đầu vào ca tự đặt; mong đợi là tổng, SPECS B6 | Dòng nhận `null`, hoặc nhận km của nhóm khác |
| UB-02 | Số lượt của dòng vé lượt bằng số chuyến của nhóm | Số chuyến đầu vào; SPECS Q5 | `aiBoardings` bị gán cứng 1 |
| UB-03 | Tên tuyến của dòng vé lượt lấy từ nhóm | Giá trị đầu vào; SPECS Q9 | `routeCode` và `routeName` bị `null` |
| UB-04 | Không có nhóm khớp thì để `null`, không bịa số | SPECS Q6 | Giao diện hoặc API điền số mặc định |
| UB-05 | Một lần gọi `RideQuery` cho cả danh sách | SPECS Q3 và quy tắc "không query trong vòng lặp" của backend | N lần gọi cho N dòng |
| UB-06 | Dòng vé tháng và dòng không phải vé lượt không đổi | Ca sẵn có (352.000 m) | Sửa vé lượt làm hỏng vé tháng |
| UB-07 | Tiền của dòng và số cước khóa không đổi | 8.595 (`CLAUDE.md`) | Sửa km làm thay đổi số tiền |
| UB-08 | `lineDistanceKm` trả `null` khi thiếu số liệu, đổi mét sang km không làm tròn tiền | SPECS B7 | Số bịa 22 / 13 quay lại |
| UB-10 | Quãng đường thật bằng 0 khác với không có số liệu | SPECS Q10, B6a | 0 m bị hiển thị như "—" hoặc như số bịa |
| UB-11 | Dòng vé lượt mang tên người đi, mỗi người một lần, thứ tự theo chuyến đầu tiên, tối đa 3 tên, kèm tổng số người | SPECS B9, Q11 | Cột Hành khách của dòng con trống hoặc lặp tên |
| UB-12 | Chuyến không gắn hành khách tính là một khách vãng lai; chuyến bị loại bộ lọc không đưa người vào danh sách | SPECS B10, Q13, B2 | Tên của chuyến tiền mặt hoặc chuyến chưa thu lọt vào sao kê |
| UB-09 | `sumKnown` bỏ giá trị `null`, tất cả `null` thì `null` | SPECS B7 | Tổng km cộng cả số không có |

## Unit-test run

| Lệnh | Kết quả | Ngày |
|---|---|---|
| Backend, từ gốc repo trong PowerShell: `./scripts/unipass-test.ps1 -TestClasses "SettlementLineEnricherTest,SingleRideUsageScenarioTest"` (chạy lại sau yêu cầu tên hành khách) | 17 + 8 test đạt, 0 lỗi (`server/target/surefire-reports`) | 12/11/2026 |
| Backend hồi quy (chạy lại sau khi đổi mapper và truy vấn): `-TestClasses "OperatorStatementScenarioTest,SettlementRunScenarioTest,SettlementCalculatorTest,SettlementApprovalScenarioTest,RideQueryScenarioTest,RideHistoryFilterScenarioTest"` | 46 + 38 + 16 + 32 + 1 + 10 đạt, 0 lỗi | 12/11/2026 |
| Backend hồi quy: `-TestClasses "ClearingSchemaScenarioTest,NotificationSettlementScenarioTest,SettlementApprovalScenarioTest,RideQueryScenarioTest,RideHistoryScenarioTest,RideHistoryFilterScenarioTest"` | 74 + 11 + 32 + 1 + 2 + 10 đạt, 0 lỗi | 12/11/2026 |
| Backend hồi quy: `-TestClasses "TapRideScenarioTest"` | 5 đạt, **1 lỗi** `T6` (NoSuchElementException ở dòng 130: không tìm thấy ga `METRO_G01` trong seed). Không liên quan UNI-84: file test, seeder và tap không nằm trong diff, mã ga còn trong `NetworkDemoSeeder` nhưng seed mạng lưới thật `hanoi-real-network.json` dùng mã khác. Chưa chạy lại trên bản gốc | 12/11/2026 |
| Frontend, PowerShell với `D:` viết hoa: `npx vitest run tests/unit/clearing/lineMetrics.test.ts tests/features/clearing/lineKilometres.test.tsx tests/features/clearing/clearingScenarios.test.tsx tests/unit/i18n` | 22 test đạt, 0 lỗi (gồm test UNI-84, test cũ của màn hình kỳ và từ điển i18n) | 12/11/2026 |
| Frontend toàn bộ: `npm test` | 369 đạt, 11 lỗi ở 10 file auth, entitlement, notifications, recommendations, wallet, `demoStaffEmails`, `navConfig`. Không file nào dùng `SettlementBreakdownTreeTable` hay `lineMetrics`. Chưa chạy lại trên bản gốc | 12/11/2026 |

Ghi chú chạy: script báo exit code 1 vì PowerShell coi cảnh báo Mockito trên stderr là lỗi. Kết quả lấy từ báo cáo surefire của đúng lần chạy, không lấy từ exit code. `TEST.md` được điền bằng `node scripts/test-report.mjs UNI-84 --write` với thư mục surefire chỉ chứa hai lớp UNI-84, để bằng chứng không lẫn test của task khác (T-id trùng nhau giữa các task).
