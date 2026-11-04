# PLAN: UNI-38 — Ba màn hình hành khách

Nguồn: `SPECS.md` (đã `approve 1`, Q1-Q6 trả lời). Khung: `unipass-frontend`, `unipass-nextjs`, `unipass-frontend-i18n`, `unipass-design-system`, `unipass-spring-boot` (hai endpoint mới).

## 1. Backend mới (module Thu, đọc, không migration)

| File | Việc |
|---|---|
| `service/PassengerAccountService.java` | `TransitAccountResponse findMine()` — get-or-create (Q6) |
| `service/impl/PassengerAccountServiceImpl.java` | `currentUserService.currentUserId()` → `passengerRepository.findByUserAccountId` → `transitAccountRepository.findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(passengerId, CLOSED)`; nếu rỗng, tạo `TransitAccount(accountType=STORED_VALUE, status=ACTIVE, openedAt=now, passengerId, createdBy/updatedBy=passenger's userId)` rồi `save`. Bắt `DataIntegrityViolationException` (đụng `UX_tblTransitAccount_Open` do gọi đồng thời) → đọc lại dòng đã có, không ném lỗi lên người dùng |
| `dto/response/wallet/TransitAccountResponse.java` | `transitAccountId`, `accountType`, `status` |
| `mapper/TransitAccountMapper.java` | `toResponse(TransitAccount)` |
| `controller/TransitAccountController.java` | `GET /transit-accounts/mine` |
| `service/TicketRecommendationService.java` | **Sửa**: thêm `Optional<TicketRecommendationResponse> findActiveForMyAccount()` |
| `service/impl/TicketRecommendationServiceImpl.java` | **Sửa**: cài hàm trên — gọi `passengerAccountService.findMine()` lấy `transitAccountId`, rồi `ticketRecommendationRepository.findFirstByTransitAccountIdAndStatusAndValidUntilAfterOrderByGeneratedAtDesc(id, ACTIVE, now)`, map qua `ticketProductRepository` lấy `ProductCode` của `RecommendedProductId` |
| `repository/TicketRecommendationRepository.java` | **Sửa**: thêm `findFirstByTransitAccountIdAndStatusAndValidUntilAfterOrderByGeneratedAtDesc(UUID, TicketRecommendationStatus, OffsetDateTime)` |
| `dto/response/ticket/TicketRecommendationResponse.java` | `recommendationId`, `recommendedProductCode`, `recommendedRiderClass`, `estimatedSavingVnd`, `baselineCostVnd`, `validUntil`, `generatedAt` |
| `mapper/TicketRecommendationMapper.java` | `toResponse(TicketRecommendation, String recommendedProductCode)` — mã sản phẩm là tham số phụ (service đã tra ở `TicketProductRepository`), mapper không tự tra |
| `controller/TicketRecommendationController.java` | `GET /ticket-recommendations/mine` — trả `data: null` khi không có gợi ý `ACTIVE` còn hạn (không phải 404, giống mẫu `fare-media/mine` trả rỗng) |
| `constant/ResponseMessage.java` | **Sửa**: thêm `GET_TRANSIT_ACCOUNT_SUCCESS`, `GET_TICKET_RECOMMENDATION_SUCCESS` |
| `config/OpenApiConfig.java` | **Sửa**: thêm `/transit-accounts/**`, `/ticket-recommendations/**` vào `collectGroup` |

Không migration (bảng đã có từ V05/V07, V12). Không endpoint nào public — cả hai cần cookie `SESSION` như mọi endpoint hành khách khác, không sửa `SecurityConfig.PUBLIC_API_RESOURCES`.

## 2. Frontend — file mới

| File | Việc |
|---|---|
| `src/types/wallet.ts` | `TransitAccount`, `FareMedium`, `QrCode` (khớp response trên) |
| `src/types/ticket.ts` | `TicketOrder`, `TicketOrderLine`, `PassengerTicket`, `TicketRecommendation` |
| `src/services/transitAccountService.ts` | `fetchMyTransitAccount()` |
| `src/services/fareMediumService.ts` | `fetchMyFareMedia()`, `activateAppQr(transitAccountId)`, `fetchCurrentQr(fareMediumId)` |
| `src/services/ticketOrderService.ts` | `placeTicketOrder(transitAccountId, productCode)`, `payTicketOrder(ticketOrderId)` — mỗi hàm tự sinh `Idempotency-Key` bằng `crypto.randomUUID()` |
| `src/lib/api/apiClient.ts` | **Sửa** (phát hiện lúc viết code, không có ở bản PLAN đầu): `ApiRequestOptions` chưa có chỗ gửi header tuỳ biến — thêm `headers?: Record<string,string>`, cần cho `Idempotency-Key` |
| `src/services/ticketRecommendationService.ts` | `fetchMyActiveRecommendation()` |
| `src/features/tickets/components/{ProductPicker,OrderSummary,BuyTicketFlow}.tsx` | T16a: chọn 1 trong 3 gói (nhãn tĩnh qua i18n) → `OrderSummary` hiện giá server trả → nút trả tiền → kết quả vé đã phát hành hoặc lỗi (422 số dư → liên kết `/wallet`) |
| `src/features/card/components/{QrDisplay,ActivateCardButton,MyCardView}.tsx` | T16b: `QrDisplay` vẽ QR bằng `qrcode.react`, tự gọi lại `fetchCurrentQr` mỗi 30 giây (`setInterval`, dừng khi unmount); `ActivateCardButton` khi chưa có thẻ `ACTIVE` |
| `src/features/recommendations/components/RecommendationCard.tsx` | T16c: hiện gói đề xuất, số tiền tiết kiệm, hạn hiệu lực; rỗng khi không có gợi ý |
| `frontend/src/app/(dashboard)/recommendations/page.tsx` | Route mới cho T16c |

