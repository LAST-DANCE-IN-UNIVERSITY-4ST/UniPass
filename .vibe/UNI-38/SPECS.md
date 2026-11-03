# SPECS: UNI-38 — Ba màn hình hành khách (mua vé & thanh toán, Thẻ của tôi & QR, xem gợi ý)

Nguồn: `docs/api/thu.md` (FareMedium, TicketOrder, Wallet — đã export, `check=ok`); `.vibe/UNI-37/SPECS.md` §3 (chưa có API đọc gợi ý); `docs/database/05-account-wallet.md §4.1` (1 tài khoản mở/hành khách); `.cursor/rules/unipass-frontend.mdc`, `unipass-nextjs.mdc`, `unipass-frontend-i18n.mdc`; skill `unipass-design-system`; `frontend/src/components/layout/navConfig.ts` (route đã có).

## 1. Việc cần làm

Ba màn hình hành khách, chạy trên điện thoại (App Router, Client Component ở nơi có tương tác), vi/en mặc định vi, không tính giá trong component:

- **T16a** — mua vé và thanh toán (L, phụ thuộc T8 `TicketOrder`/`payments`).
- **T16b** — "Thẻ của tôi", QR 30 giây (M, phụ thuộc T6 `FareMedium`).
- **T16c** — xem gợi ý (S, phụ thuộc T15 `tblTicketRecommendation`, UNI-37).

## 2. Hành vi (mỗi câu trích một nguồn)

1. Mỗi màn hình đọc/ghi qua đúng các endpoint đã export ở `docs/api/thu.md` — không tính lại giá, không tự suy ra trạng thái thẻ/vé ở client (`.cursor/rules/unipass-nextjs.mdc`: "Fare, hold, release, and DTi are not computed here").
2. `POST /ticket-orders` tự chốt giá và hạng của từng dòng tại ngày hôm nay — màn hình mua vé dùng chính bước tạo đơn làm bước "xem giá trước khi trả tiền", không cần một endpoint liệt kê giá riêng [`docs/api/thu.md` dòng 280: "Fixes the price of every line at today's price and the caller's price class"].
3. Ba mã sản phẩm đang bán cố định (`MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH`) — tên hiển thị là nhãn tĩnh qua i18n, không phải số tiền, không vi phạm "không tính giá" [`docs/database/00-danh-gia-va-pham-vi.md`: "chỉ là vé ngày, vé tuần và vé tháng đa phương thức liên thông"].
4. QR của thẻ ảo phải lấy lại mỗi 30 giây, đúng định dạng `UP1.<id>.<giây>.<chữ ký>` [`docs/api/thu.md` dòng 198: "Fetch a new one every 30 seconds"].
5. Một tài khoản chỉ có tối đa một thẻ `ACTIVE` (`APP_QR` hoặc `NFC_CARD`) — màn hình "Thẻ của tôi" hiển thị thẻ đang `ACTIVE` nếu có, mời kích hoạt thẻ ảo nếu chưa có [`docs/database/05-account-wallet.md`, khóa unique `UX_tblFareMedium_One_Active_Card`, đã dẫn ở `uni-28-the-va-qr.md`].
6. Gợi ý chỉ hiển thị khi còn `Status='ACTIVE'` và chưa quá `ValidUntil` — không có hành động nhận/bỏ ở màn hình này (T16c chỉ xem, UNI-37 không xây hành vi đó) [`.vibe/UNI-37/SPECS.md` §2 mục 8].
7. Không có endpoint nào trả `transitAccountId` của người đang đăng nhập — mọi API cần nó làm tham số tường minh. Thêm một endpoint đọc mới trong task này để giải quyết, xem Q1.
7a. Không có đoạn mã nào tạo `tblTransitAccount` cho hành khách mới — `GET /transit-accounts/mine` tự tạo (get-or-create) khi chưa có, `AccountType=STORED_VALUE`, `Status=ACTIVE` (Q6). Không migration, không đụng cột tiền (`tblAccountBalance` vẫn tạo lười ở lần nạp đầu, đúng hành vi đã có của `WalletService`).
8. Không có endpoint đọc gợi ý. Thêm một endpoint đọc mới trong task này, xem Q2.

## 3. Ngoài phạm vi (không làm ở UNI-38)

- Nạp ví (top-up) — trang `/wallet` (đã có trong `navConfig.ts`) xử lý riêng, không phải việc của T16a. Số dư không đủ → hiện lỗi `INSUFFICIENT_BALANCE` và một liên kết tới `/wallet`.
- Nhận/bỏ qua gợi ý (`ACCEPTED`/`DISMISSED`) — không có endpoint ghi nào ở UNI-37, T16c chỉ xem.
- Khóa thẻ (`POST /fare-media/{id}/block`) — không có trong ba subtask T16a/b/c, để task khác nếu cần.
- Vé vật lý (NFC), đăng ký lần đầu, đổi loại thẻ.

## 4. Câu hỏi

