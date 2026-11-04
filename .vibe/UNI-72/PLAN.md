# PLAN: UNI-72 — Seed vé demo pax02, 2 API đọc mới, 2 lỗi có sẵn, nâng cấp giao diện 4 màn hình hành khách

Framework: Spring Boot 3.4 (`server/`) + Next.js App Router (`frontend/`). Spec: `.vibe/UNI-72/SPECS.md` §1 (sau khi thu hẹp 2026-11-04, chỉ còn phạm vi Thu).

Không công thức tiền mới: toàn bộ seed đi qua `TicketOrderService.createOrder`/`payOrder` và `WalletService.topUp` đã có. Không đụng `service.calculator` nào.

## API docs (step 3 annotations, step 4 export)

| Endpoint | Auth | Tag | Ghi chú |
|---|---|---|---|
| `GET /passenger-tickets/mine` | Passenger session (đúng quy ước "mine" của `GET /ticket-recommendations/mine`, `GET /transit-accounts/mine` — không thêm quyền riêng, sửa sau review) | TicketOrder | Mới. Phân trang, mới nhất trước |
| `GET /wallets/{transitAccountId}/ledger` | Passenger session, chủ sở hữu | Wallet | Mới. Phân trang + lọc `from`/`to` theo `PostedAt` |
| `POST /wallets/{transitAccountId}/top-up` | `WALLET:TOPUP`, chủ sở hữu | Wallet | Thay đổi: `idempotencyKey` chuyển từ body sang header `Idempotency-Key` (giống `POST /ticket-orders`), do sửa lỗi Q8 |

## Backend functions

| Function | Input → Output | Errors | Spec |
|---|---|---|---|
| `TicketOrderService.listMyTickets` (mới) | page, size → `PageResponse<PassengerTicketResponse>` | — | Q1 |
| `WalletService.getLedger` (mới) | transitAccountId, from?, to?, page, size → `PageResponse<LedgerEntryResponse>` | 403 not owner, 404 wallet | Q7 |
| `WalletService.topUp` (sửa) | transitAccountId, amount, idempotencyKey (header) → `IdempotentResult<WalletBalanceResponse>` | 409 IDEMPOTENCY_CONFLICT, 400 IDEMPOTENCY_KEY_INVALID | Q8 |
| `TicketDemoSeeder.run` (mới, dev only) | — (CommandLineRunner) | — | Q1, Q3, Q4, Q6 |

### Chi tiết `WalletService.topUp` (sửa lỗi Q8)

Lỗi hiện tại: `WalletServiceImpl.topUp` ghi `request.getIdempotencyKey()` vào `Payment.providerTxnId` nhưng không kiểm tra trùng trước khi tạo `Payment` mới — gọi lại cùng key thì nạp tiền 2 lần (xác nhận bằng đọc code, `server/src/main/java/vn/unipass/service/impl/WalletServiceImpl.java` dòng ~90-110). Dự án đã có cơ chế chung cho đúng việc này: `IdempotencyService.execute(IdempotencyRequest, responseType, Supplier<T> action)`, đang dùng ở `TicketOrderServiceImpl.createOrder`/`payOrder` với scope trong enum `IdempotencyScope` (hiện chỉ có `TICKET_ORDER`, `PAYMENT`).

Sửa theo đúng khuôn mẫu đã có, không phát minh cơ chế mới:

1. Thêm `WALLET_TOPUP` vào `IdempotencyScope`.
2. `WalletController.topUp` nhận thêm `@RequestHeader("Idempotency-Key") String idempotencyKey` (bắt buộc, 1–80 ký tự — theo đúng kiểu `TicketOrderController`), bỏ field `idempotencyKey` khỏi `TopUpRequest` (chỉ còn `amountVnd`).
3. `WalletService.topUp` trả `IdempotentResult<WalletBalanceResponse>` thay vì `WalletBalanceResponse` trần; bọc thân hàm hiện tại bằng `idempotencyService.execute(new IdempotencyRequest(WALLET_TOPUP, userId, idempotencyKey, fingerprint, HttpStatus.OK.value()), WalletBalanceResponse.class, () -> doTopUp(...))`. Fingerprint = hash của `(transitAccountId, amountVnd)` theo đúng cách `TicketOrderCalculator.createFingerprint` làm cho order (cùng key, lines khác nhau → coi là xung đột).
4. Bỏ dòng `.providerTxnId(request.getIdempotencyKey())` trên `Payment` — không cần nữa vì `tblIdempotencyKey` đã là nguồn chống trùng.