## 3. Frontend — file sửa

| File | Việc |
|---|---|
| `src/app/(dashboard)/tickets/page.tsx` | Bỏ `PagePlaceholder`, render `BuyTicketFlow` |
| `src/app/(dashboard)/card/page.tsx` | Bỏ `PagePlaceholder`, render `MyCardView` |
| `src/components/layout/navConfig.ts` | Thêm mục `recommendations` vào `PASSENGER_NAV_ITEMS` (icon `BulbOutlined`) |
| `src/lib/i18n/dictionaries/{vi,en}.json` | Thêm namespace `ticket.*`, `card.*`, `recommendation.*`, `nav.recommendations` |
| `package.json` | Thêm `qrcode.react` (Q3) |
| `tests/unit/layout/navConfig.test.ts` | **Sửa** (phát hiện lúc chạy cả bộ test, bước 4): số mục passenger nav mong đợi tăng 5→6, thêm `/recommendations` vào danh sách route mong đợi |
| `server/src/test/java/vn/unipass/wallet/WalletScenarioSupport.java` | **Sửa** (sửa theo `auto-review` vòng 1 Đ2): thêm fixture dùng chung `newPassengerWithoutAccount()` (trước nằm riêng trong `TransitAccountScenarioTest`), để `TicketRecommendationScenarioTest` cũng dùng được cho ca T16 |

Tất cả Client Component (`"use client"`) — mỗi màn hình đều có tương tác (chọn, bấm, polling), không có Server Component async nào cần Playwright; Vitest + RTL đủ cho cả ba (đúng `unipass-nextjs`: "Vitest covers... Client Components... It does not cover async Server Components" — không có async Server Component ở đây).

## 4. Test

Scenario test (Spring Boot, mới): `server/src/test/java/vn/unipass/wallet/{TransitAccountScenarioTest,TicketRecommendationQueryScenarioTest}.java` hoặc gộp vào `TicketRecommendationScenarioTest` đã có (thêm T9+).
Unit test (Spring Boot): không cần thêm — hai hàm mới chỉ là tra cứu/ghép, không có công thức mới.
Frontend (Vitest + RTL, `frontend/tests/`): `components/tickets/BuyTicketFlow.test.tsx`, `components/card/MyCardView.test.tsx`, `components/recommendations/RecommendationCard.test.tsx`, dùng `tests/support/fakeApi.ts` đã có.

Lệnh chạy:
- `scripts/unipass.sh test TicketRecommendationScenarioTest` (và test mới nếu tách riêng), rồi cả bộ `scripts/unipass.sh test`.
- `cd frontend && npm test` (Vitest run).

## 5. TEST.md — ca kiểm (tóm tắt, chi tiết ở TEST.md)

| Nhóm | Mã | Xong khi |
|---|---|---|
| `transit-accounts/mine` get-or-create | T1, T2 | Chưa có account → tạo mới, trả đúng; gọi lại → trả cùng account, không tạo thêm |
| `ticket-recommendations/mine` | T3, T4 | Có gợi ý `ACTIVE` còn hạn → trả đúng trường; không có → `data: null` |
| T16a chọn gói, xem giá, trả tiền | T5-T8 (frontend) | Chọn gói → gọi đúng `productCode`; hiện đúng giá server trả; trả tiền thành công hiện vé; số dư không đủ hiện liên kết `/wallet` |
| T16b thẻ & QR | T9-T11 (frontend) | Chưa có thẻ → nút tạo; có thẻ → vẽ QR đúng chuỗi; quá 30s tự gọi lại |
| T16c gợi ý | T12, T13 (frontend) | Có gợi ý → hiện đúng số tiền tiết kiệm; không có → trạng thái rỗng |

Chi tiết đầy đủ ở `TEST.md`.
