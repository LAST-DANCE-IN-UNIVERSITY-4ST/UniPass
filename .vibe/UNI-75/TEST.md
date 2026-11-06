# TEST: UNI-75

Mọi số liệu kỳ vọng lấy từ `SPECS.md` (các Answer "theo đề xuất") — không có công thức giá/phân bổ mới nên không cần trích số liệu khóa (8.595/18.625/4.000/216.585+83.415).

## Generated cases (T) — chạy qua HTTP thật, backend + frontend

| # | Màn/API | Input | Expected | Spec | Result |
|---|---|---|---|---|---|
| T1 | `POST /passenger-tickets/{id}/cancel` | Vé `ISSUED`, `AllocationStatus=NOT_REQUIRED`, của đúng người gọi | 200; `tblPassengerTicket.Status=CANCELLED`; `tblLedgerEntry` có dòng `REFUND` chiều `CR` đúng `PricePaidVnd`; `tblPayment` có dòng `purpose=REFUND, direction=OUT, status=SUCCEEDED, amountVnd=PricePaidVnd`; số dư ví tăng đúng `PricePaidVnd` | SPECS Q1, Q2 | Đạt — `TicketCancelScenarioTest.t1_cancelRefundsInFull` |
| T2 | `POST /passenger-tickets/{id}/cancel` | Vé `ACTIVE` (đã kích hoạt) | 409 `TICKET_NOT_CANCELLABLE` | SPECS Q2 | Đạt — `t2_activeTicketNotCancellable` |
| T3 | `POST /passenger-tickets/{id}/cancel` | Vé `ISSUED` nhưng `AllocationStatus=FINALIZED` | 409 `TICKET_ALLOCATION_LOCKED` | SPECS Q3 | Đạt — `t3_allocationLockedTicketNotCancellable` |
| T4 | `POST /passenger-tickets/{id}/cancel` | Vé của tài khoản khác | 404 `PASSENGER_TICKET_NOT_FOUND` (không lộ vé người khác tồn tại) | SPECS Q4 | Đạt — `t4_notOwnTicketNotFound` |
| T5 | `POST /passenger-tickets/{id}/cancel` | Gọi lại đúng `Idempotency-Key` sau khi đã hủy thành công | 200, trả lại đúng kết quả cũ, **không** tạo thêm dòng `REFUND` thứ hai (đếm số dòng ledger trước/sau bằng nhau) | SPECS Q1 (áp dụng mẫu chống nạp đôi UNI-72) | Đạt — `t5_sameKeyReplaysInsteadOfDoubleRefunding` |
| T6 | `POST /passenger-tickets/{id}/cancel` | Gọi lại với `Idempotency-Key` khác sau khi đã `CANCELLED` | 409 `TICKET_NOT_CANCELLABLE` (trạng thái đã đổi, không hoàn đôi) | SPECS Q1, Q2 | Đạt — `t6_secondCancelWithDifferentKeyRefused` |
| T7 | `POST /wallets/{id}/pin` | Chưa có PIN, `newPin=123456` | 200, `GET /wallets/{id}/pin` sau đó trả `isSet=true` | SPECS Q8 | Đạt — `WalletPinScenarioTest.t7_firstPinSetNeedsNoCurrent` |
| T8 | `POST /wallets/{id}/pin` | Đã có PIN, `currentPin` sai | 400 `CURRENT_PIN_INCORRECT` | SPECS Q8 | Đạt — `t8_wrongCurrentPinRefused` |
| T9 | `POST /wallets/{id}/top-up` | Chưa từng đặt PIN, body có `pin="123456"` | 409 `WALLET_PIN_NOT_SET` | SPECS Q8, Q9 | Đạt — `t9_topUpWithoutPinSetRefused` |
| T10 | `POST /wallets/{id}/top-up` | Đã đặt PIN, body `pin` sai | 400 `WALLET_PIN_INCORRECT`; `tblWalletPin.FailedAttempts` tăng 1 | SPECS Q8 | Đạt — `t10_wrongPinOnTopUpRefused` |
| T11 | `POST /wallets/{id}/top-up` | Sai PIN liên tiếp đủ 5 lần, lần thứ 6 gửi đúng PIN | 409 `WALLET_PIN_LOCKED` (vẫn khóa dù PIN đúng) | SPECS Q8 (khóa 15 phút sau 5 lần sai) | Đạt — `t11_fiveWrongPinsLockTheWallet` (xác nhận cả bộ đếm khóa thật sự hoạt động sau khi vá lỗi `REQUIRES_NEW` tự gọi không qua proxy) |
| T12 | `POST /wallets/{id}/top-up` | PIN đúng, `amountVnd=50000` | 200, số dư tăng đúng 50.000đ (hành vi idempotency giữ nguyên như UNI-72) | SPECS Q9 | Đạt — `t12_correctPinSucceedsAndResetsFailedAttempts` |
| T13 | `POST /wallets/{id}/top-up` | `amountVnd=9000` (dưới tối thiểu 10.000) | 400 | SPECS Q10 | Đạt — `WalletTopUpScenarioTest.t18_amountIsBoundedAndMustBeAMultipleOf1000` |
| T14 | `POST /wallets/{id}/top-up` | `amountVnd=10500` (không phải bội số 1.000) | 400 | SPECS Q10 | Đạt — `t18_amountIsBoundedAndMustBeAMultipleOf1000` |
| T15 | `POST /wallets/{id}/top-up` | `amountVnd=20000001` (vượt tối đa 20.000.000) | 400 | SPECS Q10 | Đạt — `t18_amountIsBoundedAndMustBeAMultipleOf1000` |
| T18 | `POST /wallets/{id}/top-up` | Thiếu trường `pin` trong body (`{"amountVnd": 10000}`) | 400 `PIN_FORMAT_INVALID` (không phải 500) | REVIEW.md R1 (Major, vá sau round 1) | Đạt — `WalletPinScenarioTest.t13_missingPinOnTopUpRejectedAsBadRequest` |
| T19 | `POST /wallets/{id}/pin` | Thiếu trường `newPin` trong body | 400 `PIN_FORMAT_INVALID` (không phải 500) | REVIEW.md R1 (Major, vá sau round 1) | Đạt — `t14_missingNewPinOnSetRejectedAsBadRequest` |
| T16 | `GET /rides/mine` | Tài khoản có N chuyến `COMPLETED` | 200, danh sách N phần tử, sắp xếp `BoardedAt` mới nhất trước, đủ trường tuyến/ga/giờ/cước | SPECS Q7 | Đạt — `RideHistoryScenarioTest.t16_listsOwnRidesNewestFirst` |
| T17 | `GET /rides/mine` | Tài khoản chưa có chuyến nào | 200, danh sách rỗng (không lỗi) | SPECS Q7 | Đạt — `t17_noRidesYetReturnsEmptyList` |
| S1 | Màn Ví điện tử | Mở lần đầu, chưa đặt PIN | Hiện banner `HeroBanner` theo thiết kế mới; bấm "Nạp tiền" → bắt đặt PIN trước khi nhập số tiền | SPECS Q9, Q12 | Đạt — `WalletTopUpForm.tsx` nhánh "chưa có PIN" render `WalletPinSetupForm`; `WalletTopUpForm.test.tsx` ca "PIN-not-set-shows-setup-prompt" |
| S2 | Màn Ví điện tử | Đã có PIN, nạp 50.000đ | Modal nhập PIN 6 số kiểu MoMo (`Input.OTP`) hiện ra trước khi gửi API | SPECS Q9 | Đạt — `WalletTopUpForm.test.tsx` ca "submit-with-PIN" |
| S3 | Màn Vé của tôi | Vé `ISSUED` | Hiện nút "Hủy vé"; bấm → `Popconfirm` ghi rõ số tiền hoàn → hủy thành công cập nhật trạng thái tại chỗ | SPECS Q2 | Đạt — đọc code `MyTicketsList.tsx` (nút chỉ render khi `status==="ISSUED"`, `Popconfirm` có số tiền); người dùng duyệt `approve ui` |
| S4 | Màn Vé của tôi | Vé `ACTIVE`/`EXPIRED` | Không hiện nút "Hủy vé" | SPECS Q2 | Đạt — cùng điều kiện render trên, duyệt `approve ui` |
| S5 | Màn Lịch sử chuyến đi | Có dữ liệu `tblRide` | Thay placeholder "Đang phát triển" bằng danh sách thật theo thiết kế mới | SPECS Q7, Q12 | Đạt — `/history` render `RideHistoryList`, gọi `GET /rides/mine` (xác nhận API qua `RideHistoryScenarioTest` T16/T17), duyệt `approve ui` |
| S6 | Màn Chốt kỳ bù trừ (`/settlement`) | Người dùng có quyền `SETTLEMENT:RUN` | Thay `PagePlaceholder` bằng `SettlementJobsPanel`: danh sách kỳ, nút Tính toán/Tính lại theo đúng trạng thái | SPECS Q5, Q6 | Đạt — đọc code `settlement/page.tsx` + `SettlementJobsPanel.tsx`, duyệt `approve ui` |
| S7 | Màn Chốt kỳ bù trừ (`/settlement`) | Người dùng không có quyền nào trong 3 quyền liên quan | Vẫn hiện `PagePlaceholder` kèm dòng giải thích cần quyền | SPECS Q6 | Đạt — nhánh `!user.permissions.includes('SETTLEMENT:RUN')` giữ `PagePlaceholder`, duyệt `approve ui` |

