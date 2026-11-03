# TEST: UNI-38 — Ba màn hình hành khách

## Ca kiểm Spring Boot (scenario, `server/src/test/java/vn/unipass/wallet/TransitAccountScenarioTest.java`)

| Mã | Dữ liệu | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T1 | Một `UserAccount`+`Passenger` mới, **không** chèn `tblTransitAccount` (khác `newWallet()` có sẵn, vốn luôn tự chèn) | `passengerAccountService.findMine()` (đăng nhập bằng user đó) | Tạo đúng 1 dòng `tblTransitAccount` mới, `AccountType=STORED_VALUE`, `Status=ACTIVE`; trả về đúng `transitAccountId` đó | Đạt |
| T2 | Gọi lại `findMine()` lần hai, cùng người dùng (sau T1) | như trên | Trả về **cùng** `transitAccountId`, không tạo thêm dòng nào (`count(*) from tblTransitAccount where PassengerId=... = 1`) | Đạt |
| T3 | `newWallet("ACTIVE")` (đã có account sẵn) | `findMine()` | Trả về đúng account có sẵn, không tạo mới | Đạt |

## Ca kiểm Spring Boot (scenario, thêm vào `TicketRecommendationScenarioTest.java`)

| Mã | Dữ liệu | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T4 | Dữ liệu như T1 của `TicketRecommendationScenarioTest` (gợi ý `ACTIVE` đã ghi, `MULTI_MONTH`, tiết kiệm 439.000) | `ticketRecommendations.findActiveForMyAccount()` cho đúng tài khoản đó | Trả `Optional` có giá trị: `recommendedProductCode="MULTI_MONTH"`, `estimatedSavingVnd=439000`, đúng `validUntil`/`generatedAt` của dòng đã ghi | Đạt |
| T5 | Tài khoản không có gợi ý nào | như trên | Trả `Optional.empty()` | Đạt |
| T6 | Gợi ý đã ghi nhưng `ValidUntil` đã qua (sửa tay bằng SQL về quá khứ) | như trên | Trả `Optional.empty()` (không hiện gợi ý hết hạn) | Đạt |
| T16 (sửa theo `auto-review` vòng 1, Đ2) | `newPassengerWithoutAccount()` — hành khách mới, chưa có `tblTransitAccount`, gọi `/recommendations` **trước** `/tickets`/`/card` | `findActiveForMyAccount()` | Tự mở tài khoản (nhánh ghi của `PassengerAccountService.findMine()`) thành công, không bị PostgreSQL từ chối vì giao dịch chỉ-đọc; trả `Optional.empty()` | Đạt |

## Ca kiểm Frontend (Vitest + RTL, `frontend/tests/components/`)

Dùng `tests/support/fakeApi.ts` (`installFakeApi`, `ok`, `fail`, `aUser`). Mọi ca đặt `aUser({ userType: "PASSENGER" })` đã đăng nhập.

### `tickets/BuyTicketFlow.test.tsx` (T16a)

| Mã | Dữ liệu giả lập | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T7 | `GET /transit-accounts/mine` → `{transitAccountId: "acc-1", accountType:"STORED_VALUE", status:"ACTIVE"}` | Render `BuyTicketFlow`, chọn "Vé tháng liên thông", bấm "Xem giá" | Gọi đúng `POST /ticket-orders` với `body.lines = [{productCode:"MULTI_MONTH", quantity:1}]`, `body.transitAccountId="acc-1"` | Đạt |
| T8 | `POST /ticket-orders` → `201 {ticketOrderId:"o-1", totalAmountVnd:500000, lines:[{productCode:"MULTI_MONTH", unitPriceVnd:500000, riderClass:"STANDARD"}]}` | Sau T7 | Hiện đúng "500.000đ" lấy từ response, không tự tính | Đạt |
| T9 | `POST /ticket-orders/o-1/payments` → `200 {order:{status:"ISSUED"}, tickets:[{ticketNo:"TK-202611-0000001", pricePaidVnd:500000}]}` | Bấm "Thanh toán bằng ví" | Hiện đúng `ticketNo` và số tiền đã trả từ response | Đạt |
| T10 | `POST /ticket-orders/o-1/payments` → `422 INSUFFICIENT_BALANCE` | Bấm "Thanh toán bằng ví" | Hiện thông báo lỗi và một liên kết tới `/wallet` | Đạt |
| T17 (thêm theo `auto-review-round2` N1) | `POST /ticket-orders` lỗi mạng ở lần gọi đầu, thành công ở lần gọi hai | Bấm "Xem giá", chờ lỗi, bấm lại | Hai lần gọi `POST /ticket-orders` có **cùng** header `Idempotency-Key` | Đạt |

### `card/MyCardView.test.tsx` (T16b)

| Mã | Dữ liệu giả lập | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T11 | `GET /fare-media/mine` → `[]` | Render `MyCardView` | Hiện nút "Tạo thẻ ảo"; bấm gọi `POST /fare-media/app-qr` với `transitAccountId` đúng | Đạt |
| T12 | `GET /fare-media/mine` → `[{fareMediumId:"fm-1", mediumType:"APP_QR", status:"ACTIVE"}]`; `GET /fare-media/fm-1/qr` → `{qrCode:"UP1.fm-1.1793000000.Zm9v", expiresAt:"..."}` | Render | Vẽ QR từ đúng chuỗi `qrCode` đó (kiểm bằng prop `value` truyền cho `qrcode.react`, không kiểm ảnh) | Đạt |
| T13 | Như T12, dùng `vi.useFakeTimers()` | Tua 30 giây (`vi.advanceTimersByTime(30000)`) | Gọi lại `GET /fare-media/fm-1/qr` lần thứ hai | Đạt |

### `recommendations/RecommendationCard.test.tsx` (T16c)

| Mã | Dữ liệu giả lập | Hành động | Kết quả đúng | Kết quả |
|---|---|---|---|---|
| T14 | `GET /ticket-recommendations/mine` → `{recommendedProductCode:"MULTI_MONTH", estimatedSavingVnd:439000, validUntil:"2026-11-09T..."}` | Render `RecommendationCard` | Hiện đúng "439.000đ" và tên gói "Vé tháng liên thông" lấy từ response | Đạt |
| T15 | `GET /ticket-recommendations/mine` → `{code:200, data:null}` | Render | Hiện trạng thái rỗng ("Chưa có gợi ý"), không lỗi | Đạt |

## Lệnh chạy và kết quả

| Lệnh | Kết quả |
|---|---|
| `scripts/unipass.sh test TransitAccountScenarioTest` | 3/3 Đạt |
| `scripts/unipass.sh test TicketRecommendationScenarioTest` | 12/12 Đạt (8 cũ UNI-37 + 3 T4-T6 + 1 T16 sửa theo review) |
| `scripts/unipass.sh test` (cả bộ Spring Boot) | 594/594 Đạt (587 trước UNI-38 + 7 ca mới) |
| `cd frontend && npm test` (cả bộ Vitest) | 218/218 Đạt (208 trước UNI-38 + 10 ca mới; sửa `navConfig.test.ts` U2 số mục 5→6, phát hiện lúc chạy cả bộ, không phải lỗi logic) |
| `cd frontend && npm run build` | Thành công, có đúng route `/recommendations` |
