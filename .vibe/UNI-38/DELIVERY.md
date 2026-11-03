# Delivery: UNI-38 — Ba màn hình hành khách (mua vé & thanh toán, Thẻ của tôi & QR, xem gợi ý)

## Tóm tắt

Ba subtask T16a/T16b/T16c theo đúng Jira, chạy trên điện thoại, vi/en mặc định vi, không tính giá trong component.

- **T16a `/tickets` (L)** — chọn 1 trong 3 gói vé (nhãn tĩnh) → `POST /ticket-orders` (giá server chốt, hiện đúng số trả về) → `POST /ticket-orders/{id}/payments` (trả bằng ví) → hiện mã vé đã phát hành. Số dư không đủ → thông báo lỗi + liên kết `/wallet`.
- **T16b `/card` (M)** — chưa có thẻ → nút "Tạo thẻ ảo"; có thẻ `APP_QR` → vẽ QR (`qrcode.react`, thư viện mới), tự lấy lại mỗi 30 giây.
- **T16c `/recommendations` (S, route + mục điều hướng mới)** — chỉ xem gợi ý đổi gói rẻ hơn (UNI-37), không có hành động nhận/bỏ.

**Hai lỗ hổng backend thật phát hiện lúc phân tích, đã vá trong task này (không phải chỉ làm UI):**
1. Không có cách nào để biết `transitAccountId` của người đăng nhập, và **không có đoạn mã nào từng tạo `tblTransitAccount`** cho hành khách mới — thêm `GET /transit-accounts/mine`, tự tạo account nếu chưa có (get-or-create).
2. Không có endpoint đọc gợi ý UNI-37 — thêm `GET /ticket-recommendations/mine`, chỉ đọc.

**Sửa sau review:** `auto-review` vòng 1 tìm 2 Major (Đ1: `save()` → `saveAndFlush()` để bắt đúng lúc race hai lần gọi `findMine()`; Đ2: bỏ `@Transactional(readOnly=true)` lồng nhánh ghi), 1 Minor (Đ3: sai chuỗi lỗi), và 1 câu hỏi CRITICAL (R1: `Idempotency-Key` sinh mới mỗi lần gọi, không bao giờ tái dùng khi thử lại — cơ chế chống trùng server không được dùng tới) — bạn trả lời "giữ cùng key khi thử lại cùng hành động", đã sửa. `auto-review-round2` cho **3/3**, hai Minor không chặn (thiếu test cho R1, một câu chữ tài liệu) đã sửa cả hai.

## Kết quả review (bước 4)

- `REVIEW.md` (round 1): ban đầu `KHÔNG KHỚP` (2 Major, 1 Minor, 1 CRITICAL) — đã sửa hết.
- `REVIEW-2.md` (round 2): **3/3**.
- `SPECS.md` §6: kết luận cuối **`KHỚP SPEC`**.

## Kết quả test (bước 4)

- Spring Boot: `TransitAccountScenarioTest` 3/3, `TicketRecommendationScenarioTest` 12/12. Cả bộ `scripts/unipass.sh test`: **594/594, 0 lỗi**.
- Frontend: `cd frontend && npm test` → **218/218**. `npm run build` thành công, có đúng route `/recommendations`.
- `scripts/unipass.sh docs`: export=ok, check=ok (hai endpoint mới trong `docs/api/thu.md`).

## File đã stage

Mã sản xuất — Spring Boot (hai endpoint đọc mới, không migration):
- `server/src/main/java/vn/unipass/service/{PassengerAccountService,impl/PassengerAccountServiceImpl}.java`
- `server/src/main/java/vn/unipass/controller/{TransitAccountController,TicketRecommendationController}.java`
- `server/src/main/java/vn/unipass/dto/response/wallet/TransitAccountResponse.java`, `dto/response/ticket/TicketRecommendationResponse.java`
- `server/src/main/java/vn/unipass/mapper/{TransitAccountMapper,TicketRecommendationMapper}.java`

