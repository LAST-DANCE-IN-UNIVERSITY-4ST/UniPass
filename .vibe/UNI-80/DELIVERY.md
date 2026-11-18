# DELIVERY: UNI-80 — Đại cải tạo giao diện hành khách và rà soát backend ví, nạp tiền, lịch sử

Trạng thái: giao theo `approve 4` của người dùng ngày 2026-11-11. **Kết luận rà soát là `KHÔNG KHỚP`** (`REVIEW.md`; `REVIEW-2.md` chấm 0/3). Người dùng gửi `approve 4` mà chưa trả lời R1, R4, R5; UniBot áp mặc định đã đề xuất và ghi ở mục 7. Không có chữ "KHỚP SPEC" nào trong tài liệu này.

## 1. Việc đã làm

**Giao diện hành khách (Thu, Tuấn Anh; phần lịch sử và tìm chuyến thuộc Đo, Bảo, ghi ở `docs/report/00-phan-cong.md`)**

- Menu còn 5 mục: Trang chủ `/home`, Vé `/tickets`, Ví `/wallet`, Chuyến đi `/trips`, Hồ sơ. Mỗi mục một icon. `/card`, `/history`, `/recommendations` chuyển hướng. Sau đăng nhập hành khách vào `/home`.
- `PageHero` có chế độ `compact`; bỏ banner cảnh quan và ba chip trống nghĩa ở trang hành khách.
- Trang chủ: ba nút, mã QR, vé đang dùng kèm đếm ngược; số dư chỉ hiện khi chưa có vé đang dùng.
- Vé: hai tab (Vé của tôi, Mua vé); vé chia nhóm "Đang dùng" và "Đã hết hạn".
- Ví: thẻ số dư; tab Giao dịch (chip Tất cả / Nạp / Chi tiêu / Hoàn) và tab Nạp tiền (mệnh giá nhanh, nhãn kênh nạp lấy từ máy chủ); trang kết quả nạp có số tiền, mã giao dịch, hạn, "Kiểm tra lại"; biên lai PDF.
- Chuyến đi: một ô tìm cho giờ chạy và tuyến & bản đồ; lịch sử chuyến có lọc ngày, loại xe, tìm tên; thẻ "Gợi ý" ghi đang phát triển.

**Backend**

- `GET /wallets/{id}/ledger`: thêm `category`; `from` sau `to` trả 400.
- `GET /rides/mine`: thêm `from`, `to`, `mode`, `q`.
- `GET /wallets/{id}/balance`: thêm `topUpChannel`.
- `GET /payments/zalopay/return`: trả `TopUpReturnResponse` gọn (có `paidAt`), hỏi ZaloPay tối đa một lần mỗi 2 giây cho mỗi đơn.
- Không đổi bảng, cột, migration; không thêm thư viện; không đổi công thức giá.

## 2. File đã stage

Backend (`server/src/main/java/vn/unipass/`): `controller/{RideController,WalletController,ZaloPayCallbackController}`, `dto/response/wallet/{WalletBalanceResponse,TopUpReturnResponse}`, `mapper/{TopUpPaymentMapper,WalletMapper}`, `repository/RideJdbcRepository`, `service/{RideHistoryService,TopUpPaymentService,WalletService}`, `service/impl/{RideHistoryServiceImpl,TopUpPaymentServiceImpl,WalletServiceImpl}`, `domain/ride/RideHistoryFilter`, `enums/{LedgerCategory,TopUpChannel}`, `service/calculator/LedgerCategoryRules`.

Kiểm thử backend (`server/src/test/java/vn/unipass/`): `wallet/{FakeZaloPayGatewayClient,TicketCancelScenarioTest,WalletStatementScenarioTest,ZaloPayTopUpScenarioTest,RideHistoryFilterScenarioTest}`, `mapper/TopUpReturnMapperTest`, `service/{LedgerCategoryRulesTest,TopUpChannelTest}`.

Frontend (`frontend/src/`): `app/(dashboard)/{card,history,recommendations,profile,wallet,home,trips}/page.tsx`, `components/layout/{PageHero,navConfig}`, `features/auth/lib/destination`, `features/card/components/MyCardPanel`, `features/home/`, `features/trips/`, `features/ride/{components/RideHistoryList,components/RideHistoryFilters,lib/rideFilter}`, `features/tickets/{components/*,lib/ticketGrouping}` (MyTicketsList, OrderSummary, RouteExplorer, TicketDetailModal, TicketsScreen), `features/timetable/components/PublishedTimetable`, `features/wallet/{components/*,lib/topUpReceiptPdf}`, `lib/i18n/dictionaries/{vi,en}.json`, `services/{rideService,walletService}`, `types/wallet.ts`, `public/zalopay.js` (một dòng: `isDebug = false`).

Kiểm thử frontend (`frontend/tests/`, `frontend/e2e/`): `components/auth/{LoginForm,RegisterForm,SessionGate}`, `components/layout/{BottomNav,ProtectedRoute,SidebarNavigation}`, `components/wallet/{TopUpResultPanel,WalletLedgerList,WalletPanel,WalletTopUpForm}`, `unit/auth/destination`, `unit/layout/navConfig`, `unit/{ride,tickets,wallet}/`, `e2e/{helpers/passengerApi.ts,trips-filters.spec.ts,wallet-topup-flow.spec.ts}`.

