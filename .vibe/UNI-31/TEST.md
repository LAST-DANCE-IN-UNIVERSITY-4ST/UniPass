# Test: UNI-31

Không có số tiền mới trong task này (Q2: không đụng `AllocationStatus`, không có cước hay phân bổ). Mọi giá trị mong đợi lấy từ `SPECS.md`, V18 (`ValidityDays` 1/7/30) hoặc chính tham số đầu vào của ca.

## Generated cases

| id | Spec | Kind | Input (việc làm) | Expected | Result |
|---|---|---|---|---|---|
| T1 | 1.2, UP-SALE-09 | function | Mua vé ngày (`MULTI_DAY`), vé ở `ISSUED`. Gọi `activateOnFirstTap(transitAccountId, at)` | `Status = ACTIVE`, `ActivatedAt = at`, `ValidFrom = at`, `ValidTo = at.plusDays(1)` (V18: `MULTI_DAY` ValidityDays=1) | Đạt |
| T2 | 1.2 | function | Mua vé tuần (`MULTI_WEEK`), gọi `activateOnFirstTap` | `ValidTo = at.plusDays(7)` (V18 ValidityDays=7) | Đạt |
| T3 | 1.2 | function | Mua vé tháng (`MULTI_MONTH`), gọi `activateOnFirstTap` | `ValidTo = at.plusDays(30)` (V18 ValidityDays=30) | Đạt |
| T4 | 1.1, 1.3, Q3 | function | Vé vừa phát, còn `ISSUED` (chưa quẹt lần nào). Gọi `isUsable(transitAccountId, at)` | `true` | Đạt |
| T5 | 1.3, Q3 | function | Vé ngày đã `ACTIVE` (T1), gọi `isUsable` với `at2` cùng ngày, trước `ValidTo` | `true` | Đạt |
| T6 | 1.4, Q3 | function | Vé ngày đã `ACTIVE` (T1), gọi `isUsable` với `at2 = ValidTo.plusDays(1)` (sau hạn) | `false` — "vé hết hạn bị từ chối" | Đạt |
| T7 | Q1 (idempotent) | function | Vé đã `ACTIVE` (T1). Gọi `activateOnFirstTap` lần hai với `at2` khác `at` | `Status/ValidFrom/ValidTo` không đổi so với lần gọi đầu; không `AppException` | Đạt |
| T8 | Q3, Q5 | function | Tài khoản không có vé thời gian nào ở `ISSUED`/`ACTIVE` (chưa mua, hoặc vé đã `EXPIRED`/`CANCELLED`/`REFUNDED`/`EXHAUSTED`) | `isUsable` → `false`; `activateOnFirstTap` → `AppException(PASSENGER_TICKET_NOT_USABLE)` | Đạt |
| T9 | Q2 (b) | function | Vé `ACTIVE` (T1) có `ValidTo` đã qua. Gọi `isUsable` | Trả `false`, và đọc lại `tblPassengerTicket` sau khi gọi thấy `Status = EXPIRED` (tự ghi lúc phát hiện, không cần job) | Đạt |
| T10 | Q5 | function | Tài khoản có hai vé: một `ACTIVE` còn hạn (T1, `ValidTo` xa), một `ISSUED` mới mua sau. Gọi `isUsable`/`activateOnFirstTap` | Chọn đúng vé `ACTIVE` còn hạn (hạn xa hơn), không đụng vé `ISSUED` mới | Đạt |
| T11 | 1.4 ("Ví không bị trừ") | function | `grep -n "WalletService\|RideWalletService" server/src/main/java/vn/unipass/service/impl/TicketLifecycleServiceImpl.java` | Không có kết quả — không phụ thuộc ví | Đạt — không có kết quả |
| T12 | Q5 (review F1) | function | Tài khoản có một vé `ACTIVE` đã quá `ValidTo` (chưa bị ai dọn) và một vé `ISSUED` còn dùng được. Gọi `isUsable`/`activateOnFirstTap` | Không bị chặn bởi vé `ACTIVE` đã hết hạn; chọn và kích hoạt đúng vé `ISSUED` | Đạt |
| T13 | Q2 b (review F2) | function | Năm luồng đồng thời gọi `isUsable` trên cùng một vé `ACTIVE` đã quá `ValidTo` | Cả năm luồng trả `false`, không luồng nào ném lỗi hạ tầng (khóa lạc quan tự thử lại); vé cuối cùng là `EXPIRED` | Đạt |
| T14 | Q1, Q2 b (review F2, round 2 G2) | function | Năm luồng đồng thời gọi `activateOnFirstTap` trên cùng một vé `ISSUED` | Cả năm luồng trả cùng `Status/ValidFrom/ValidTo`, không luồng nào ném lỗi hạ tầng; vé cuối cùng là `ACTIVE` | Đạt |

## Unit behaviors

