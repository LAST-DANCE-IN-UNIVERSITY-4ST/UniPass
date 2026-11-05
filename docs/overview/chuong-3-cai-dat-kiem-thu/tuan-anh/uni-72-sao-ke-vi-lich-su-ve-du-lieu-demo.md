Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-72
Nguồn tham chiếu: `.vibe/UNI-72/SPECS.md` §6, `.vibe/UNI-72/PLAN.md`, `.vibe/UNI-72/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm sửa lỗi nạp ví, sao kê ví, lịch sử mua vé và dữ liệu demo

## 3.1. Kiến trúc

### 3.1.1. Website
Next.js App Router, Ant Design, Tailwind CSS, strict TypeScript. Hai thành phần dùng chung mới (`components/layout/PageHero.tsx`, `components/layout/FormPanel.tsx`) phục vụ 5 màn hình hành khách: `tickets`, `card`, `recommendations`, `wallet`, `profile`.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `WalletServiceImpl` (sửa `topUp`, thêm `getLedger`), `TicketOrderServiceImpl` (thêm `listMyTickets`), `LedgerEntryMapper` (MapStruct, mới), `LedgerEntryJdbcRepository` (thêm hai hàm JDBC thuần), `TicketDemoSeeder` (mới, `CommandLineRunner`).

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration — dùng lại đúng bảng P0 đã có (`tblLedgerEntry`, `tblPayment`, `tblTicketOrder`, `tblPassengerTicket`, `tblIdempotencyKey`).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm một giá trị enum (`IdempotencyScope.WALLET_TOPUP`), một DTO (`LedgerEntryResponse`), một mapper (`LedgerEntryMapper`), hai `ResponseMessage` mới (`GET_WALLET_LEDGER_SUCCESS`, `LIST_PASSENGER_TICKETS_SUCCESS`). Không thêm mã lỗi mới — dùng lại `IDEMPOTENCY_CONFLICT`, `IDEMPOTENCY_KEY_INVALID`, `UNAUTHORIZED` đã có.

### 3.2.2. Các API
`POST /wallets/{id}/top-up` đổi hình dạng: `idempotencyKey` chuyển từ thân yêu cầu sang header `Idempotency-Key` bắt buộc (1–70 ký tự), thêm mã 409 `IDEMPOTENCY_CONFLICT`. Hai endpoint đọc mới: `GET /wallets/{id}/ledger` (phân trang, lọc `from`/`to`), `GET /passenger-tickets/mine` (phân trang). Đã chạy `node scripts/export-openapi.mjs` và `--check` — `docs/api/thu.md` khớp server đang chạy.

### 3.2.3. Cơ sở dữ liệu và kết nối
Lệnh nạp tiền chạy trong đúng một giao dịch do `IdempotencyService.execute` mở (bỏ `@Transactional` thừa từng lồng thêm ở `WalletServiceImpl.topUp`, khớp đúng mẫu `TicketOrderServiceImpl.createOrder`). Sao kê ví dùng chỉ mục có sẵn `(TransitAccountId, PostedAt DESC)`, lọc khoảng ngày bằng cách thêm điều kiện `and PostedAt >= ?` / `<= ?` chỉ khi có giá trị, tránh lỗi PostgreSQL không suy được kiểu cho tham số rỗng.

## 3.3. Cài đặt phía client
Sửa `OrderSummary.tsx` hiện tên sản phẩm đã dịch thay vì mã thô. Viết lại `ProductPicker.tsx`, `OrderSummary.tsx`, `WalletTopUpForm.tsx`, `WalletLedgerList.tsx`, `MyTicketsList.tsx`, `RecommendationCard.tsx` theo layout "Cổng dịch vụ công". Viết màn `wallet` thật (số dư, nạp tiền, sao kê có lọc ngày và xem chi tiết) thay cho khung "Đang phát triển". Sửa `MyCardPanel.tsx`: tài khoản giao thông giờ lấy qua API riêng thay vì suy từ danh sách thẻ — lỗi có sẵn từ UNI-38 khiến người chưa từng có thẻ không bao giờ thấy nút kích hoạt QR. Sửa nhãn vai trò/quyền hạn ở `profile/page.tsx` sang tiếng Việt thân thiện (`features/profile/lib/accessLabel.ts`).

`WalletTopUpForm.tsx` giữ `Idempotency-Key` trong `useRef<{amountVnd, key}>`, tái dùng đúng khóa đó khi người dùng bấm lại với cùng số tiền (mất phản hồi mạng, double-click), chỉ sinh khóa mới khi số tiền đổi hoặc sau khi nạp thành công — sửa theo phát hiện Major của `auto-review` vòng 1 (xem `.vibe/UNI-72/REVIEW.md`, mục "Đã sửa"). Ca kiểm thử tương ứng: `frontend/tests/components/wallet/WalletTopUpForm.test.tsx`.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker, Node 24. `TicketDemoSeedScenarioTest` chạy trên cơ sở dữ liệu riêng (`unipass_ticket_demo_test`), tách khỏi `unipass_wallet_test` dùng chung bởi các test khác của UNI-26 — vì đây là test duy nhất ghi tiền thật vào tài khoản demo cố định `pax02`, dùng chung cơ sở dữ liệu sẽ làm lệch số dư 100.000đ mà `WalletDemoSeedScenarioTest` của UNI-26 đang kiểm. Lệnh chạy: `cd server && ./mvnw test -Dtest=WalletTopUpScenarioTest,WalletLedgerScenarioTest,TicketDemoSeedScenarioTest,LedgerEntryMapperTest,LedgerAppendOnlyScenarioTest,WalletDemoSeedScenarioTest`.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Nạp tiền, cùng khóa cùng số tiền | T1 | Gửi 2 lần: lần 2 trả lại đúng kết quả lần 1, một dòng sổ, số dư chỉ tăng một lần | Đạt |
| Nạp tiền, cùng khóa khác số tiền | T2 | 409 `IDEMPOTENCY_CONFLICT`, không cộng thêm dòng nào | Đạt |
| Độ dài khóa | T3 | Rỗng/thiếu/71 ký tự: 400; đúng 70 ký tự: thành công | Đạt |
| Lịch sử mua vé | T4 | Sau khi seed, `GET /passenger-tickets/mine` trả đúng 20 vé: 14 `MULTI_DAY`, 4 `MULTI_WEEK`, 2 `MULTI_MONTH` | Đạt |
| Sao kê, phân trang | T5 | 3 lần nạp tiền, `GET /ledger` trả đúng tổng số dòng, mới nhất trước | Đạt |
| Sao kê, lọc ngày | T6 | Lọc đúng khoảng `from`/`to` quanh 1 trong 3 lần nạp, chỉ trả đúng dòng đó | Đạt |
| Seeder chạy lại | T7 | Lần 2 không tạo thêm dòng, vẫn 20 vé, số dư vẫn 600.000đ | Đạt |
| Số dư sau seed | T8 | 100.000 (UNI-26) + 3.000.000 (nạp) − 2.500.000 (20 vé) = 600.000đ | Đạt |
| Seeder không lan module khác | T9 | Số dòng `tblRoute`/`tblStop`/`tblPassengerEntitlement`/`tblSettlementRun` không đổi sau khi chạy lại seeder | Đạt |
| Sao kê, không phải chủ | T10 | Người khác đọc `GET /ledger` của tài khoản không phải mình: 403 | Đạt |
| Sao kê, ví trống | T11 | Ví chưa giao dịch: trả trang rỗng, không lỗi | Đạt |

**Hàng kiểm thử đơn vị:**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | `LedgerEntryMapper` map đủ 7 trường thống kê, không lộ `rideId`/`ticketOrderId`/`paymentId`/`reversalOfLedgerEntryId` | Đạt |
| U2 | Dấu vân tay nạp tiền phân biệt theo số tiền (gộp vào T2, không tách unit test vì chỉ là một dòng nối chuỗi) | Đạt |

**Màn hình (`approve ui`, người dùng tự kiểm bằng `npm run dev`):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| S1 | `OrderSummary` hiện tên sản phẩm đã dịch, không còn mã thô | Đạt |
| S2 | 5 màn dùng đúng token màu/spacing (`check-design-tokens.mjs`: OK, 102 file) | Đạt |
| S3 | Màn ví: số dư, nạp tiền, sao kê phân trang + lọc ngày + xem chi tiết | Đạt |
| S4 | Màn mua vé có tab xem lại vé đã mua | Đạt |

**Kiểm chung:** `npx eslint .` sạch cho mọi file của task này (2 lỗi `react-hooks/set-state-in-effect` tự sửa, 3 lỗi còn lại ở màn hình cổng soát vé của UNI-59/UNI-71, không thuộc phạm vi task này). `npm test` (Vitest): 226/226 đạt lúc duyệt bước 4 (sửa 1 test cũ của UNI-38 theo đúng chữ nút mới); sau khi `auto-review` vòng 1 tìm và sửa phát hiện Major F7 (xem mục 3.3), thêm 3 ca mới cho `WalletTopUpForm`, chạy lại toàn bộ: **229/229 đạt**. `npm run build`: thành công, đủ 21 route tĩnh. `check-i18n.mjs`: OK, 467 khóa × 2 ngôn ngữ.

**Lỗi có sẵn, không do task này:** chạy thử diện rộng phát hiện `TicketOrderHttpScenarioTest` và một số scenario test khác báo `NoUniqueBeanDefinitionException` cho bean `EntitlementService`. Dựng `git worktree` tạm tại commit cuối cùng trước khi nhánh này có bất kỳ thay đổi nào và chạy lại đúng các test đó: lỗi giống hệt, xác nhận đây là lỗi môi trường/test có sẵn của module khác, không liên quan tới UNI-72.

**Đối chiếu spec** (chép từ SPECS.md §6, cập nhật sau `auto-review` vòng 1). Kết luận: `KHỚP SPEC` — không còn Major/Blocker mở sau khi sửa F7 (client chưa tái dùng `Idempotency-Key` khi thử lại) và F8 (bình luận lỗi thời), chi tiết `.vibe/UNI-72/REVIEW.md`.

## 3.5. Các giao diện kết quả
5 màn hình hành khách theo cùng một ngôn ngữ thiết kế "Cổng dịch vụ công": dải tiêu đề đặc màu xanh chữ trắng, khung viền rõ, bố cục nhãn-giá trị từng dòng có gạch ngang. Ảnh chụp màn hình không đính kèm trong tài liệu nguồn này; xem trực tiếp `npm run dev` tại các route `/tickets`, `/card`, `/recommendations`, `/wallet`, `/profile`.

Kết đoạn: 11 ca kịch bản và 2 hàng đơn vị của phần sửa lỗi nạp ví, sao kê ví và lịch sử mua vé đều đạt trên PostgreSQL thật; 4 ca màn hình được người dùng tự xác nhận qua `approve ui`. Gọi nạp tiền hai lần cùng khóa chỉ trừ tiền một lần ở cả hai phía — backend qua `IdempotencyService.execute`, và trình duyệt qua việc `WalletTopUpForm` tái dùng đúng khóa cũ khi bấm lại cùng số tiền (sửa sau `auto-review` vòng 1) — đúng lỗi mà task này được giao sửa.