Tài liệu: `docs/api/{chia-duyet.md,do.md,openapi.json,thu.md}` (sinh lại bằng `scripts/unipass.sh docs`, `check=ok`; **có kèm thay đổi API của task khác** đã có sẵn trong cây làm việc), `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-80-giao-dien-hanh-khach.md`, `docs/overview/chuong-3-cai-dat-kiem-thu/{tuan-anh/uni-80-giao-dien-hanh-khach.md,bao/uni-80-loc-lich-su-chuyen-di.md}`, `docs/report/00-phan-cong.md`, `docs/deploy/zalopay-sandbox.md`, cả thư mục `.vibe/UNI-80/`.

**Không stage** (không thuộc UNI-80): `.env.example`, `.vibe/UNI-79/SESSION.md` (có hai dòng ghi chú về UNI-80; để anh/chị gộp vào commit UNI-79 nếu muốn), `node_modules/`, tệp PDF trong `assets/`, các migration `V33`–`V36` (đổi tên do người khác), `.cursor/agent-gate.json`.

## 3. Tin nhắn commit đề xuất

```
UNI-80: redesign the passenger screens and filter the wallet statement and ride history
```

Gợi ý nội dung thân: menu 5 mục, trang chủ, trang chuyến đi; chip sổ cái; lọc lịch sử chuyến; kênh nạp tiền từ máy chủ; kết quả nạp gọn và biên lai PDF.

## 4. Chạy và triển khai

1. `cd server && bash mvnw -q compile`; `bash scripts/unipass.sh docs` để sinh lại `docs/api` nếu đổi API.
2. Frontend: `cd frontend && npm run dev`. Địa chỉ `/home`, `/tickets`, `/wallet`, `/trips`.
3. Không có migration mới. Không cần seed mới.
4. Người dùng tự commit, đẩy và triển khai.

## 5. Biến môi trường

Không thêm biến mới. `ZALOPAY_ALLOW_PRODUCTION` đã thêm ở UNI-79 (mặc định `false`). Chưa đổi `ZALOPAY_KEY1` và `ZALOPAY_KEY2` (xem mục 7).

## 6. Kết quả kiểm thử (chi tiết ở `TEST.md`)

- Backend theo nhóm: ví, sổ cái, lịch sử chuyến, ZaloPay, quy tắc nhóm đạt (83 ca sau khi sửa 3 ca dữ liệu mẫu); vé, giá, phân bổ đạt trừ `TapRideScenarioTest.T6`; số khoá 8.595, 18.625, 4.000, 216.585 + 83.415 đạt ở các bộ kiểm giá và phân bổ.
- Lần chạy toàn bộ backend một lượt báo lỗi hàng loạt do Postgres hết kết nối ("too many clients"); không dùng.
- Frontend: Vitest 337 đạt, 7 lỗi không do UNI-80; Playwright 5 ca đạt; `tsc`, `eslint`, `check-i18n`, `check-design-tokens` sạch.
- Lỗi có sẵn, không do UNI-80: `TapRideScenarioTest.T6` và `NetworkDemoSeederTest` (mã ga đổi ở UNI-79), `WalletTopUpScenarioTest.t15`, `PhysicalCardRequestScenarioTest`, `TicketDemoSeedScenarioTest`, `SchemaMigrationTest`, `SupabaseEvidenceStorageTest` và bảy ca Vitest.
- Chưa có ca: T22 (cổng từ chối đơn), S15 (trợ năng). Chưa chụp lại: S10, S12.

## 7. Việc còn mở và mặc định đã áp dụng

| Mã | Nội dung | Mặc định UniBot đã áp dụng vì chưa có trả lời |
|---|---|---|
| R1, F3 | Q16 yêu cầu tách `createOrder` khỏi giao dịch DB | **Không làm.** Giao dịch idempotency bao cả bước tạo đơn; cổng từ chối thì không để lại đơn `PENDING`. Cần anh/chị ghi lý do vào Answer hoặc yêu cầu làm |
| R5, F1 | `ZALOPAY_KEY1/2` ghi sẵn trong `scripts/init-env.mjs` và giá trị mặc định sau dấu `:` | **Giữ** (bộ sandbox công khai). Trái quy tắc "không đặt khoá vào cấu hình"; cần quyết trước khi dùng ngoài demo |
| R4 | G1–G12 của `PLAN.md` | Coi như xác nhận |
| Phạm vi | Sổ cái tải toàn bộ dòng rồi cắt trang trong bộ nhớ; giới hạn 2 giây của `/return` chỉ đúng với một máy chủ và theo mã đơn | Chưa sửa; cần cho môi trường sản xuất |

## 8. Thay đổi thiết kế cần báo team

Không có. Không bảng, cột hay migration nào bị xoá, đổi tên hay chuyển. Chạm vào phần của Bảo (lịch sử chuyến và tra cứu chuyến) chỉ thêm tham số lọc và màn hình; logic ghi chuyến, ghép quẹt, cước không đổi. Lý do ghi ở `docs/report/00-phan-cong.md` và `SPECS.md` Q1, Q8.