Mỗi hàng là một test trong `TicketLifecycleCalculatorTest` (U1-U10, không Spring, không I/O) hoặc `TicketLifecycleMapperTest` (U11).

| id | Hành vi | Oracle (từ spec) | Lỗi nó bắt | Result |
|---|---|---|---|---|
| U1 | `isUsable(ISSUED, null, bất kỳ at)` | `true` (Q3: chưa quẹt lần nào luôn còn hạn) | Trả `false` sai cho vé chưa kích hoạt | Đạt |
| U2 | `isUsable(ACTIVE, validTo, at)` với `at` không sau `validTo` | `true` (Q3) | So sánh ngày sai hướng | Đạt |
| U3 | `isUsable(ACTIVE, validTo, at)` với `at` sau `validTo` | `false` (Q3) | Không từ chối vé quá hạn | Đạt |
| U4 | `isUsable(status, ..., ...)` với `status` ∈ {`EXPIRED`, `CANCELLED`, `REFUNDED`, `EXHAUSTED`} (bốn id con, một dòng mỗi trạng thái) | `false` (Q3) | Một trạng thái bị bỏ lọt, vẫn trả `true` | Đạt (4/4) |
| U5 | `computeValidTo(validFrom, 1)` (vé ngày) | `validFrom.plusDays(1)` (V18) | Cộng sai số ngày hoặc cộng giờ/phút | Đạt |
| U6 | `computeValidTo(validFrom, 7)` (vé tuần) | `validFrom.plusDays(7)` (V18) | Cộng sai số ngày | Đạt |
| U7 | `computeValidTo(validFrom, 30)` (vé tháng) | `validFrom.plusDays(30)` (V18) | Cộng sai số ngày, hoặc cộng thêm ngày lễ (06 §4.4: không cộng) | Đạt |
| U8 | `pick([ACTIVE còn hạn validTo=xa, ISSUED purchasedAt=mới])` | Chọn hàng `ACTIVE` (Q5) | Chọn nhầm hàng `ISSUED` mới hơn | Đạt |
| U9 | `pick([ISSUED purchasedAt=cũ, ISSUED purchasedAt=mới])` (không có `ACTIVE` còn hạn) | Chọn hàng `ISSUED` có `purchasedAt` gần nhất (Q5) | Chọn hàng cũ hơn | Đạt |
| U10 | `pick([], at)` | `Optional.empty()` (Q3: không có vé nào, không phải lỗi) | Ném lỗi hoặc trả `null` thay vì rỗng | Đạt |
| U11 | `TicketLifecycleMapper.toActivationResult(ticket)` chép `passengerTicketId`, `status`, `validFrom`, `validTo` | Bằng đúng giá trị trên `PassengerTicket` đầu vào, không tính lại | Mất trường hoặc gán nhầm | Đạt |
| U12 | `pick([ACTIVE đã quá ValidTo, ISSUED còn dùng được], at)` (review F1) | Chọn hàng `ISSUED` (Q5: "trong các hàng còn hạn", vé `ACTIVE` quá hạn không tính) | Chọn nhầm vé `ACTIVE` đã hết hạn chỉ vì nó là `ACTIVE` | Đạt |
| U13 | `pick([ACTIVE đã quá ValidTo], at)` khi không có hàng nào khác (review F1, Q2 b) | Vẫn trả hàng `ACTIVE` đó (không phải rỗng), để nơi gọi tự ghi `EXPIRED` | Trả rỗng, khiến vé không bao giờ được dọn | Đạt |

## Unit-test run

Vòng 1 (trước khi sửa F1/F2 ở review): `TicketLifecycleCalculatorTest` 13/13, `TicketLifecycleMapperTest` 1/1, `TicketLifecycleScenarioTest` 10/10, cả bộ 543/543 (người dùng tự chạy). Sau khi `auto-review` phát hiện F1 (Major, `pick` không lọc "còn hạn") và F2 (Major, không bắt lỗi khóa lạc quan đồng thời), sửa mã và thêm T12, T13, U12, U13, chạy lại:

| File | Command | Result | Note |
|---|---|---|---|
| `TicketLifecycleCalculatorTest` | `scripts/unipass.sh test TicketLifecycleCalculatorTest` | 15/15, 0 lỗi | U1-U13 (U4 có 4 biến thể tham số hóa) |
| `TicketLifecycleMapperTest` | `scripts/unipass.sh test TicketLifecycleMapperTest` | 1/1, 0 lỗi | U11 — xác nhận MapStruct sinh mã đúng cho đích là `record` |
| `TicketLifecycleScenarioTest` | `scripts/unipass.sh test TicketLifecycleScenarioTest` | 13/13, 0 lỗi | T1-T10, T12-T14 (T14 thêm sau round 2 G2) |
| Cả bộ | `scripts/unipass.sh test` | 548/548, 0 lỗi, 0 thất bại | Gồm toàn bộ test UNI-24 đến UNI-62 và các lớp test mới của UNI-31 |