Đây là thay đổi hình dạng API đã có (body → header). Không đổi số tiền, không đổi công thức.

### Chi tiết `listMyTickets` / `GET /passenger-tickets/mine`

Tái dùng nguyên `PassengerTicketResponse` + `TicketOrderMapper.toTicketResponse(ticket, codes)` đã có (`server/src/main/java/vn/unipass/mapper/TicketOrderMapper.java`), không tạo DTO mới. Thêm:

- `PassengerTicketRepository.findByTransitAccountIdOrderByPurchasedAtDesc(UUID transitAccountId, Pageable pageable)` (JPA, mẫu Spring Data chuẩn, không cần `@Query` tay).
- `TicketOrderServiceImpl.listMyTickets(int page, int size)`: lấy `transitAccountId` từ tài khoản đang đăng nhập (giống `requireOwnedActiveAccount` đã dùng ở `createOrder`), build `codes` map như `productCodes(...)` đã có, trả `PageResponse`.
- `TicketOrderController.GetMapping("/../passenger-tickets/mine")` — route riêng `@RequestMapping("/passenger-tickets")` (resource khác `/ticket-orders`), controller mới `PassengerTicketController` theo đúng quy ước "controller map đúng 1 resource" (`unipass-spring-boot` §Code rules).

### Chi tiết `getLedger` / `GET /wallets/{id}/ledger`

Theo đúng mẫu `FraudAlertController`/`FraudAlertQueryService` (phân trang `page`/`size`, `PageResponse<T>`), cộng tham số `from`/`to` (OffsetDateTime, tùy chọn, lọc theo `PostedAt`, index sẵn có `(TransitAccountId, PostedAt DESC)` — docs/database/05-account-wallet.md §4.5 dòng 167).

- `LedgerEntryJdbcRepository` thêm 2 method: `countByAccount(transitAccountId, from, to)` và `listByAccount(transitAccountId, from, to, limit, offset)` (JDBC thuần, giống các method khác trong file — PK là `(LedgerEntryId, BusinessDate)` nên không dùng JPA, đúng lý do đã ghi trong class Javadoc).
- DTO mới `dto/response/wallet/LedgerEntryResponse.java`: `ledgerEntryId`, `businessDate`, `postedAt`, `entryType`, `direction`, `amountVnd`, `balanceAfterVnd` — map 1-1 từ `LedgerEntryRecord`, không lộ các cột FK nguồn (`rideId`/`ticketOrderId`/`paymentId`) vì phía khách không cần biết nguồn kỹ thuật (chỉ cần loại giao dịch + số tiền + thời gian, đúng tinh thần "sao kê" MoMo/VNPay mà Q7 tham khảo).
- Mapper mới `mapper/LedgerEntryMapper.java` (MapStruct, bắt buộc theo quy ước — không viết tay `toResponse`).
- `WalletServiceImpl.getLedger(transitAccountId, from, to, page, size)`: `requireOwnedAccount` (tái dùng helper đã có), gọi 2 method JDBC trên, build `PageResponse`.

## Mapper

| Mapper | Method | Nguồn → Đích | Thay cho |
|---|---|---|---|
| `LedgerEntryMapper` (mới) | `toResponse(LedgerEntryRecord)` | `LedgerEntryRecord` → `LedgerEntryResponse` | Không có hàm tay nào trước đó (endpoint mới hoàn toàn) |

## Files (production)

**Enums:** `enums/IdempotencyScope.java` (thêm `WALLET_TOPUP`)

**DTO:**
- `dto/request/wallet/TopUpRequest.java` (sửa: bỏ field `idempotencyKey`)
- `dto/response/wallet/LedgerEntryResponse.java` (mới)

**Mapper:** `mapper/LedgerEntryMapper.java` (mới)

**Repository:**
- `repository/PassengerTicketRepository.java` (thêm 1 method phân trang)
- `repository/LedgerEntryJdbcRepository.java` (thêm `countByAccount`, `listByAccount`)

**Service:**
- `service/WalletService.java`, `service/impl/WalletServiceImpl.java` (sửa `topUp`, thêm `getLedger`)
- `service/TicketOrderService.java`, `service/impl/TicketOrderServiceImpl.java` (thêm `listMyTickets`)

**Controller:**
- `controller/WalletController.java` (sửa `topUp`, thêm `GET /{id}/ledger`)
- `controller/PassengerTicketController.java` (mới — `GET /passenger-tickets/mine`)

