# Session

- Jira: UNI-38
- Title: Ba màn hình hành khách — mua vé & thanh toán (T16a), Thẻ của tôi & QR 30s (T16b), xem gợi ý (T16c)
- Session: 2026-11-02
- Status: done
- Updated: 2026-11-03

## Task

Người dùng giao 02/11/2026, nguyên văn:

> UNI 38 T16a. Màn hình mua vé và thanh toán (L, phụ thuộc T8), T16b. Màn hình «Thẻ của tôi», QR 30 giây (M, phụ thuộc T6), T16c. Màn hình xem gợi ý (S, phụ thuộc T15) — Quy tắc chung: chạy trên điện thoại. vi/en, mặc định vi. Theo unipass-frontend và unipass-design-system. Không tính giá trong component.

Nhánh `feat/UNI-38` tạo từ `develop` (sau khi UNI-37 merge qua PR #58).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-02 | 0 | opened | Tạo `.vibe/UNI-38/`, nhánh `feat/UNI-38` từ `develop` |
| 2026-11-02 | 1 | research | Đọc `frontend/` hiện có (route group `(dashboard)`, `PASSENGER_NAV_ITEMS` đã có `tickets`/`card`/`wallet`/`history`/`profile`, `PagePlaceholder` cho các trang chưa làm), `docs/api/thu.md` (TicketOrder, FareMedium, Wallet — đã có đủ endpoint cho T16a/T16b), `.cursor/rules/unipass-frontend.mdc`, `unipass-nextjs.mdc`, `unipass-frontend-i18n.mdc`, `unipass-design-system` (`src/styles/tokens.css`, `check-design-tokens.mjs`) |
| 2026-11-02 | 1 | phát hiện | T16c (xem gợi ý) **không có endpoint đọc nào** — UNI-37 SPECS §3 ghi rõ "không có API đọc" cho `tblTicketRecommendation`. Cần thêm một endpoint đọc nhỏ, hoặc coi T16c nằm ngoài phạm vi thực được tới khi có endpoint đó |
| 2026-11-02 | 1 | phát hiện | T16a (mua vé) không có endpoint liệt kê sản phẩm/giá — nhưng `POST /ticket-orders` đã tự trả giá cố định theo ngày/hạng khi tạo đơn ("Fixes the price of every line at today's price"), nên màn hình có thể dùng chính bước "tạo đơn" làm bước xem giá trước khi trả tiền, không cần endpoint liệt kê giá mới |
| 2026-11-02 | 1 | phát hiện | Chưa có thư viện vẽ QR nào trong `frontend/package.json` — cần thêm một thư viện (ví dụ `qrcode.react`) cho T16b, phải hỏi trước khi dùng (`unipass-nextjs`: "Do not add... a second... unless that task's References row re-approves") |
| 2026-11-02 | 1 | phát hiện | Chưa có Playwright trong repo (`frontend/playwright.config.ts` không tồn tại) — các màn hình đều là Client Component tương tác (form, polling QR), Vitest + RTL đủ dùng, không cần dựng Playwright lần đầu cho task này trừ khi một ca cụ thể cần điều hướng trang thật |
| 2026-11-02 | 1 | phát hiện (nghiêm trọng hơn) | Không có endpoint nào trả `transitAccountId` của người đăng nhập (`GET /auth/me` không có, `GET /fare-media/mine` chỉ có nếu đã có thẻ — trứng-gà). Cần cho cả T16a và T16b, không chỉ T16c |
| 2026-11-02 | 1 | hỏi và trả lời | AskUserQuestion: (1) thêm `GET /api/v1/transit-accounts/mine` → Thêm ngay; (2) thêm `GET /api/v1/ticket-recommendations/mine` cho T16c → Thêm ngay; (3) thư viện vẽ QR → `qrcode.react` |
| 2026-11-02 | 1 | spec written | `SPECS.md` viết xong, Q1-Q5 đều đã có Trả lời. Chờ `approve 1` |
| 2026-11-02 | 1 | approved | `approve 1` |
| 2026-11-02 | 2 | auto-advance | `agent-gate.json` → `step: 2`, `approvedThrough: 1` |
| 2026-11-02 | 2 | phát hiện mới, nghiêm trọng hơn Q1 | Lúc dò code thật cho Q1 (`PassengerFareMediumServiceImpl.listMine()`), phát hiện: không có đoạn mã nào trong toàn bộ `service/impl/` từng tạo `tblTransitAccount` — một hành khách mới đăng ký hôm nay theo đúng mã hiện có không bao giờ có `transitAccountId`. Dừng lại hỏi (câu hỏi mới sau `approve 1`) |
| 2026-11-02 | 2 | hỏi và trả lời | AskUserQuestion: get-or-create trong `GET /transit-accounts/mine` → chọn. Ghi vào `SPECS.md` Q6 |
| 2026-11-02 | 2 | plan written | `PLAN.md` (hai endpoint đọc mới, `qrcode.react`, route mới `/recommendations`, ba luồng frontend) và `TEST.md` (T1-T15). Chờ `approve 2` |
| 2026-11-02 | 2 | approved | `approve 2` |
| 2026-11-02 | 3 | auto-advance | `agent-gate.json` → `step: 3`, `approvedThrough: 2` |
| 2026-11-02/03 | 3 | implemented (backend) | `PassengerAccountService`/`Impl` (get-or-create, Q6), `TransitAccountController` (`GET /transit-accounts/mine`). Thêm `findActiveForMyAccount()` vào `TicketRecommendationService`/`Impl`, repo finder mới, mapper, `TicketRecommendationController` (`GET /ticket-recommendations/mine`). `OpenApiConfig` thêm hai path. `./mvnw compile` sạch |
| 2026-11-03 | 3 | implemented (frontend) | Cài `qrcode.react@4.2.0`. `src/types/{wallet,ticket}.ts`, bốn service mới, sửa `apiClient.ts` thêm `headers` (phát hiện lúc viết code, cập nhật `PLAN.md`). Ba màn hình: `tickets/page.tsx` (`BuyTicketFlow`+`ProductPicker`+`OrderSummary`), `card/page.tsx` (`MyCardView`+`QrDisplay`+`ActivateCardButton`), `recommendations/page.tsx` (`RecommendationCard`, route mới). `navConfig.ts` thêm mục `recommendations`. `vi.json`/`en.json` thêm namespace `ticket`, `card`, `recommendation`. `npx tsc --noEmit` sạch |
| 2026-11-03 | 3a | awaiting ui | `agent-gate.json.ui` → `pending`. Gửi bảng màn hình cho người dùng, chờ `approve ui` trước khi lint/check-i18n/check-design-tokens/test |
| 2026-11-03 | 3a | approved | `approve ui`. `agent-gate.json.ui` → `approved` |
| 2026-11-03 | 3 | checks | `npx eslint` (file của task) sạch. `check-i18n.mjs`: OK (314 keys × 2 locales). `check-design-tokens.mjs`: OK (74 files) |
| 2026-11-03 | 3 | tự soát (unipass-review) | Không có chỗ nào tính giá/tiết kiệm ở component — mọi số hiển thị (`order.totalAmountVnd`, `ticket.pricePaidVnd`, `recommendation.estimatedSavingVnd`/`baselineCostVnd`) lấy thẳng từ response, chỉ `toLocaleString` để hiện. `Idempotency-Key` sinh ở client cho mỗi lần gọi `POST /ticket-orders`/`payments`, đúng hợp đồng đã có. Không có Blocker/Major tự thấy — chờ người dùng đọc trước khi chạy test |
| 2026-11-03 | 3 | approved | "chạy tiếp bước 4" → hiểu là cho phép chạy test (approve 3) |
| 2026-11-03 | 4 | auto-advance | `agent-gate.json` → `step: 4`, `approvedThrough: 3` |
| 2026-11-03 | 4 | tests viết | Backend: `TransitAccountScenarioTest` (T1-T3, get-or-create, dùng fixture `passengerWithoutAccount()` riêng vì `newWallet()` luôn tự tạo account). Thêm T4-T6 vào `TicketRecommendationScenarioTest` (`findActiveForMyAccount`, dùng `asRider`). Frontend: `tests/components/{tickets/BuyTicketFlow,card/MyCardView,recommendations/RecommendationCard}.test.tsx` (T7-T15), dùng `tests/support/fakeApi.ts` có sẵn |
| 2026-11-03 | 4 | lỗi & sửa lúc viết test | (1) Thiếu `setCsrfCookie()` trước mọi `POST` giả lập — sửa theo đúng mẫu `ChangePasswordForm.test.tsx`. (2) Dùng `toBeInTheDocument`/`toHaveAttribute` (jest-dom) nhưng repo không cài jest-dom — không có test nào khác dùng matcher đó; sửa về `getByText` (tự ném lỗi nếu thiếu) và so `.getAttribute()` trực tiếp. (3) Phát hiện bug thật: `ProductPicker`/`OrderSummary`/`MyCardView`/`RecommendationCard` dùng `fallback` là mã thô (`"MULTI_MONTH"`, `"STANDARD"`) thay vì nhãn tiếng Việt — vì `useTranslation()` không có `I18nProvider` trong test cô lập chỉ trả đúng `fallback`. Sửa cả bốn component dùng nhãn tiếng Việt đúng làm fallback (gộp chung logic gói vé vào `features/tickets/lib/productLabel.ts` để không lặp) |
| 2026-11-03 | 4 | chạy test | Backend: `TransitAccountScenarioTest` 3/3, `TicketRecommendationScenarioTest` 11/11. Cả bộ Spring Boot: 593/593. Frontend: ba file mới 9/9. Chạy cả bộ `npm test`: 1 lỗi — `navConfig.test.ts` U2 mong đợi 5 mục passenger nav, nay có 6 (`/recommendations`). Sửa số và danh sách route. Chạy lại cả bộ: **217/217 Đạt**. `npm run build` thành công |
| 2026-11-03 | 4 | docs | `scripts/unipass.sh docs`: export=ok, check=ok (`docs/api/thu.md`, `openapi.json` thêm hai endpoint mới). Viết `docs/overview/chuong-{1,2,3}/tuan-anh/uni-38-man-hinh-hanh-khach.md`, thêm dòng `docs/overview/00-muc-luc.md`. `SPECS.md` §6 → `KHỚP SPEC` |
| 2026-11-03 | 4 | review round 1 | `auto-review` → `REVIEW.md`: `KHÔNG KHỚP`. 2 Major xác nhận (Đ1 `save()` không `flush` nên race hai lần gọi `findMine()` không bị bắt đúng lúc; Đ2 `findActiveForMyAccount()` `@Transactional(readOnly=true)` nhưng có thể lồng nhánh ghi của `findMine()`, Postgres sẽ từ chối INSERT trong giao dịch chỉ-đọc), 1 Minor xác nhận (Đ3 sai chuỗi lỗi `TICKET_ORDER_NOT_PAYABLE`). 1 câu hỏi CRITICAL (R1: Idempotency-Key sinh mới mỗi lần gọi, không bao giờ tái dùng khi thử lại) |
| 2026-11-03 | 4 | fix Đ1-Đ3 | `PassengerAccountServiceImpl.openAccount`: `save()` → `saveAndFlush()` (Đ1). Bỏ `@Transactional(readOnly=true)` khỏi `findActiveForMyAccount()` (Đ2) — thêm test T16 (hành khách mới gọi `/recommendations` trước `/tickets`/`/card`, dùng fixture mới `WalletScenarioSupport.newPassengerWithoutAccount()`, gộp từ `TransitAccountScenarioTest` lên lớp cha để dùng chung). Sửa chuỗi lỗi `ticketErrorMessage.ts` (Đ3) |
| 2026-11-03 | 4 | hỏi và trả lời R1 | AskUserQuestion: giữ cùng Idempotency-Key khi thử lại cùng hành động → chọn. Sửa `ticketOrderService.ts` (key truyền vào, không tự sinh), `ProductPicker.tsx` (key ổn định theo gói đang chọn), `BuyTicketFlow.tsx` (key trả tiền ổn định theo đơn). Ghi vào `SPECS.md` R1 |
| 2026-11-03 | 4 | chạy lại test | `TransitAccountScenarioTest` 3/3, `TicketRecommendationScenarioTest` 12/12 (có T16 mới). Cả bộ Spring Boot: 594/594. Frontend: `npx tsc --noEmit` sạch, `npx eslint` sạch (sau khi sửa 2 warning `exhaustive-deps` bằng cách đổi dep sang `[order]` và lồng `selected` vào chính giá trị key), cả bộ `npm test` 217/217 |
| 2026-11-03 | 4 | docs sau sửa | `auto-review-docs` sửa `docs/overview/chuong-3-.../uni-38...md §3.3.3` khớp cách sinh `Idempotency-Key` đã sửa theo R1 |
| 2026-11-03 | 4 | review round 2 | `auto-review-round2` → `REVIEW-2.md`: **3/3**. Hai Minor không chặn: N1 (không có test Vitest nào xác minh thật việc giữ nguyên `Idempotency-Key` khi thử lại — rủi ro hồi quy âm thầm cho R1), N2 (chương 2 overview còn chữ "save" thay vì "saveAndFlush" theo Đ1) |
| 2026-11-03 | 4 | fix N1/N2 | Thêm T17 vào `BuyTicketFlow.test.tsx`: lỗi mạng lần đầu, thử lại, hai lần gọi `POST /ticket-orders` có cùng header `Idempotency-Key` (N1). Gặp một chi tiết test: nút Ant Design giữ icon loading ẩn (`aria-label="loading"`) trong DOM sau lần dùng đầu, đổi tên truy cập — sửa bằng khớp lỏng `/Xem giá/` cho lần bấm lại. Sửa chữ "save"→"saveAndFlush" ở chương 2 (N2). Chạy lại: `BuyTicketFlow.test.tsx` 5/5, cả bộ Vitest 218/218 |
| 2026-11-03 | 4 | awaiting approval | Mọi test đạt, `KHỚP SPEC`, review round 2 3/3, không còn Blocker/Major/CRITICAL nào mở. `agent-gate.json` → `awaitingApproval: true`. Chờ `approve 4` |
| 2026-11-03 | 4 | approved | `approve 4` |
| 2026-11-03 | 5 | auto-advance | `agent-gate.json` → `step: 5`, `approvedThrough: 4` |
| 2026-11-03 | 5 | delivered | `DELIVERY.md` viết xong. `git add` đúng file của task (backend 2 endpoint mới, frontend 3 màn hình, test, docs, cả `.vibe/UNI-38/`) — không stage `.mcp.json`, `.vibe/UNI-37/DELIVERY.md`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (việc khác), `.cursor/agent-gate.json`. Đề xuất message `UNI-38: thêm màn hình mua vé & thanh toán, Thẻ của tôi & QR, xem gợi ý vé (hành khách)` |
| 2026-11-03 | 5 | approved | `approve 5` ("rồi đó, tôi push và merge rồi"). Commit `1dbc806`, PR #61, merged vào `origin/develop` — xác nhận bằng `git merge-base --is-ancestor 1dbc806 origin/develop`. `.cursor/agent-gate.json` reset về rỗng. Status → `done` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Endpoint mua vé/thanh toán | `docs/api/thu.md` §TicketOrder | `POST /ticket-orders` (tạo đơn, trả giá cố định), `POST /ticket-orders/{id}/payments` (trả bằng WALLET, idempotency key) — đủ cho T16a |
| Endpoint thẻ/QR | `docs/api/thu.md` §FareMedium | `POST /fare-media/app-qr`, `GET /fare-media/mine`, `GET /fare-media/{id}/qr` (30 giây, "Fetch a new one every 30 seconds"), `POST /fare-media/{id}/block` — đủ cho T16b |
| Endpoint đọc gợi ý | `docs/api/thu.md` (không có), `.vibe/UNI-37/SPECS.md §3` | Không có — T16c cần thêm một `GET` nhỏ, chưa có trong PLAN gốc |
| Route đã có cho ba màn hình | `frontend/src/app/(dashboard)/{tickets,card}/page.tsx`, `navConfig.ts` | Đã có route `/tickets` (PagePlaceholder) và `/card` (PagePlaceholder) trong `PASSENGER_NAV_ITEMS`; không có route cho "xem gợi ý" — cần thêm |
| Giá vé hiển thị trước khi mua | `docs/database/00-danh-gia-va-pham-vi.md` ("Sản phẩm vé... chỉ ba vé ngày/tuần/tháng, cố định") | Tên ba gói là dữ liệu tĩnh, không phải "giá" — hiển thị tên gói ở component không vi phạm "không tính giá"; số tiền hiển thị luôn lấy từ response API, không hardcode |
