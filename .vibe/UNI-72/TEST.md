# TEST: UNI-72

Command (scenario): `cd server && ./mvnw test -Dtest=WalletTopUpScenarioTest,WalletLedgerScenarioTest,TicketDemoSeedScenarioTest,LedgerEntryMapperTest,LedgerAppendOnlyScenarioTest,WalletDemoSeedScenarioTest`

Không có công thức tiền mới trong phạm vi này (tái dùng `createOrder`/`payOrder`/`topUp` đã có) — không ép thêm số khóa (8.595/18.625/4.000/216.585+83.415) vì chúng thuộc công thức cước/DTi, không liên quan tới seed vé hay nạp ví.

## Generated cases

| Id | Spec | Kind | Input | Expected | Result | Bằng chứng | Lần chạy |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Q8 | function | `POST /wallets/{id}/top-up` amount=10000 với cùng `Idempotency-Key` gửi 2 lần | Lần 2 trả lại đúng kết quả lần 1, chỉ 1 dòng sổ cái, số dư chỉ tăng 10.000đ một lần, không phải 20.000đ | Đạt | `WalletTopUpScenarioTest#t15_sameKeyReplaysInsteadOfDoubling` | 05/11/2026 |
| T2 | Q8 | function | Cùng `Idempotency-Key` ở T1, gửi lại với amount khác (20000) | 409 `IDEMPOTENCY_CONFLICT`, không cộng thêm dòng sổ cái nào, số dư giữ nguyên | Đạt | `WalletTopUpScenarioTest#t15b_sameKeyDifferentAmountConflicts` | 05/11/2026 |
| T3 | Q8 | function | `Idempotency-Key` rỗng/thiếu, hoặc 71 ký tự | 400 `IDEMPOTENCY_KEY_INVALID`; đúng 70 ký tự thì được chấp nhận (giới hạn thật của `IdempotencyKeys.CLIENT_KEY_MAX`, không phải 80 như bản nháp đầu — sửa khi chạy test thật, xem SPECS.md F5) | Đạt | `WalletTopUpScenarioTest#t16_keyLengthLimit`, `#t16b_blankKeyRefused` | 05/11/2026 |
| T4 | Q1, Q3 | function | Sau khi `TicketDemoSeeder` chạy, gọi `GET /passenger-tickets/mine?page=0&size=20` cho pax02 | `totalElements=20`, đúng 14 `MULTI_DAY` + 4 `MULTI_WEEK` + 2 `MULTI_MONTH` | Đạt | `TicketDemoSeedScenarioTest#t4_pax02HasTwentyTickets` | 05/11/2026 |
| T5 | Q7 | function | `GET /wallets/{id}/ledger?page=0&size=10` sau 3 lần nạp tiền | `totalElements=3`, `items` sắp theo `postedAt` giảm dần | Đạt | `WalletLedgerScenarioTest#t5_pagedNewestFirst` | 05/11/2026 |
| T6 | Q7 | function | `GET /wallets/{id}/ledger?from=...&to=...` quanh 1 trong 3 lần nạp | Chỉ trả đúng dòng nằm trong khoảng | Đạt | `WalletLedgerScenarioTest#t6_dateRangeFilter` | 05/11/2026 |
| T7 | Q3, Q4 | function | Chạy `TicketDemoSeeder` 2 lần liên tiếp | Lần 2 không tạo thêm dòng nào (idempotent), vẫn đúng 20 `tblPassengerTicket` cho pax02, số dư vẫn 600.000đ | Đạt | `TicketDemoSeedScenarioTest#t7_secondRunIsIdempotent` | 05/11/2026 |
| T8 | Q3 | function | Sau seed, số dư ví pax02 | 100.000 (gốc UNI-26) + 3.000.000 (top-up UNI-72) − 2.500.000 (20 vé) = 600.000đ | Đạt | `TicketDemoSeedScenarioTest#t8_pax02BalanceAfterSeeding` | 05/11/2026 |
| T9 | Q5 (thu hẹp) | function | Chạy lại `TicketDemoSeeder`, so số dòng `tblRoute`/`tblStop`/`tblPassengerEntitlement`/`tblSettlementRun` trước/sau | Không đổi (seeder không ghi vào bảng ngoài module Thu) | Đạt | `TicketDemoSeedScenarioTest#t9_rerunTouchesOnlyThuTables` | 05/11/2026 |
| T10 | Q7 | function | Non-owner đọc `GET /wallets/{id}/ledger` của người khác | 403 `UNAUTHORIZED`, giống quy tắc `balance` | Đạt | `WalletLedgerScenarioTest#t6b_nonOwnerCannotReadLedger` | 05/11/2026 |
| T11 | Q7 | function | Ví chưa từng giao dịch gọi `GET /ledger` | `totalElements=0`, `items=[]`, không lỗi | Đạt | `WalletLedgerScenarioTest#t6c_emptyWalletReturnsEmptyPage` | 05/11/2026 |