**Constant:** `constant/ResponseMessage.java` (thêm `GET_WALLET_LEDGER_SUCCESS`, `LIST_PASSENGER_TICKETS_SUCCESS`)

**Seeder (dev only, không chạy CI/test):** `database/TicketDemoSeeder.java` (mới)

**Config:** `application.properties` (thêm `unipass.seed.ticket-demo.enabled=${SEED_TICKET_DEMO:false}`, theo đúng mẫu dòng có sẵn của `SEED_WALLET_DEMO`)

### `TicketDemoSeeder` (mô tả hành vi, theo đúng khuôn `WalletDemoSeeder`)

- `@ConditionalOnProperty(name = "unipass.seed.ticket-demo.enabled", havingValue = "true")`, `CommandLineRunner`, idempotent (kiểm tra đã có đơn seed nào của pax02 chưa — dùng id cố định theo mẫu `demoId(tableGroup, number)` của `WalletDemoSeeder`, nhóm bảng mới ví dụ `8005` cho `tblTicketOrder`).
- Phụ thuộc `WalletDemoSeeder` đã chạy trước (cần pax02 tồn tại) — Spring `@DependsOn` hoặc kiểm tra tồn tại rồi bỏ qua nếu chưa có (giống cách `WalletDemoSeeder` tự throw nếu thiếu role).
- Bước 1: gọi `WalletService.topUp` (qua service, không ghi tay) nạp pax02 thêm **3,000,000đ** (Q3) — cần tự tạo `UserAccount`/`CurrentUserService` context giả lập cho seeder tương tự cách `WalletDemoSeeder.fundWallet` ghi thẳng Payment+Ledger (seeder chạy ngoài HTTP request nên không có "current user" — ghi thẳng `Payment`+`LedgerService.post` y hệt `fundWallet`, không qua `WalletServiceImpl.topUp` vì đó cần `SecurityContext`). Ghi rõ trong code: đây là seed, không phải call API thật, nhưng dùng đúng 2 bước ledger+payment như production.
- Bước 2: 20 đơn, mỗi đơn 1 dòng, qua đúng `TicketOrderService.createOrder` + `payOrder` **thật** (có `SecurityContext` giả lập user pax02 cho đoạn seeder này, hoặc gọi thẳng các bước nội bộ mà `TicketOrderServiceImpl` dùng — cần đọc kỹ `placeOrder`/`issueTickets` lúc viết code để không trùng lặp logic tay, chốt tại bước 3 Implement): 14× `MULTI_DAY`, 4× `MULTI_WEEK`, 2× `MULTI_MONTH` (Q3). Dùng `Clock` thật, không set tay timestamp (Q4).
- Log kết quả qua `SystemLogService`, giống `WalletDemoSeeder`.

## Files (frontend)

**Sửa lỗi (Q2):**
- `features/tickets/components/OrderSummary.tsx`: dòng hiện `{line.productCode}` → đổi thành `{productLabel(t, line.productCode)}` (hàm đã có ở `features/tickets/lib/productLabel.ts`, chỉ chưa được gọi ở đây — đây là nguyên nhân cụ thể đã xác nhận bằng đọc code khiến bước xác nhận đơn hiện mã thô `MULTI_MONTH` thay vì "Vé tháng liên thông").

**Màn hình nâng cấp giao diện (Q9, Q10, Q11 — cả 4 màn hành khách):**
- `features/tickets/components/ProductPicker.tsx`, `OrderSummary.tsx` — bố cục lại theo pattern mobile passenger mới (xem dưới), không đổi logic gọi API.
- `features/card/components/MyCardPanel.tsx` — bố cục lại theo cùng pattern, giữ nguyên logic QR 30s đã có.
- `features/recommendations/components/RecommendationCard.tsx` — bố cục lại theo cùng pattern.
- `app/(dashboard)/wallet/page.tsx` + `features/wallet/components/WalletPanel.tsx` (mới), `WalletTopUpForm.tsx` (mới), `WalletLedgerList.tsx` (mới) — màn hình thật thay cho `PagePlaceholder`: số dư (gọi `GET /wallets/{id}/balance` đã có), nạp tiền (form số tiền, gọi `POST /wallets/{id}/top-up` với `Idempotency-Key` header mới), lịch sử giao dịch (gọi `GET /wallets/{id}/ledger` mới, phân trang + lọc ngày).
- `services/walletService.ts` (mới hoặc mở rộng nếu đã có) — hàm gọi 3 API trên.
- `services/ticketOrderService.ts` — thêm hàm gọi `GET /passenger-tickets/mine`.
- `features/tickets/components/MyTicketsList.tsx` (mới) — danh sách vé đã mua (Q1), đặt làm 1 tab/section trong trang `tickets` cạnh luồng mua vé (không tạo route mới, không đụng `/history` vì trang đó dành cho lịch sử chuyến đi của module Đo theo SPECS Q1).

