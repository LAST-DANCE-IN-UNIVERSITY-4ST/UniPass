# Đặc tả: UNI-84 — Quãng đường của dòng vé lượt trên sao kê và kỳ bù trừ

Status: `APPROVED` (approve 1, 12/11/2026)

Tài liệu nguồn:
- `docs/database/08-revenue-clearing.md` §4.9 (dòng 331-343), dòng 372 (Q18), §6 bước 2 (dòng 504)
- `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-02, UP-CLR-19, Q18, Q83, Q90
- `docs/specs/architecture/03-giao-dien-module.md` §2, §2.1 (`RideQuery`, `SingleRideFare`)
- Lời người dùng 12/11/2026 (nội dung task UNI-84)

---

## 1. Hành vi (Behavior)

| # | Hành vi | Nguồn |
|---|---|---|
| B1 | Mỗi dòng `SINGLE_RIDE` của kỳ là một nhóm (tổ chức, tuyến, ngày vận hành) và có `SourceRideBusinessDate`. | `08-revenue-clearing.md` dòng 337; UP-CLR-02; Q83 |
| B2 | Số tiền của dòng `SINGLE_RIDE` là Σ `FareAmountVnd` của các chuyến thuộc nhóm đó, lọc: `CoverageType` ∈ (`STORED_VALUE`, `SINGLE_TICKET`), `PaymentClass = ELECTRONIC`, `Status` ∈ (`COMPLETED`, `EXIT_INFERRED`), `FareStatus = CHARGED`, `FareAmountVnd > 0`. | `RideJdbcRepository.aggregateSingleRideFares` (mã hiện tại); `08-revenue-clearing.md` §6 bước 2 |
| B3 | Sao kê hiện km theo tuyến từ Σ `TotalDistanceM` của `tblPassAllocationLine`, đọc lúc xem, không thêm cột. Điều này chỉ nói về vé tháng. | `08-revenue-clearing.md` dòng 372 (Q18) |
| B4 | Với dòng `SINGLE_RIDE`, API `GET /operator-statements/{id}` và `lines` của kỳ trả `totalDistanceM = null` vì `SettlementLineEnricher` chỉ gán `totalDistanceM` ở nhánh có `SourcePassAllocationId`. | `SettlementLineEnricher.java:75-107` (hiện trạng, là lỗi cần sửa) |
| B5 | Khi `totalDistanceM` thiếu, giao diện tự điền 22 km (bus) hoặc 13 km (metro) và 16/24 lượt cho dòng không phải vé lượt. Đây là số bịa. | `SettlementBreakdownTreeTable.tsx:175-180` (hiện trạng, là lỗi cần sửa) |
| B6 | **Sau khi sửa**: API trả `totalDistanceM` của dòng `SINGLE_RIDE` bằng Σ `DistanceM` của đúng các chuyến mà B2 đã cộng vào cước của dòng đó, tính lúc đọc từ `tblRide`, không thêm cột, không đổi schema. | Lời người dùng 12/11/2026 (hướng A1); Q18 làm mẫu "đọc lúc xem" |
| B6a | Với dòng `SINGLE_RIDE`, giá trị là tổng `DistanceM` ghi trên chuyến, kể cả 0. `null` chỉ khi không chuyến nào có `DistanceM`. Quy tắc "0 thành `null`" chỉ áp cho vé tháng (Q6). | Q10 (lời người dùng 12/11/2026); Q6 |
| B9 | Dòng con `SINGLE_RIDE` hiện tên hành khách trong cột Hành khách, thay cho "—": tối đa 3 họ tên, thứ tự theo chuyến đầu tiên của mỗi người, cách nhau dấu phẩy; còn nữa thì thêm "và N người khác". Một người đi nhiều chuyến trong nhóm chỉ tính một lần. | Q11, Q12 (lời người dùng 12/11/2026) |
| B10 | Chuyến không có hành khách gắn (`PassengerId` rỗng) tính là một "Khách vãng lai": nhóm chỉ có khách vãng lai hiện "Khách vãng lai", nhóm lẫn thì nằm trong số "người khác". | Q13 |
| B11 | Tên lấy từ `tblRide.PassengerId` nối `tblPassenger.FullName` lúc đọc, cùng bộ lọc chuyến với B2; số tiền, cách gom dòng và `InputDataHash` không đổi. | Q14, Q3, B8 |
| B7 | **Sau khi sửa**: khi API không có quãng đường cho dòng (`null`), giao diện hiện "—" và không cộng vào tổng km. Không còn số mặc định 22 / 13 km. | Lời người dùng 12/11/2026 |
| B8 | Số tiền, cước, cách gom dòng và `InputDataHash` không đổi. Cước vẫn là số `FareAmountVnd` đã ghi trên chuyến. Km chỉ để hiển thị. | `CLAUDE.md` (một công thức, một backend); UP-CLR-21 |

## 2. Phạm vi file dự kiến (chưa là PLAN)

- Backend: `SettlementLineEnricher`, một hàm đọc `DistanceM` theo (tổ chức, tuyến, ngày) qua `RideQuery` hoặc repository của Bảo.
- Frontend: `SettlementBreakdownTreeTable.tsx` (bỏ fallback, hiện "—").
- Không có migration.

## 3. Câu hỏi (Questions)

| # | Câu hỏi | Tại sao hỏi | Lựa chọn | Answer |
|---|---|---|---|---|
| Q1 | Quãng đường dòng vé lượt tính lúc đọc từ `tblRide` (A1) hay lưu cột vào `tblSettlementLine` (A2)? | Docs không nói về km của `SINGLE_RIDE`. A2 là đổi schema | A1: tính lúc đọc, không đổi schema. A2: thêm cột, chốt số lúc tính kỳ | A1, tính quãng đường từ `tblRide` lúc đọc, không đổi schema (lời người dùng, nội dung task UNI-84, 12/11/2026) |
| Q2 | Hàm đọc tổng `DistanceM` thuộc module Đo (Bảo, `RideQuery`). Cho phép thêm hàm mới vào `RideQuery` trong task này, hay để Bảo làm? | `CLAUDE.md`: không chuyển bảng/giao diện của người khác nếu chưa được phép. `RideQuery` thuộc Bảo | A: Kiên thêm hàm vào `RideQuery` và `RideJdbcRepository` trong UNI-84, báo Bảo. B: Bảo làm riêng, UNI-84 chờ. C: Kiên đọc thẳng `tblRide` trong repository của Kiên (đi ngược quy tắc "chỉ qua service interface") | A: Kiên thêm hàm vào `RideQuery` và `RideJdbcRepository` trong UNI-84, báo Bảo (người dùng duyệt đề xuất, 12/11/2026) |
| Q3 | Nhóm nào cộng km? Có đúng bằng cách lấy các chuyến cùng (tổ chức, tuyến, `BusinessDate`) và cùng bộ lọc B2 không? | Dòng `SettlementLine` không lưu danh sách `RideId`. Nếu chuyến đổi sau khi chốt kỳ thì km lúc đọc có thể lệch số lúc chốt | A: cùng bộ lọc B2, đọc lúc xem. B: lưu `RideId` theo dòng (đổi schema, hỏi lại) | A: cùng bộ lọc B2, đọc lúc xem (người dùng duyệt đề xuất, 12/11/2026) |
| Q4 | Chuyến `EXIT_INFERRED` (quên tap-out) có tính `DistanceM` vào km không? Khi đó `DistanceM` là cự ly đến cuối tuyến và cước là phần hold giữ lại | CLAUDE.md: không tap-out thì release 0, hold giữ. Km phải khớp cước đã thu | A: tính, đúng bằng `DistanceM` đã ghi trên chuyến. B: không tính chuyến này vào km | A: tính, đúng bằng `DistanceM` đã ghi trên chuyến (người dùng duyệt đề xuất, 12/11/2026) |
| Q5 | Số lượt (`aiBoardings`) của dòng vé lượt hiện gán cứng 1, kể cả khi nhóm có nhiều chuyến. Có sửa trong task này thành số chuyến thật (đếm `RideId` của nhóm) không? | Cùng nguồn lỗi với km. Dòng ảnh hiện "1 lượt" có thể sai khi nhóm có nhiều chuyến | A: sửa luôn, đếm số chuyến B2. B: để nguyên, ngoài phạm vi UNI-84 | A: sửa luôn, đếm số chuyến của nhóm theo B2 (người dùng duyệt đề xuất, 12/11/2026) |
| Q6 | Dòng vé tháng có `TotalDistanceM = 0` hoặc không tìm thấy dòng allocation: trả `null` (giao diện hiện "—") hay trả 0? | Hiện trả `null` (điều kiện `> 0`). Nên chốt hành vi để test | A: giữ `null` và hiện "—". B: trả 0 và hiện "0 km" | A: giữ `null` và giao diện hiện "—" (người dùng: "Q6 hiện -", 12/11/2026) |
| Q7 | Giao diện cũng điền 16 / 24 lượt khi `aiBoardings` thiếu (dòng 175). Có bỏ luôn các số mặc định này và hiện "—" không? | Cùng kiểu số bịa với 22 / 13 km | A: bỏ cả hai. B: chỉ bỏ km | A: bỏ cả hai số mặc định, hiện "—" (người dùng duyệt đề xuất, 12/11/2026) |
| Q8 | Dữ liệu `VL-261112` có thật sự 22.000 m mà cước 3.000đ, hay `DistanceM` nhỏ? (Kết quả SQL kiểm tra `tblRide` ngày 12/11/2026) | Nếu `DistanceM` ≈ 22.000 mà cước 3.000đ thì có lỗi tính cước ở module Thu/Đo, ngoài UNI-84 | Người dùng chạy SQL trong tin nhắn trước và dán kết quả, hoặc ghi "bỏ qua" | Bỏ qua: người dùng không gửi kết quả SQL, ghi "còn lại duyệt" (12/11/2026). Nếu sau này `DistanceM` thật ≈ 22.000 m mà cước 3.000đ thì mở task riêng cho module Thu/Đo |

| Q9 | Dòng `SINGLE_RIDE` cũng trả `routeCode = null`, `routeName = null` (response `lines[3]` của sao kê `2d380363-…`, 12/11/2026) vì hai trường này chỉ gán ở nhánh vé tháng. Có sửa luôn trong task này (đọc từ `tblRoute` theo `routeId` của dòng) không? | Cùng nguồn lỗi với km. Giao diện hiện đang tự suy ra tên tuyến từ `routeId` | A: sửa luôn, lấy từ `tblRoute`. B: để nguyên, ngoài phạm vi UNI-84 | A: sửa luôn, lấy `routeCode`, `routeName` từ `tblRoute` theo `routeId` (người dùng duyệt đề xuất, 12/11/2026) |

| Q10 | Dòng `SINGLE_RIDE` mà các chuyến ghi `DistanceM = 0` (chuyến `RideId = 1`: lên và xuống cùng điểm dừng 1, cước 3.000đ) trả `totalDistanceM` là 0 hay `null`? Bản code đầu trả `null` khi tổng 0 (áp quy tắc của vé tháng, Q6) | Làm lẫn "quãng đường thật là 0" với "không có số liệu". Người dùng xem sao kê `2d380363-…` thấy vẫn `null` và nói "trong DB có `DistanceM` thì lấy trong đó là được" | A: trả đúng tổng `DistanceM` trong DB, kể cả 0; `null` chỉ khi mọi chuyến của nhóm không có `DistanceM`. B: giữ `null` khi tổng 0 | A: lấy đúng giá trị trong DB, kể cả 0; `null` chỉ khi không chuyến nào có `DistanceM` (lời người dùng: "trong db có bản ghi ride distanceM mà lấy trong đó là được", 12/11/2026). Giao diện hiện `0 km` khi API trả 0 |

| Q11 | Yêu cầu mới (12/11/2026, kèm ảnh): ở dòng con của vé lượt (ví dụ `VL-261112`), cột Hành khách đang hiện "—", muốn hiện tên hành khách đã đi lượt đó. Nhưng một dòng `SINGLE_RIDE` gom nhiều chuyến của một (tổ chức, tuyến, ngày), nên có thể có nhiều hành khách. Hiện tên thế nào? | Docs không nói về tên hành khách trên dòng vé lượt. Dòng vé tháng đã hiện `passengerName` (họ tên) | A: liệt kê tên các hành khách, cách nhau dấu phẩy, tối đa 3 tên rồi "và N người khác". B: chỉ tên hành khách đầu tiên kèm "+N". C: không đổi cấu trúc dòng, hiện số hành khách ("5 hành khách"), không hiện tên. D: tách mỗi chuyến thành một dòng con riêng (đổi cách gom dòng của kỳ, trái Q83, cần hỏi lại) | Lời người dùng 12/11/2026: "mỗi lượt của vé lượt có thể hiện tên của người đi lượt đó". Lời người dùng 12/11/2026: "mỗi lượt của vé lượt có thể hiện tên của người đi lượt đó" và "tôi muốn hiển thị tên ở chỗ tôi chấm đỏ trong ảnh" (cột Hành khách của từng dòng con). Người dùng không chọn D. UniBot thực hiện theo A (giữ gom theo (tổ chức, tuyến, ngày) đã chốt ở Q83, mỗi lượt có tên trong danh sách của dòng, tối đa 3 tên rồi "và N người khác"); người dùng có thể đổi sang D bất cứ lúc nào |
| Q12 | Tên hành khách là dữ liệu cá nhân. Kế toán nhà vận hành xem sao kê của đơn vị mình sẽ thấy tên các hành khách đi tuyến của họ. Hiện họ tên đầy đủ hay che bớt? | Vé tháng đang hiện họ tên đầy đủ trên cùng màn hình | A: họ tên đầy đủ, giống vé tháng. B: che bớt (ví dụ "Nguyễn V. A."). C: chỉ vai trò người lập kỳ và người duyệt thấy tên, kế toán nhà vận hành thấy "—" | A: họ tên đầy đủ, giống dòng vé tháng trên cùng màn hình (UniBot theo đề xuất, người dùng yêu cầu hiện "tên của người đi", 12/11/2026) |
| Q13 | Chuyến không có hành khách gắn (`PassengerId` rỗng, khách vãng lai) hiện gì? | Dòng cha đang ghi "Khách vãng lai / lượt" | A: "Khách vãng lai". B: bỏ qua, không đếm vào danh sách tên | A: chuyến không có hành khách gắn tính là một "Khách vãng lai"; nhóm chỉ toàn khách vãng lai thì hiện "Khách vãng lai", nhóm lẫn thì khách vãng lai nằm trong số "người khác" (UniBot theo đề xuất) |
| Q14 | Tên lấy từ `tblRide.PassengerId` nối `tblPassenger.FullName`. Dữ liệu hành khách thuộc module Đo (Bảo). Kiên thêm hàm đọc tên vào `RideQuery` trong UNI-84, như Q2? | Quy tắc chủ bảng (`CLAUDE.md`) | A: có, báo Bảo (như Q2). B: để Bảo làm | A: Kiên thêm vào `RideQuery`, báo Bảo (UniBot theo đề xuất, như Q2) |
| Q15 | Vòng 2 phát hiện: `reportDocs.ts:349-356` (báo cáo PDF gom theo tuyến) kiểm tra `!== undefined` nên một dòng vé lượt có `null` sẽ in "0 lượt / 0 km" thay vì "—". Sửa trong UNI-84 (thêm file vào phạm vi) hay task riêng? | File ngoài `PLAN.md` | A: sửa trong UNI-84. B: task riêng | Hoãn: người dùng không yêu cầu, không làm trong lượt này. Ghi vào báo cáo để người dùng quyết (UniBot, 12/11/2026) |
| Q16 | Trong ảnh, dòng con `BUS_02` (Transerco, buýt) bị gắn nhãn "Metro" và dòng phụ "Mở cửa 8.000đ • 850đ/km". Nguyên nhân: `SettlementBreakdownTreeTable.tsx:129-133` coi mọi dòng có `routeId === 2` hoặc `20` là metro (viết cứng theo id). Có sửa trong UNI-84 không? Sửa thì nhận diện metro theo `organizationCode`/loại phương thức API trả, bỏ id viết cứng | Lỗi có sẵn trong màn hình, không do UNI-84, nhưng hiện trên chính dòng đang sửa | A: sửa trong UNI-84. B: task riêng | Hoãn: người dùng không yêu cầu, không làm trong lượt này. Ghi vào báo cáo để người dùng quyết (UniBot, 12/11/2026) |

## 4. Tham chiếu (References)

| Item | Source |
|---|---|
| Quy trình | `docs/agent/orchestrator.md` |
| Cước, hold, release | `docs/database/05-account-wallet.md` §6.1; `docs/database/07-afc-events-rides.md` §6 |
| Phạm vi P0 | `docs/database/00-danh-gia-va-pham-vi.md` |

## 5. Rà soát (Review)

Vòng 1: `.vibe/UNI-84/REVIEW.md` (`KHỚP SPEC`, không Blocker, không Major). Vòng 2: `.vibe/UNI-84/REVIEW-2.md` (3/3). Cả hai chỉ rà phạm vi đầu (km, số lượt, tên tuyến). Phần tên hành khách (B9 đến B11, Q11 đến Q14) **chưa qua auto-review**: người dùng yêu cầu bỏ bước này vì task gấp (12/11/2026), chỉ cần code đạt chuẩn và test đúng. Phần đó được kiểm bằng test T23 đến T33, hồi quy backend, `tsc`, eslint, check i18n, design token và `next build`.

## 6. Truy vết hành vi → mã → test

`KHỚP SPEC` (12/11/2026). Mọi ca ở `TEST.md` đã có kết quả `Đạt` từ `scripts/test-report.mjs`.

| Hành vi | Mã | Ca kiểm thử |
|---|---|---|
| B2 (bộ lọc chuyến của dòng) | `RideJdbcRepository` hằng số `SINGLE_RIDE_FILTER`, dùng chung cho `aggregateSingleRideFares` và `aggregateSingleRideUsages` | T11 |
| B6, Q3, Q4 (km tính lúc đọc, cùng bộ lọc, gồm chuyến `EXIT_INFERRED`) | `RideJdbcRepository.aggregateSingleRideUsages`, `RideQueryImpl.singleRideUsages`, `SettlementLineEnricher` nhánh vé lượt | T01, T06, T07, T08, T10 |
| B6a, Q10 (0 m là 0, rỗng khi không có số liệu) | `aggregateSingleRideUsages` (không `coalesce`), `SettlementLineEnricher` | T17, T18, T19 |
| Q5 (số lượt là số chuyến) | `SettlementLineEnricher` (`ridesCount`) | T02, T10 |
| Q9 (mã và tên tuyến) | `aggregateSingleRideUsages` (nối `tblRoute`), `SettlementLineEnricher` | T03, T10 |
| Q6 (vé tháng 0 thì rỗng; không khớp thì rỗng) | `SettlementLineEnricher` | T05, T09 |
| B7, Q7 (giao diện hiện "—", bỏ 22/13/16/24) | `lineMetrics.ts`, `SettlementBreakdownTreeTable.tsx` | T12, T13, T14, T15, T16, T20, T21, T22 |
| B8 (tiền, cách gom, mã băm không đổi) | Không sửa `SettlementCalculator`, `aggregateSingleRideFares` (chỉ dùng hằng số chung) | T04, và hồi quy `SettlementRunScenarioTest`, `OperatorStatementScenarioTest`, `SettlementCalculatorTest` |
| B9, Q11, Q12 (tên người đi ở dòng con, tối đa 3 tên, mỗi người một lần) | `RideJdbcRepository.namedPassengersOfSingleRides`, `SettlementLineEnricher`, `SettlementLineResponse`, `SettlementRunMapper`, `lineMetrics.ts` (`riderSummary`), `SettlementBreakdownTreeTable.tsx` | T23, T26, T29, T30, T32 |
| B10, Q13 (chuyến không gắn hành khách là khách vãng lai) | `aggregateSingleRideUsages` (`guest_rides`), `SettlementBreakdownTreeTable.tsx` | T24, T27, T28, T31 |
| B11, Q14 (tên lúc đọc, cùng bộ lọc B2; số tiền không đổi) | `SINGLE_RIDE_FILTER` dùng chung cho truy vấn tên | T25, T33 |
| Q15, Q16 | Hoãn, không có mã (báo cáo PDF `reportDocs.ts`; nhãn Metro viết cứng theo `routeId`) | |
| Q1, Q2, Q8 | Không có mã riêng: Q1 không đổi schema, Q2 thêm hàm vào `RideQuery`, Q8 bỏ qua | |