| Mã | Câu hỏi | Ảnh hưởng | Đề xuất | Trả lời |
|---|---|---|---|---|
| Q1 | Không có endpoint trả `transitAccountId` của người đăng nhập — cần cho mọi lời gọi của T16a/T16b | Backend mới (module Thu) | Thêm `GET /api/v1/transit-accounts/mine`: đọc `tblTransitAccount` theo `PassengerId` của người đăng nhập (qua `UserAccount`→`Passenger`), trả `transitAccountId`, `accountType`, `status`. Không migration, không đụng tiền | Thêm ngay trong UNI-38 (02/11/2026) |
| Q2 | T16c cần đọc `tblTicketRecommendation`, chưa có endpoint | Backend mới (module Thu) | Thêm `GET /api/v1/ticket-recommendations/mine`: trả gợi ý `ACTIVE` chưa quá `ValidUntil` của `transitAccountId` người đăng nhập (0 hoặc 1 dòng — mỗi lần gọi job chỉ có khả năng trùng nếu gọi hai lần, D1 của `REVIEW.md` UNI-37 chưa xử lý, task này chỉ đọc, không cần sửa D1). Tái dùng `TicketRecommendationRepository`, thêm `AiModelRegistry`/`TicketProduct` qua mapper | Thêm ngay trong UNI-38 |
| Q3 | Chưa có thư viện vẽ QR trong `frontend/` | `package.json`, T16b | `qrcode.react` — chỉ vẽ SVG từ chuỗi đã có, không gọi mạng, không tính toán | `qrcode.react` (02/11/2026) |
| Q4 | T16a cho mua nhiều gói một lần (API cho 1-3 dòng) hay chỉ một gói mỗi lần? | Thiết kế form | Một gói mỗi lần (chọn 1 trong 3, radio) — API vẫn hỗ trợ nhiều dòng nhưng không nguồn nào trong đề bài yêu cầu mua nhiều gói cùng lúc, giữ form đơn giản nhất đúng size "L" đã cho | Theo đề xuất (quyết định kỹ thuật, không chặn) |
| Q5 | Khi chưa có thẻ nào (`GET /fare-media/mine` rỗng), T16b làm gì? | Luồng màn hình | Hiện nút "Tạo thẻ ảo" gọi `POST /fare-media/app-qr` (cần `transitAccountId` từ Q1) | Theo đề xuất |
| Q6 | **Nghiêm trọng hơn Q1, phát hiện lúc viết PLAN:** không có đoạn mã nào trong backend tạo `tblTransitAccount` (`grep "TransitAccount" toàn bộ service/impl/` — chỉ đọc/cập nhật account đã có). Luồng đăng ký hành khách (UNI-13/14) không tạo nó. Một hành khách mới đăng ký hôm nay không bao giờ có `transitAccountId` thật | `transit-accounts/mine`, cả ba màn hình | `GET /transit-accounts/mine`: nếu không tìm thấy account đang mở, tự tạo một `tblTransitAccount` mới (`AccountType=STORED_VALUE`, `Status=ACTIVE`, `OpenedAt=now`) cho passenger đó rồi trả về — "tạo nếu chưa có" (get-or-create), nằm trong module Thu, không cần đổi mã của Kiên. Đụng race hai lần gọi cùng lúc: bắt lỗi vi phạm `UX_tblTransitAccount_Open`, đọc lại dòng đã có | Thêm vào UNI-38, get-or-create (02/11/2026) |
| R1 (CRITICAL, `auto-review` vòng 1) | `placeTicketOrder`/`payTicketOrder` tự sinh `Idempotency-Key` mới ở mỗi lần gọi — thử lại đúng hành động sau lỗi mạng không bao giờ dùng lại key cũ, cơ chế chống trùng ở server (`TicketOrderServiceImpl`) không được kích hoạt | `frontend/src/services/ticketOrderService.ts`, `ProductPicker.tsx`, `BuyTicketFlow.tsx` | Chuyển việc sinh key lên component: `ProductPicker` sinh một key ổn định theo gói đang chọn (`useMemo` theo `selected`), `BuyTicketFlow` sinh một key trả tiền ổn định theo đơn (`useMemo` theo `order`) — thử lại cùng hành động dùng lại đúng key, đổi lựa chọn/đơn mới mới đổi key | Sửa theo đề xuất (03/11/2026) |

Không có câu hỏi nào đổi/xóa/đổi tên bảng hay cột đã có — hai endpoint mới ở Q1/Q2 chỉ đọc, không migration.

## 5. Trace

Mỗi hành vi ở §2 có đúng một dòng `TEST.md` (T1-T15) và một kết quả Đạt — chi tiết ở `TEST.md` và `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-38-man-hinh-hanh-khach.md §3.4`.

## 6. Kết luận

`KHỚP SPEC` — T1-T17 (backend `TransitAccountScenarioTest` 3/3, `TicketRecommendationScenarioTest` 12/12; frontend 10/10) đều Đạt. Cả bộ Spring Boot 594/594, cả bộ Vitest 218/218, `npm run build` thành công. `docs/api/thu.md` đã xuất lại, `check=ok`. `auto-review` vòng 1: 2 Major (Đ1 `saveAndFlush`, Đ2 transaction đọc lồng ghi) + 1 Minor (Đ3 sai chuỗi lỗi) đã sửa; câu hỏi CRITICAL (R1, tái dùng Idempotency-Key khi thử lại) đã có Trả lời. `auto-review-round2`: 3/3, hai Minor không chặn (N1 thiếu test cho R1, N2 chữ tài liệu chưa cập nhật) đã sửa cả hai.
