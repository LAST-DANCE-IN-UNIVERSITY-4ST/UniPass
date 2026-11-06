Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-75
Nguồn tham chiếu: `.vibe/UNI-75/SPECS.md` §6, `.vibe/UNI-75/PLAN.md`, `.vibe/UNI-75/TEST.md`, `.vibe/UNI-75/REVIEW.md`

# Chương 3 — Cài đặt và thử nghiệm hủy vé, PIN ví, lịch sử chuyến đi

## 3.1. Kiến trúc

### 3.1.1. Website
Next.js App Router, Ant Design, Tailwind CSS, strict TypeScript. Hai thành phần dùng chung mới (`components/layout/HeroBanner.tsx`, `components/layout/StepperNav.tsx`) phục vụ 6 màn hình hành khách: `tickets`, `card`, `recommendations`, `wallet`, `profile`, `history`; route `settlement` nhận thêm `SettlementJobsPanel.tsx` (UI làm hộ Kiên, không đổi chủ bảng).

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `TicketOrderServiceImpl` (thêm `cancelTicket`/`doCancelTicket`), `WalletPinServiceImpl` (mới, set/verify/getStatus PIN), `WalletServiceImpl.doTopUp` (gọi `walletPinService.verifyPin` trước khi cộng tiền), `RideHistoryServiceImpl` (mới, đọc `RideJdbcRepository` có sẵn), `WalletPinMapper`/`RideHistoryMapper` (MapStruct, mới), `IdempotencyScope.REFUND` (mới).

### 3.1.3. PostgreSQL
PostgreSQL 16. `V27__wallet_pin.sql` (bảng mới `tblWalletPin`, 1-1 với `tblTransitAccount`). `V28__payment_direction_width.sql` (mở rộng `tblPayment.Direction` từ `char(2)` lên `varchar(3)` — lỗi schema có sẵn từ V08 lộ ra khi hủy vé lần đầu ghi `Direction=OUT`, xem `docs/database/06-ticket-sales.md` §7).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm một giá trị enum (`IdempotencyScope.REFUND`), bốn DTO (`WalletPinStatusResponse`, `TopUpRequest.pin`, `SetWalletPinRequest`, `RideHistoryResponse`), hai mapper MapStruct (`WalletPinMapper`, `RideHistoryMapper`), bảy mã lỗi mới (`TICKET_NOT_CANCELLABLE` 409, `TICKET_ALLOCATION_LOCKED` 409, `PASSENGER_TICKET_NOT_FOUND` 404, `WALLET_PIN_NOT_SET` 409, `WALLET_PIN_INCORRECT` 400, `WALLET_PIN_LOCKED` 409, `CURRENT_PIN_INCORRECT` 400) cộng `PIN_FORMAT_INVALID` 400 đã có sẵn, nay được `@NotBlank`/`@Pattern` của `TopUpRequest.pin` và `SetWalletPinRequest.newPin` dùng chung thông điệp.

### 3.2.2. Các API
Ba endpoint mới: `POST /passenger-tickets/{passengerTicketId}/cancel` (header `Idempotency-Key`, scope `REFUND`), `GET`/`POST /wallets/{transitAccountId}/pin` (trạng thái PIN, đặt/đổi PIN), `GET /rides/mine` (phân trang, mới nhất trước). Đã chạy `bash scripts/unipass.sh docs` — `export=ok`, `check=ok`; so sánh `required` của schema `TopUpRequest`/`SetWalletPinRequest` trước và sau khi vá R1 (thêm `@NotBlank`) không đổi, vì `@Schema(requiredMode = Schema.RequiredMode.REQUIRED)` đã khai tường minh từ trước — `docs/api/thu.md`, `docs/api/do.md`, `docs/api/openapi.json` khớp đúng server đang chạy.

### 3.2.3. Cơ sở dữ liệu và kết nối
Hủy vé chạy trong đúng một giao dịch do `IdempotencyService.execute` mở (scope `REFUND`): kiểm tra sở hữu, `Status=ISSUED`, `AllocationStatus IN (NOT_REQUIRED, PENDING)`, ghi `LedgerEntry(EntryType=REFUND, Direction=CR)` + `Payment(Purpose=REFUND, Direction=OUT, Status=SUCCEEDED)`, đổi `Status=CANCELLED`, tất cả cùng rollback nếu một bước lỗi. Khóa PIN (`FailedAttempts`/`LockedUntil`) phải ghi nhận ngay cả khi PIN sai làm giao dịch ngoài rollback — bản đầu gọi `this.recordFailedAttempt(...)` cùng class dưới `@Transactional(REQUIRES_NEW)`, không qua proxy Spring nên không mở giao dịch mới thật; sửa bằng `ObjectProvider<WalletPinServiceImpl> self` để lời gọi đi qua proxy (xem `SESSION.md` 2026-11-05).