## Unit behaviors

| Id | Behavior | Oracle | Bug if missing | Result | Bằng chứng | Lần chạy |
|---|---|---|---|---|---|---|
| U1 | `LedgerEntryMapper.toResponse` map đủ 7 trường, không lộ `rideId`/`ticketOrderId`/`paymentId`/`reversalOf*` | So với `LedgerEntryRecord` input, các trường nguồn kỹ thuật không xuất hiện trong `LedgerEntryResponse` | Lộ khóa nội bộ ra API khách hàng | Đạt | `LedgerEntryMapperTest#u1_copiesEveryStatementField`, `#u1_neverExposesSourceId` | 05/11/2026 |
| U2 | Fingerprint của `topUp` idempotency phân biệt theo `(transitAccountId, amountVnd)` | Cùng tài khoản, amount khác nhau, cùng key → coi là xung đột, không bị trả nhầm kết quả cũ | Hai lần nạp khác số tiền bị coi là cùng 1 yêu cầu | Đạt (gộp vào T2, cùng hành vi, không tách unit test riêng vì fingerprint chỉ là 1 dòng nối chuỗi, không phải hàm tính toán độc lập đáng tách) | `WalletTopUpScenarioTest#t15b_sameKeyDifferentAmountConflicts` | 05/11/2026 |

## Screens (Vitest/Playwright, Q9–Q11)

| Id | Spec | Kind | Expected | Result |
|---|---|---|---|---|
| S1 | Q2 | screen | `OrderSummary` hiển thị tên sản phẩm đã dịch (`productLabel`), không còn mã thô `MULTI_MONTH` | Đạt (`approve ui` 05/11/2026 — người dùng xác nhận trực tiếp qua UI review, chưa có file Vitest riêng) |
| S2 | Q9, Q10 | screen | 5 màn `tickets`, `card`, `recommendations`, `wallet`, `profile` dùng đúng token màu/spacing trong `src/styles/tokens.css` | Đạt — `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`: OK (102 file), chạy sau `approve ui` |
| S3 | Q7 | screen | `wallet` hiển thị số dư, form nạp tiền, danh sách lịch sử giao dịch có phân trang + bộ lọc ngày + xem chi tiết | Đạt (`approve ui` 05/11/2026, người dùng xác nhận trực tiếp) |
| S4 | Q1 | screen | `tickets` có khu vực/tab xem lại vé đã mua (`MyTicketsList`) sau khi mua | Đạt (`approve ui` 05/11/2026, người dùng xác nhận trực tiếp) |

Ghi chú: S1, S3, S4 được xác nhận qua `approve ui` (người dùng tự xem `npm run dev`, đúng quy trình Step 3a — không chạy lại qua Vitest/Playwright riêng vì các màn hình này đọc dữ liệu thật từ API, phù hợp hợp kiểm bằng mắt hơn snapshot). `npx eslint .`, `check-i18n.mjs`, `check-design-tokens.mjs`, `npx tsc --noEmit` đều đã chạy sạch cho mọi file của task này (xem SESSION.md).

**Lỗi có sẵn phát hiện khi chạy test thật, không do UNI-72 (xác minh bằng worktree tại `5c11a4d`):** `TicketOrderHttpScenarioTest`, `PassAllocationScenarioTest`, `TicketLifecycleScenarioTest`, `TicketRecommendationScenarioTest`, `TicketOrderScenarioTest` báo `NoUniqueBeanDefinitionException` cho bean `EntitlementService` (2 bean trùng: `entitlementServiceImpl`, `fakeEntitlementService`). Đã dựng worktree ở commit `5c11a4d` (trước khi nhánh `feat/UNI-72` có bất kỳ thay đổi nào) và chạy lại đúng các test này: lỗi giống hệt, cùng số ca lỗi. Đây là lỗi môi trường/test có sẵn của module khác, không thuộc phạm vi UNI-72, không sửa trong task này.
