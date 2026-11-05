# DELIVERY: UNI-72 — Sao kê ví, lịch sử vé, seed dữ liệu demo pax02, nâng cấp 5 màn hình hành khách

## 1. Tóm tắt những gì đã lên code

**Backend (`server/`, module Thu — Tuấn Anh)**

- Sửa lỗi nạp đôi khi gọi lại cùng khóa idempotency ở `POST /wallets/{id}/top-up` (Q8): thêm scope `WALLET_TOPUP` vào `IdempotencyScope`, chuyển `idempotencyKey` từ body sang header `Idempotency-Key`, bọc `WalletServiceImpl.topUp` qua `IdempotencyService.execute(...)` đúng khuôn `TicketOrderServiceImpl.createOrder`.
- API mới `GET /wallets/{transitAccountId}/ledger` (Q7): sao kê ví có phân trang + lọc theo khoảng ngày (`from`/`to`), không lộ các khóa ngoại kỹ thuật (`rideId`/`ticketOrderId`/`paymentId`) ra response.
- API mới `GET /passenger-tickets/mine` (Q1): lịch sử vé đã mua của tài khoản đang đăng nhập, phân trang, mới nhất trước.
- `TicketDemoSeeder` (dev only, cờ `SEED_TICKET_DEMO`): nạp 3.000.000đ + tạo 20 vé thật cho tài khoản demo pax02 (14 MULTI_DAY, 4 MULTI_WEEK, 2 MULTI_MONTH) qua đúng `WalletService.topUp`/`TicketOrderService.createOrder`/`payOrder`, không ghi tay số liệu, idempotent khi chạy lại.
- Sửa 1 bình luận lỗi thời (F2, không đổi logic) trong `IdempotencyKeys.java`.

**Frontend (`frontend/`)**

- Nâng cấp 5 màn hình hành khách (vé, thẻ, đề xuất vé, ví điện tử, hồ sơ) theo hướng thiết kế "Cổng dịch vụ công" đã chốt qua `AskUserQuestion`: `PageHero`, `FormPanel`/`FormPanelRow`/`FormPanelTitle`/`FormPanelActions` dùng chung.
- Màn Ví điện tử mới hoàn toàn: số dư, nạp tiền (có `Idempotency-Key` header), sao kê chi tiết từng dòng (Drawer xem chi tiết).
- Màn Vé: thêm tab "Vé đã mua" (`MyTicketsList`), sửa lỗi hiện mã sản phẩm thô (`MULTI_MONTH`) thay vì nhãn tiếng Việt.
- Màn Hồ sơ: dịch 11 mã vai trò + 19 mã quyền RBAC sang tiếng Việt thay vì hiện mã kỹ thuật.
- Sửa lỗi chặn demo: `MyCardPanel` không hiện nút "Kích hoạt thẻ ảo" cho tài khoản chưa từng có thẻ.
- **Sửa F1 (vòng review tự động, Major):** `WalletTopUpForm.tsx` trước đó sinh `Idempotency-Key` mới mỗi lần bấm "Nạp tiền", kể cả khi đó là bấm lại sau khi mất phản hồi mạng — phá đúng cơ chế chống nạp đôi vừa sửa ở backend (Q8). Sửa bằng `useRef` tái dùng khóa theo đúng số tiền của lần nạp đang thử, chỉ sinh khóa mới khi số tiền đổi hoặc sau khi nạp thành công. Thêm `frontend/tests/components/wallet/WalletTopUpForm.test.tsx` (3 ca) để khóa hành vi này lại.

## 2. Danh sách file đã stage (vòng này)

Phần lớn mã nguồn của task (controller/service/repository/mapper/DTO backend, các màn hình frontend, test backend) đã nằm trong commit `8b27ebf UNI-72: snapshot UI` có sẵn trên nhánh `feat/UNI-72`. Vòng này chỉ còn phần sửa theo chuỗi review tự động bước 4 + tài liệu, đã `git add`:

