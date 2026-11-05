Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-72
Nguồn tham chiếu: `.vibe/UNI-72/SPECS.md`, `.vibe/UNI-72/PLAN.md`, `docs/database/05-account-wallet.md` §4.5, `docs/database/06-ticket-sales.md` §4.4, `docs/database/11-system-audit.md` §4.3

# Chương 2 — Sửa lỗi nạp ví, sao kê ví, lịch sử mua vé và dữ liệu demo

## 2.1. Yêu cầu chức năng

- Sửa lỗi có sẵn: gọi lại `POST /wallets/{id}/top-up` với cùng `Idempotency-Key` đang nạp tiền hai lần thay vì trả lại kết quả cũ.
- Hành khách xem lại toàn bộ lịch sử giao dịch của ví (sao kê), phân trang, lọc theo khoảng ngày.
- Hành khách xem lại danh sách vé mình đã mua.
- Dữ liệu demo thật cho tài khoản `pax02`: nạp thêm tiền và mua 20 vé qua đúng luồng nghiệp vụ, không ghi tay số liệu.
- Nâng cấp giao diện 5 màn hình hành khách (mua vé, thẻ của tôi, gợi ý vé, ví điện tử, hồ sơ cá nhân) theo một ngôn ngữ thiết kế thống nhất.

## 2.2. Sửa lỗi nạp ví: dùng lại cơ chế khóa chống gửi trùng (UNI-29)

Trước UNI-72, `WalletServiceImpl.topUp` nhận `idempotencyKey` trong thân yêu cầu và chỉ lưu vào cột `Payment.providerTxnId` — không có bước kiểm tra trùng nào trước khi ghi một `Payment` mới, nên gửi lại đúng khóa cũ vẫn cộng tiền lần nữa. Đây là lỗi đã ghi nhận ngay trong chú thích mã nguồn ("not enforced yet").

Cách sửa: bọc thân hàm `topUp` qua `IdempotencyService.execute` — đúng cơ chế khóa chống gửi trùng mà UNI-29 đã xây cho đơn vé và thanh toán vé (§2.3–2.4 của `uni-29-khoa-chong-gui-trung.md`), không phát minh cơ chế thứ hai. Thêm một loại lệnh mới `WALLET_TOPUP` vào `IdempotencyScope`. Dấu vân tay của lệnh nạp tiền là `<mã tài khoản>|<số tiền>` — cùng khóa, khác số tiền thì bị từ chối 409, không bị coi là lặp lại. Khóa đổi từ nằm trong thân yêu cầu JSON sang header `Idempotency-Key`, giống hệt cách `POST /ticket-orders` đã làm, để nhất quán toàn hệ thống. Cột `Payment.providerTxnId` không còn dùng để chống trùng nữa (khóa thật nằm ở bảng `tblIdempotencyKey`).

Sửa phía server thôi chưa đủ: khóa chống trùng chỉ có tác dụng nếu trình duyệt gửi lại **đúng khóa cũ** khi bấm lại. `auto-review` (vòng 1, sau khi code xong) phát hiện `WalletTopUpForm` sinh một `crypto.randomUUID()` mới mỗi lần hàm `onFinish` chạy — kể cả khi đó là lần bấm lại sau khi phản hồi của lần trước bị mất (mất mạng, timeout) mà server đã nạp tiền xong; khóa mới khiến server coi đây là một lệnh khác và cộng tiền thêm lần nữa, dù phần backend ở trên không hề sai. Cách sửa: giữ khóa trong `useRef<{amountVnd, key}>`, chỉ sinh khóa mới khi số tiền người dùng nhập thay đổi hoặc sau khi một lần nạp đã thành công — đúng mẫu `ProductPicker.tsx` đã dùng cho đơn vé (`frontend/src/features/wallet/components/WalletTopUpForm.tsx`).

## 2.3. Sao kê ví — `GET /wallets/{id}/ledger`