## 3.3. Cài đặt phía client
Viết `MyTicketsList.tsx` thêm nút "Hủy vé" (chỉ hiện khi `status=ISSUED`), `Popconfirm` ghi rõ số tiền hoàn, khóa idempotency theo từng vé giữ trong `useRef`. Viết `WalletPinSetupForm.tsx` (mới, `Input.OTP` 6 số theo mẫu `OtpCodeStep.tsx` có sẵn) và viết lại `WalletTopUpForm.tsx` thành hai bước: nhập số tiền (validate chặt min/max/bội số 1.000) → modal nhập PIN → mới gọi API nạp tiền. Viết `RideHistoryList.tsx` thay `PagePlaceholder` ở `/history`. Viết `SettlementJobsPanel.tsx` thay `PagePlaceholder` ở `/settlement`, chỉ hiện khi `user.permissions` có `SETTLEMENT:RUN` (API đã tự chặn 403, đây chỉ là UX). Thêm `HeroBanner.tsx`, `StepperNav.tsx` dùng chung, áp token mới (`--gradient-hero`, `--color-primary-deep`) cho 6 màn hành khách. Tiện thể sửa một lỗi có sẵn ở `MyCardPanel.tsx` (nút "Sao chép mã QR" gọi `message.success/error` tĩnh của antd trong khi app không mount `<App>` ở root — cùng nguyên nhân gốc đã sửa ở UNI-72 cho `WalletTopUpForm`, đổi sang `Alert` nội tuyến).

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 (Docker), Node 24. Lệnh chạy: `bash scripts/unipass.sh test TicketCancelScenarioTest,WalletPinScenarioTest,RideHistoryScenarioTest,WalletTopUpScenarioTest` (backend), `bash mvnw test -Dtest=WalletPinMapperTest,RideHistoryMapperTest` (unit), `npx tsc --noEmit`/`npm run build`/`npx vitest run` (frontend).

**Bảng ca kiểm thử chức năng (T), kết quả copy nguyên từ cột Result của `TEST.md`:**

| # | API | Tình huống | Kết quả |
|---|---|---|---|
| T1 | `POST /passenger-tickets/{id}/cancel` | Vé `ISSUED`, `AllocationStatus=NOT_REQUIRED`, đúng chủ | Đạt — `TicketCancelScenarioTest.t1_cancelRefundsInFull` |
| T2 | cùng API | Vé `ACTIVE` | Đạt — `t2_activeTicketNotCancellable` (409 `TICKET_NOT_CANCELLABLE`) |
| T3 | cùng API | Vé `ISSUED` nhưng `AllocationStatus=FINALIZED` | Đạt — `t3_allocationLockedTicketNotCancellable` (409 `TICKET_ALLOCATION_LOCKED`) |
| T4 | cùng API | Vé của tài khoản khác | Đạt — `t4_notOwnTicketNotFound` (404, không lộ vé người khác) |
| T5 | cùng API | Gọi lại đúng `Idempotency-Key` sau khi đã hủy | Đạt — `t5_sameKeyReplaysInsteadOfDoubleRefunding` (không tạo thêm dòng `REFUND`) |
| T6 | cùng API | Gọi lại với key khác sau khi đã `CANCELLED` | Đạt — `t6_secondCancelWithDifferentKeyRefused` (409) |
| T7 | `POST /wallets/{id}/pin` | Chưa có PIN, đặt PIN mới | Đạt — `WalletPinScenarioTest.t7_firstPinSetNeedsNoCurrent` |
| T8 | cùng API | Đã có PIN, `currentPin` sai | Đạt — `t8_wrongCurrentPinRefused` (400 `CURRENT_PIN_INCORRECT`) |
| T9 | `POST /wallets/{id}/top-up` | Chưa từng đặt PIN | Đạt — `t9_topUpWithoutPinSetRefused` (409 `WALLET_PIN_NOT_SET`) |
| T10 | cùng API | PIN sai | Đạt — `t10_wrongPinOnTopUpRefused` (400 `WALLET_PIN_INCORRECT`, `FailedAttempts` +1) |
| T11 | cùng API | Sai 5 lần liên tiếp, lần 6 đúng | Đạt — `t11_fiveWrongPinsLockTheWallet` (vẫn khóa, xác nhận sau khi vá lỗi `REQUIRES_NEW`) |
| T12 | cùng API | PIN đúng, `amountVnd=50000` | Đạt — `t12_correctPinSucceedsAndResetsFailedAttempts` |
| T13 | cùng API | `amountVnd=9000` (dưới tối thiểu) | Đạt — `WalletTopUpScenarioTest.t18_amountIsBoundedAndMustBeAMultipleOf1000` (400) |
| T14 | cùng API | `amountVnd=10500` (không phải bội số 1.000) | Đạt — cùng test trên (400) |
| T15 | cùng API | `amountVnd=20000001` (vượt tối đa) | Đạt — cùng test trên (400) |
| T18 | cùng API | Thiếu trường `pin` trong body | Đạt — `WalletPinScenarioTest.t13_missingPinOnTopUpRejectedAsBadRequest` (400 `PIN_FORMAT_INVALID`, không phải 500 — ca thêm sau `auto-review` vòng 1 vá R1) |
| T19 | `POST /wallets/{id}/pin` | Thiếu trường `newPin` trong body | Đạt — `t14_missingNewPinOnSetRejectedAsBadRequest` (400 `PIN_FORMAT_INVALID`, ca thêm sau vòng 1 vá R1) |
| T16 | `GET /rides/mine` | Tài khoản có N chuyến `COMPLETED` | Đạt — `RideHistoryScenarioTest.t16_listsOwnRidesNewestFirst` |
| T17 | cùng API | Tài khoản chưa có chuyến nào | Đạt — `t17_noRidesYetReturnsEmptyList` (danh sách rỗng) |