Sửa file đã có (Spring Boot):
- `server/src/main/java/vn/unipass/service/TicketRecommendationService.java`, `service/impl/TicketRecommendationServiceImpl.java` (thêm `findActiveForMyAccount`)
- `server/src/main/java/vn/unipass/repository/TicketRecommendationRepository.java` (thêm hàm tìm)
- `server/src/main/java/vn/unipass/constant/ResponseMessage.java`, `config/OpenApiConfig.java`

Mã sản xuất mới — Frontend:
- `frontend/src/features/tickets/components/{ProductPicker,OrderSummary,BuyTicketFlow}.tsx`, `features/tickets/lib/{productLabel,ticketErrorMessage}.ts`
- `frontend/src/features/card/components/{QrDisplay,ActivateCardButton,MyCardView}.tsx`
- `frontend/src/features/recommendations/components/RecommendationCard.tsx`
- `frontend/src/app/(dashboard)/recommendations/page.tsx` (route mới)
- `frontend/src/services/{transitAccountService,fareMediumService,ticketOrderService,ticketRecommendationService}.ts`
- `frontend/src/types/{wallet,ticket}.ts`

Sửa file đã có (Frontend):
- `frontend/src/app/(dashboard)/{tickets,card}/page.tsx` (bỏ `PagePlaceholder`)
- `frontend/src/components/layout/navConfig.ts` (thêm mục `recommendations`)
- `frontend/src/lib/api/apiClient.ts` (thêm `headers` tuỳ biến, cần cho `Idempotency-Key`)
- `frontend/src/lib/i18n/dictionaries/{vi,en}.json` (namespace `ticket`, `card`, `recommendation`)
- `frontend/package.json`, `package-lock.json` (thêm `qrcode.react@4.2.0`)

Test (bước 4, mới hoặc sửa):
- `server/src/test/java/vn/unipass/wallet/TransitAccountScenarioTest.java`
- `server/src/test/java/vn/unipass/wallet/{TicketRecommendationScenarioTest,WalletScenarioSupport}.java` (sửa, thêm fixture dùng chung + ca T16)
- `frontend/tests/components/{tickets/BuyTicketFlow,card/MyCardView,recommendations/RecommendationCard}.test.tsx`
- `frontend/tests/unit/layout/navConfig.test.ts` (sửa, số mục nav)

Docs:
- `docs/overview/chuong-{1,2,3}/tuan-anh/uni-38-man-hinh-hanh-khach.md`, `docs/overview/00-muc-luc.md`
- `docs/api/thu.md`, `docs/api/openapi.json`

Nhật ký task (toàn bộ thư mục):
- `.vibe/UNI-38/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.mcp.json`, `.vibe/UNI-37/DELIVERY.md`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task này), `.cursor/agent-gate.json` (file trạng thái).

## Commit message đề xuất

```
UNI-38: thêm màn hình mua vé & thanh toán, Thẻ của tôi & QR, xem gợi ý vé (hành khách)
```

## Chạy và deploy

Không migration. Không biến môi trường mới. Lần đầu dựng `frontend/` sau khi kéo code cần `npm install` (thêm `qrcode.react`).

```
scripts/unipass.sh test
cd frontend && npm install && npm run build
```

## Biến môi trường

Không có biến mới.

## Thay đổi thiết kế cần báo team

Không drop/rename/move bảng hay cột nào. Có hai việc nên báo team vì ảnh hưởng ngoài phạm vi UI:

1. **`tblTransitAccount` giờ được tạo tự động** ở lần một hành khách gọi `GET /transit-accounts/mine` (không còn "chưa ai viết mã tạo nó"). Bất kỳ ai test luồng đăng ký → mua vé cần biết account giờ xuất hiện ngay lần đầu chạm vào `/tickets`, `/card` hoặc `/recommendations`, không cần thao tác nào khác.
2. **`RideQuery`/`PassAllocation` không đổi** — chỉ thêm hai endpoint đọc nhỏ, không đụng bảng của Bảo hay Kiên.