```
docs/api/do.md
docs/api/openapi.json
docs/api/thu.md
docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md
docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-72-sao-ke-vi-lich-su-ve-du-lieu-demo.md
frontend/src/features/wallet/components/WalletTopUpForm.tsx
frontend/tests/components/tickets/BuyTicketFlow.test.tsx
frontend/tests/components/wallet/WalletTopUpForm.test.tsx
server/src/main/java/vn/unipass/service/calculator/IdempotencyKeys.java
.vibe/UNI-72/SESSION.md
.vibe/UNI-72/SPECS.md
.vibe/UNI-72/TEST.md
.vibe/UNI-72/REVIEW.md
.vibe/UNI-72/REVIEW-2.md
```

(`.vibe/UNI-72/DELIVERY.md` — file này — stage sau khi ghi xong, trước khi commit.)

## 3. Commit message đề xuất

```
UNI-72: fix idempotency key reuse on wallet top-up retry, complete review and docs
```

## 4. Chạy và triển khai

- Backend: `cd server && ./mvnw spring-boot:run` (hoặc `docker compose up -d --build server`).
- Frontend: `cd frontend && npm run dev` (hoặc `npm run build && npm start` để kiểm bản release).
- Seed dữ liệu demo đầy đủ (ví + vé pax02): đặt `SEED_WALLET_DEMO=true`, `SEED_TICKET_DEMO=true` trong `.env` trước khi khởi động server lần đầu trên database trống (seeder idempotent, chạy lại không nhân đôi dữ liệu).

## 5. Biến môi trường (chỉ tên, không có giá trị bí mật)

| Biến | Ý nghĩa |
|---|---|
| `SEED_WALLET_DEMO` | Bật seeder ví demo (đã có từ UNI-26) |
| `SEED_TICKET_DEMO` | Bật `TicketDemoSeeder` (mới, task này) — cần `SEED_WALLET_DEMO=true` chạy trước |
| `SEED_ENTITLEMENT_CATALOG` | Bật seed danh mục entitlement (đã có, bổ sung passthrough Docker Compose) |

## 6. Kết quả test (bước 4)

- Backend: `WalletTopUpScenarioTest` 25/25, `WalletLedgerScenarioTest` 4/4, `TicketDemoSeedScenarioTest` 4/4, `LedgerEntryMapperTest` 2/2, `LedgerAppendOnlyScenarioTest` 3/3, `WalletDemoSeedScenarioTest` 2/2 — toàn bộ PASS (bằng chứng: `server/target/surefire-reports/`).
- Frontend: `npm test` 229/229 PASS (226 ca cũ + 3 ca mới cho `WalletTopUpForm`), `npm run build` thành công.
- Lỗi `NoUniqueBeanDefinitionException: EntitlementService` ở một nhóm test khác (`TicketOrderHttpScenarioTest` và tương tự) đã xác nhận có sẵn từ trước UNI-72 (dựng `git worktree` ở commit `5c11a4d`, lỗi giống hệt) — ngoài phạm vi, không sửa.
- Chuỗi review tự động: `auto-review` (F1 Major, F2 Minor — đã sửa, có bằng chứng test), `auto-review-docs` (đồng bộ tài liệu), `auto-review-round2` (3/3, không phát hiện mới). Kết luận cuối (`SPECS.md` mục 6): `KHỚP SPEC`.

## 7. Thay đổi thiết kế cần báo team

Không có. Không thêm/sửa/đổi tên bảng hay cột nào trong `docs/database/`. `TopUpRequest.idempotencyKey` chuyển từ body JSON sang header HTTP `Idempotency-Key` — đây là thay đổi hình dạng API (contract), không phải thay đổi schema bảng; đã ghi trong `SPECS.md`/`PLAN.md`, không cần ghi vào "Nhật ký thay đổi thiết kế" của `docs/database/`.