**Hướng thiết kế đã chốt (2026-11-04, chọn qua AskUserQuestion 3 preview):** "Cổng dịch vụ công" — khung viền rõ, dải tiêu đề đặc màu `--color-primary` chữ trắng, bố cục nhãn-giá trị từng dòng có gạch ngang, khu hành động tách riêng bằng đường kẻ. Component dùng chung: `components/layout/PageHero.tsx` (sửa), `components/layout/FormPanel.tsx` (mới: `FormPanel`/`FormPanelTitle`/`FormPanelRow`/`FormPanelActions`). Đã áp dụng cho toàn bộ 5 màn: `ProductPicker.tsx`, `OrderSummary.tsx`, `WalletTopUpForm.tsx`, `WalletLedgerList.tsx`, `MyTicketsList.tsx`, `RecommendationCard.tsx`, `WalletPanel.tsx` (pill số dư), `profile/page.tsx` (bỏ `shadow-card`/`rounded-2xl` nổi, dùng viền phẳng — nội dung giữ nguyên vì `Descriptions bordered` đã đúng hướng).

**Mở rộng lúc UI review (2026-11-04, SPECS.md mục D, E):**
- `app/(dashboard)/profile/page.tsx` — dùng `roleLabel`/`permissionLabel` thay vì in thẳng mã RBAC.
- `features/profile/lib/accessLabel.ts` (mới) — bảng dịch 11 role + 19 permission sang tiếng Việt, nguồn `V17__iam_seed.sql`, `V23__security_share_open_ride.sql`, `V25__gate_tap_permission.sql`.
- `features/wallet/components/WalletLedgerList.tsx` — thêm Drawer xem chi tiết 1 dòng giao dịch (không cần API mới).

**Design system (Q10):** `.claude/skills/unipass-design-system/SKILL.md` **và** `.cursor/skills/unipass-design-system/SKILL.md` (phải giống hệt nhau — `unipass-resolve-conflict`), thêm một mục mới "Mobile passenger patterns" sau mục hiện có, mô tả: hero card (số dư/QR nổi bật đầu trang), danh sách dạng thẻ bo góc (card list) cho lịch sử, segmented tab điều hướng con, skeleton loading khi chờ API, empty-state có minh họa + câu gọi hành động — toàn bộ dùng lại đúng token màu/spacing trong `src/styles/tokens.css` (không thêm biến mới), kích thước chạm tối thiểu 48px theo `unipass-responsive-ui`. Sau khi sửa, chạy `node scripts/sync-claude-rules.mjs` nếu mục này được đưa vào qua `.cursor/skills` trước (theo quy ước đồng bộ của repo).

## `docs/overview/` paths (tạo ở bước 4, không tạo bây giờ)

- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/ban-ve-seed-demo.md` (hoặc mục tương ứng theo cấu trúc hiện có của Tuấn Anh — xác nhận đường dẫn chính xác lúc chạy `unipass-overview-docs` ở bước 4)
- `docs/overview/chuong-3-trien-khai-kiem-thu/tuan-anh/...` (API mới + sửa lỗi)
- `docs/report/00-phan-cong.md` không đổi (không đổi owner)

## Out of scope (nhắc lại từ SPECS.md)

- Không seed Đo/Chia & Duyệt (tách Jira khác).
- Không tích hợp cổng thanh toán thật.
- Không đổi công thức giá/phân bổ.
- Không đụng `/history` (lịch sử chuyến đi, module Đo).

## Lệnh test (chạy ở bước 4)

- Backend: `cd server && ./mvnw test -Dtest=WalletServiceTest,TicketOrderServiceTest,PassengerTicketControllerTest,WalletLedgerControllerTest` (tên lớp test chính xác chốt lúc viết, theo đúng class bị sửa/thêm)
- Frontend: `cd frontend && npm test` (Vitest, cho các màn hình sửa) — build 1 lần trước `approve 4` theo `unipass-nextjs`