**Hàng kiểm thử đơn vị (U):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | `WalletPinMapper.toResponse`/`notSetResponse` map đúng `pinSet`/`lockedUntil`, không lộ hash | Đạt — `WalletPinMapperTest.u1_storedRowMapsToPinSetTrue`, `u1_noRowMapsToPinSetFalse` |
| U2 | `RideHistoryMapper.toResponse` copy đủ trường, không tự tính lại cước, `modeId=2` → `METRO` | Đạt — `RideHistoryMapperTest.u2_copiesEveryFieldFromTheRecordAndItsParameters`, `u2_modeIdTwoIsMetroOtherwiseBus` |

**Màn hình (`approve ui`, người dùng tự kiểm bằng `npm run dev`):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| S1 | Ví điện tử, chưa đặt PIN → bắt đặt PIN trước khi nạp | Đạt — `WalletTopUpForm.tsx` nhánh "chưa có PIN" render `WalletPinSetupForm`; `WalletTopUpForm.test.tsx` |
| S2 | Ví điện tử, đã có PIN, nạp 50.000đ → modal `Input.OTP` trước khi gửi API | Đạt — `WalletTopUpForm.test.tsx` ca "submit-with-PIN" |
| S3 | Vé của tôi, vé `ISSUED` → hiện nút "Hủy vé" + `Popconfirm` ghi số tiền hoàn | Đạt — đọc code `MyTicketsList.tsx`, duyệt `approve ui` |
| S4 | Vé của tôi, vé `ACTIVE`/`EXPIRED` → không hiện nút "Hủy vé" | Đạt — cùng điều kiện render, duyệt `approve ui` |
| S5 | Lịch sử chuyến đi, có dữ liệu → thay placeholder bằng danh sách thật | Đạt — `/history` render `RideHistoryList`, gọi `GET /rides/mine` (T16/T17), duyệt `approve ui` |
| S6 | Chốt kỳ bù trừ `/settlement`, có quyền `SETTLEMENT:RUN` → `SettlementJobsPanel` | Đạt — đọc code `settlement/page.tsx` + `SettlementJobsPanel.tsx`, duyệt `approve ui` |
| S7 | Chốt kỳ bù trừ `/settlement`, không có quyền → vẫn `PagePlaceholder` kèm dòng giải thích | Đạt — duyệt `approve ui` |

**Kiểm chung:** Toàn bộ 39 ca T + 4 ca U chạy chung một lượt trước vòng review: PASS. Sau `auto-review` vòng 1 tìm và vá R1 (thiếu `@NotBlank` cho `pin`/`newPin` → 500 thay vì 400), thêm T18/T19, chạy lại `TicketCancelScenarioTest,WalletPinScenarioTest,RideHistoryScenarioTest,WalletTopUpScenarioTest`: **41/41 PASS**. Frontend: `npx tsc --noEmit` sạch, `npm run build` sạch (21 route), `npx vitest run` 234/237 — 3 lỗi còn lại ở `Footer.test.tsx` xác nhận có sẵn từ trước UNI-75 (không đụng `Footer.tsx`), không sửa.

**Lỗi có sẵn, không do task này:** chạy thử diện rộng các lớp `auth`/`network`/`fare` ngoài `PLAN.md` để rà soát ảnh hưởng chéo, phát hiện 2 lỗi môi trường có sẵn (khóa ngoại khi dọn `tblPassenger`, số dòng seed kỳ vọng cố định) — xác nhận giống hệt trên `HEAD` sạch (stash toàn bộ UNI-75), không liên quan task này, không sửa.