Bảng `tblLedgerEntry` (`docs/database/05-account-wallet.md` §4.5) đã có sẵn chỉ mục `(TransitAccountId, PostedAt DESC)` dành riêng cho việc này. Endpoint mới trả về trang (phân trang, mới nhất trước), lọc tùy chọn theo khoảng `from`/`to` trên cột `PostedAt`. Chỉ chủ tài khoản mới đọc được (403 nếu không phải chủ), giống đúng quy tắc đã khóa ở `GET /balance`.

Dữ liệu trả về chỉ gồm loại giao dịch, chiều, số tiền, số dư sau giao dịch, thời điểm — không lộ khóa nguồn kỹ thuật (`RideId`, `TicketOrderId`, `PaymentId`), vì phía hành khách không cần biết nguồn gốc kỹ thuật của mỗi dòng, chỉ cần biết đó là giao dịch gì.

## 2.4. Lịch sử mua vé — `GET /passenger-tickets/mine`

Tái dùng nguyên `PassengerTicketResponse` và `TicketOrderMapper.toTicketResponse` đã có từ UNI-30, không tạo DTO mới. Theo đúng quy ước "mine" đã có ở `GET /ticket-recommendations/mine` và `GET /transit-accounts/mine`: bất kỳ hành khách đã đăng nhập nào đều xem được vé của chính mình, không gắn thêm quyền riêng (bản đầu có gắn `TICKET:PURCHASE`, nhưng việc đó khóa một hành khách từng mua vé — nay có thể bị hạn chế quyền mua thêm — khỏi việc xem lại vé *đã* mua, nên bỏ đi khi review).

## 2.5. Dữ liệu demo — `TicketDemoSeeder`

Theo đúng khuôn mẫu `WalletDemoSeeder` (UNI-26): chỉ chạy khi biến môi trường `SEED_TICKET_DEMO=true`, không nằm trong migration Flyway. Khác với seeder ví (ghi thẳng `Payment`/`LedgerEntry`), seeder vé gọi **đúng** các hàm nghiệp vụ thật (`WalletService.topUp`, `TicketOrderService.createOrder`, `payOrder`) — không ghi tay số tiền hay trạng thái. Vì `CommandLineRunner` chạy ngoài một yêu cầu HTTP thật, không có phiên đăng nhập, seeder tự dựng một `SecurityContext` giả cho `pax02` trước khi gọi, rồi xóa đi sau khi xong.

Idempotent tự nhiên: mỗi dòng dùng đúng một chuỗi khóa cố định mỗi lần chạy, nên chạy lại chỉ nhận lại đúng kết quả lần đầu qua chính cơ chế khóa chống gửi trùng ở mục 2.2 — không cần viết thêm một bước kiểm tra "đã seed chưa" riêng.

`WalletDemoSeeder` và `TicketDemoSeeder` đều là `CommandLineRunner` không có `@Order`; Spring Boot không đảm bảo thứ tự chạy giữa hai bean không liên quan tới nhau. `TicketDemoSeeder` tự gọi `WalletDemoSeeder` (nếu có mặt) trước khi seed vé, để không phụ thuộc vào thứ tự khởi động — phát hiện được khi tách bộ test của seeder vé sang một cơ sở dữ liệu riêng (mục 3.4).

## 2.6. Giao diện 5 màn hình hành khách

Thử hai hướng trước khi chốt: thẻ nổi bo góc, rồi "Cổng dịch vụ công" — dải tiêu đề đặc màu, khung viền rõ, bố cục nhãn/giá trị từng dòng có gạch ngang, khu hành động tách riêng. Hai thành phần dùng chung mới (`PageHero`, `FormPanel`) thay cho mỗi màn tự vẽ khung riêng.

## 2.7. Điểm cần xác nhận

- Dấu vân tay `<mã tài khoản>|<số tiền>` của lệnh nạp tiền là thiết kế mới trong task này, chưa qua một vòng duyệt nghiệp vụ riêng như đơn vé (UNI-30); nhóm xem lại khi duyệt.
- Dữ liệu demo cho module Đo (tuyến, điểm dừng, ưu đãi) và Chia & Duyệt (bù trừ, duyệt) không nằm trong phạm vi task này, tách thành việc riêng với người phụ trách từng module.