## Unit-test run (U) — domain, không boot Spring

| # | Hành vi | Input → Output | Spec | Result |
|---|---|---|---|---|
| U1 | `WalletPinMapper.toResponse` / `notSetResponse` | `WalletPin(pinHash, pinSetAt, lockedUntil)` → `WalletPinStatusResponse(pinSet=true, lockedUntil copied, không có hash)`; chưa có dòng nào → `notSetResponse()` cho `pinSet=false, lockedUntil=null` | SPECS Q8 | Đạt — `WalletPinMapperTest.u1_storedRowMapsToPinSetTrue`, `u1_noRowMapsToPinSetFalse` |
| U2 | `RideHistoryMapper.toResponse` | `RideRecord` + tên tuyến/ga truyền vào → đủ trường hiển thị, không tự tính lại cước (chỉ copy `FareAmountVnd` đã có); `modeId=2` → `METRO`, khác → `BUS` | SPECS Q7 | Đạt — `RideHistoryMapperTest.u2_copiesEveryFieldFromTheRecordAndItsParameters`, `u2_modeIdTwoIsMetroOtherwiseBus` |

## Ghi chú

- Không có test nào cần trích số liệu khóa 8.595/18.625/4.000/216.585+83.415 vì task không đổi công thức giá/phân bổ.
- T5/T6 là trọng tâm "làm cẩn thận" theo yêu cầu #5 của người dùng — bắt buộc phải chạy thật (không chỉ đọc code) trước khi báo Đạt, học từ lỗi F1 UNI-72 (idempotency key không được tái dùng đúng).
- **Chạy thật, 2026-11-06**: `bash scripts/unipass.sh test TicketCancelScenarioTest,WalletPinScenarioTest,RideHistoryScenarioTest,WalletTopUpScenarioTest` → 39/39 PASS (chung một lượt, không riêng lẻ). `bash mvnw test -Dtest=WalletPinMapperTest,RideHistoryMapperTest` → 4/4 PASS (U1, U2). Frontend: `npx tsc --noEmit` sạch, `npm run build` sạch (21 route), `npx vitest run` → 234/237 PASS, 3 lỗi còn lại đều ở `Footer.test.tsx` (tên cơ quan "Sở Xây dựng Hà Nội" trong test cũ không khớp "Sở Giao thông Vận tải Hà Nội" đã đổi trong code) — xác nhận **có sẵn từ trước UNI-75** (không nằm trong `PLAN.md`, không đụng tới `Footer.tsx` lần này), không sửa.
- Trong lúc xác minh phát hiện và vá xong 3 lỗi (chi tiết ở `SESSION.md`): bộ đếm khóa PIN không chạy do tự gọi `@Transactional(REQUIRES_NEW)` không qua proxy Spring; dữ liệu demo lẫn giữa các lớp test do cờ seed không bị khóa trong `@TestPropertySource`; cột `tblPayment.Direction` phải là `varchar(3)` chứ không phải `char(3)` (PostgreSQL đệm khoảng trắng, vỡ `PaymentDirection.valueOf()`) — đồng thời phải sửa `@JdbcTypeCode` trên entity `Payment.java` khớp theo.
- Đã thử chạy thêm các lớp test `auth`/`network`/`fare` ngoài `PLAN.md` để rà soát ảnh hưởng chéo; xác nhận 2 lỗi phát hiện (khóa ngoại khi dọn `tblPassenger`, số dòng seed kỳ vọng cố định) giống hệt trên `HEAD` sạch (stash hết thay đổi UNI-75) → có sẵn từ trước, ngoài phạm vi, không sửa.