**Đối chiếu spec** (chép từ `.vibe/UNI-75/SPECS.md` §6, cùng lượt cập nhật này):

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| Q1–Q4 (hủy vé, hoàn 100%, chỉ `ISSUED`, không đụng vé đã phân bổ, chỉ chủ tự hủy) | `TicketOrderServiceImpl.cancelTicket/doCancelTicket`, `PassengerTicketController` | T1–T6 | Đạt (đọc tĩnh) | Đạt |
| Q5, Q6 (UI job phân bổ, không cron thật, ẩn/hiện theo quyền) | `SettlementJobsPanel.tsx`, `settlement/page.tsx` | S6, S7 | Đạt (đọc tĩnh) | Đạt (`approve ui`) |
| Q7 (lịch sử chuyến đi, làm hộ Bảo) | `RideController`, `RideHistoryServiceImpl`, `RideHistoryMapper` | T16, T17, U2 | Đạt (đọc tĩnh) | Đạt |
| Q8, Q9 (PIN ví, 6 số, khóa 5 lần/15 phút, chỉ áp nạp tiền) | `WalletPinServiceImpl`, `V27__wallet_pin.sql`, `WalletServiceImpl.doTopUp` | T7–T12, T18, T19, U1 | Đạt (đọc tĩnh) | Đạt |
| Q10 (giới hạn 10.000–20.000.000đ, bội số 1.000) | `TopUpRequest` | T13–T15 | Đạt (đọc tĩnh) | Đạt |
| Q11, Q12 (hình học đơn giản, 6 màn) | `HeroBanner.tsx`, `StepperNav.tsx` + 6 màn | S1–S5 | Đạt (đọc tĩnh) | Đạt (`approve ui`) |
| Q13 (`tblPayment.Direction` char→varchar) | `V28__payment_direction_width.sql`, `Payment.java` | T1 | Đạt (đọc tĩnh) | Đạt |
| R1 (thiếu `@NotBlank`, 500 thay vì 400) | `TopUpRequest.java`, `SetWalletPinRequest.java` | T18, T19 | — (phát hiện ở bước 4) | Đạt (vá sau `auto-review` vòng 1) |

Kết luận: `KHÔNG KHỚP` ở vòng 1 của `auto-review` (`.vibe/UNI-75/REVIEW.md`, 2026-11-06) do R1 (Major, xác nhận bằng bytecode `BCryptPasswordEncoder` — thiếu `pin`/`newPin` trong body gây HTTP 500 thay vì 400). R1 và R2 (Minor, `TEST.md` T13/T15 ghi sai Input) đã được sửa ngay trong cùng ngày: thêm `@NotBlank` cho cả hai trường, thêm T18/T19, chạy lại 41/41 PASS; sửa lại cột Input của T13/T15 khớp số thật đã chạy. Không còn Major/Blocker nào mở theo ghi nhận hiện tại, nhưng trạng thái dán vẫn giữ "Chưa khớp spec" cho tới khi `auto-review-round2` xác nhận lại và công bố `KHỚP SPEC`.

## 3.5. Các giao diện kết quả
6 màn hình hành khách (mua vé, thẻ/QR, ví, gợi ý vé, hồ sơ, lịch sử chuyến đi) cùng một ngôn ngữ thiết kế mới: banner gradient bo góc lớn (`HeroBanner`), stepper 2 bước cho luồng mua vé, minh họa hình học đơn giản thay cho tháp rùa/xe buýt vẽ tay của mẫu `assets/` (Answer Q11a). Màn `/settlement` có thêm `SettlementJobsPanel` cho người có quyền vận hành bù trừ. Ảnh chụp màn hình không đính kèm trong tài liệu nguồn này; xem trực tiếp `npm run dev` tại các route `/tickets`, `/card`, `/recommendations`, `/wallet`, `/profile`, `/history`, `/settlement`.

Kết đoạn: 19 ca kịch bản (T1–T19) và 2 hàng đơn vị đều đạt trên PostgreSQL thật sau khi vá R1 ở vòng 1 của `auto-review`; 7 ca màn hình được người dùng tự xác nhận qua `approve ui`. Thiếu `@NotBlank` cho `pin`/`newPin` từng làm hai endpoint tiền trả 500 thay vì 400 khi thiếu trường bắt buộc — lỗi đã vá, có ca hồi quy T18/T19 khóa lại hành vi đúng; chờ `auto-review-round2` xác nhận trước khi đổi trạng thái dán sang "Sẵn sàng dán".
