Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-75
Nguồn tham chiếu: `.vibe/UNI-75/SPECS.md`, `.vibe/UNI-75/PLAN.md`, `docs/database/06-ticket-sales.md` §4.2, §4.4, §7, `docs/database/05-account-wallet.md` §4.5, `docs/database/07-afc-events-rides.md` §4.3, `docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2

# Chương 2 — Hủy vé, PIN ví kiểu MoMo, lịch sử chuyến đi và giao diện mới theo mẫu

## 2.1. Yêu cầu chức năng

- Nâng cấp giao diện module Thu (6 màn: mua vé, thẻ/QR, ví, gợi ý vé, hồ sơ, lịch sử chuyến đi) theo mẫu thiết kế người dùng cung cấp.
- Hành khách tự hủy vé mình đã mua, có nút bấm, hoàn tiền ngay.
- Màn lập lịch/chọn bước chạy phân bổ cho module Chia & Duyệt (Kiên), làm hộ vì chưa có UI.
- Nạp ví kiểu MoMo: bắt buộc mã PIN mỗi lần nạp, có màn thiết lập PIN riêng, validate số tiền chặt hơn.
- Lịch sử chuyến đi lấy dữ liệu thật từ API, không còn là khung "Đang phát triển".

## 2.2. Hủy vé đã mua — đụng một quyết định ngoài-phạm-vi cũ

`docs/specs/tuan-anh/srs-06-ban-ve.md` §5.2 từng chốt "hoàn tiền cần ngưỡng và hai người duyệt" là **ngoài phạm vi** vì chưa có MFA. Yêu cầu "hủy vé đã mua" của task này đụng thẳng quyết định đó — vé đã mua nghĩa là đã trả tiền, hủy phải hoàn tiền thật.

Hỏi lại và được chọn một hướng đơn giản hơn để kịp 20/11 (SPECS Q1): hành khách tự hủy vé của mình, hệ thống hoàn 100% `PricePaidVnd` ngay lập tức, không qua duyệt — khác bản SRS cũ. Quyết định này ghi vào "Nhật ký thay đổi thiết kế" của `docs/database/06-ticket-sales.md` §7 theo đúng quy tắc đổi thiết kế của dự án.

Điều kiện được hủy (SPECS Q2, Q3): chỉ vé `Status = ISSUED` (chưa quẹt lần nào — vé đã `ACTIVE`/`EXHAUSTED`/`EXPIRED` không có công thức hoàn theo tỷ lệ nào được chốt, nên không cho hủy để tránh phải bịa công thức), và `AllocationStatus IN (NOT_REQUIRED, PENDING)` — vé đã vào vòng phân bổ DTi của Kiên (`PROVISIONAL`/`FINALIZED`) không được hủy, để không đụng số liệu đã phân bổ của module khác. Chỉ chủ tài khoản tự hủy (SPECS Q4) qua `POST /passenger-tickets/{id}/cancel`, không làm phần CSKH hủy hộ ở task này.

Cơ chế hoàn tiền tái dùng nguyên các giá trị đã có sẵn trong schema, không thêm gì mới: `tblPayment.Purpose` đã có `REFUND`, `tblLedgerEntry.EntryType` đã có `REFUND`/`REVERSAL` (`docs/database/05-account-wallet.md` §4.5). Hủy vé ghi một dòng `LedgerEntry(EntryType=REFUND, Direction=CR)` qua `LedgerService.post` sẵn có, một dòng `Payment(Purpose=REFUND, Direction=OUT, Status=SUCCEEDED)`, rồi đổi `PassengerTicket.Status=CANCELLED`. Chống hủy đôi dùng đúng cơ chế khóa chống gửi trùng đã có (UNI-29): thêm một giá trị `IdempotencyScope` mới — đặt tên `REFUND` chứ không phải `TICKET_CANCEL`, vì tên dài hơn làm giảm `CLIENT_KEY_MAX` dùng chung cho mọi scope và vỡ 4 test biên có sẵn ngoài phạm vi task này.

## 2.3. PIN ví kiểu MoMo — bảng mới hoàn toàn

Không có bảng/cột PIN nào trong `docs/database/` trước UNI-75 — đây là thay đổi schema mới, hỏi trước khi thêm (SPECS Q8). Bảng mới `tblWalletPin`, 1-1 với `tblTransitAccount`: `PinHash` (bcrypt, cùng cơ chế hash mật khẩu đăng nhập hiện có, không phát minh cơ chế thứ hai), `PinSetAt`, `FailedAttempts`, `LockedUntil`. PIN 6 số, khóa 15 phút sau 5 lần sai liên tiếp — đúng hành vi MoMo thật mà người dùng yêu cầu làm theo.

PIN chỉ áp cho hành động "Nạp tiền" (SPECS Q9) — đúng yêu cầu gốc, không mở rộng sang "Chuyển tiền"/"Rút tiền"/"Quét mã" thấy trong mẫu thiết kế vì các nghiệp vụ đó không có trong P0; ba nút đó hiển thị dạng "sắp ra mắt", không gọi API thật.

Giới hạn số tiền nạp (SPECS Q10, không có số liệu khóa nào — chỉ là ngưỡng UX hợp lý): tối thiểu 10.000đ, tối đa 20.000.000đ/lần, bắt buộc là bội số 1.000đ. Validate số tiền chặt hơn ở cả hai phía: backend đổi `@Positive` thành `@Min(10_000) @Max(20_000_000)` và kiểm tra `amount % 1_000 == 0`; frontend dùng `type: "number"` cho ô nhập (không gõ được chữ) cộng một validator tuỳ chỉnh cho điều kiện bội số.

Bản đầu chỉ gắn `@Pattern(regexp="\\d{6}")` lên `TopUpRequest.pin` và `SetWalletPinRequest.newPin`, không có `@NotBlank`/`@NotNull` — theo hợp đồng Bean Validation, `@Pattern` một mình cho giá trị `null` đi qua, nên bỏ hẳn trường `pin`/`newPin` trong body làm `BCryptPasswordEncoder.matches/encode(null, ...)` ném `IllegalArgumentException` thẳng ra ngoài, rơi vào handler chung thành HTTP 500 thay vì 400 "thiếu PIN" đúng nghiệp vụ. `auto-review` vòng 1 xác nhận lỗi này (`.vibe/UNI-75/REVIEW.md` R1, Major) — sửa bằng cách thêm `@NotBlank(message = "PIN_FORMAT_INVALID")` cạnh `@Pattern` trên cả hai trường, cộng hai ca hồi quy `WalletPinScenarioTest.t13_missingPinOnTopUpRejectedAsBadRequest`/`t14_missingNewPinOnSetRejectedAsBadRequest`.

## 2.4. Lịch sử chuyến đi — làm hộ domain 07 của Bảo

Không có endpoint liệt kê chuyến đi nào trước đó (`TapController` chỉ có `POST`). Theo trí nhớ phiên trước ("user có thể làm hộ module Đo nếu Bảo chưa xong") và được xác nhận lại cho task này (SPECS Q7), Tuấn Anh viết `GET /rides/mine` đọc bảng `tblRide` — bảng do Bảo sở hữu, không đổi chủ. Trả về trang (phân trang), mới nhất trước, đủ tên tuyến/ga/giờ/cước — tái dùng `RideJdbcRepository`/`RideRecord` đã có sẵn trong `vn.unipass.repository`, chỉ thêm hai hàm đọc, không viết lại từ đầu.

## 2.5. Màn lập lịch phân bổ — làm hộ domain 08 của Kiên

`SettlementRunController` đã có API chạy tay (`POST /{id}/calculations`, `/recalculations`) nhưng chưa có màn hình nào gọi. Yêu cầu gốc "viết job chuẩn tích hợp với phân bổ, có giao diện lập lịch & chọn phần chạy" được làm theo hướng (b) trong 3 hướng đã hỏi (SPECS Q5): chỉ thêm UI cho các API đã có, không thêm cron tự động thật — tránh phải quyết định giờ chạy, double-run và khóa kỳ, những quyết định thuộc về Kiên. Cron thật để lại "designed, not built" như các mục forecast/report khác đã chốt trong `CLAUDE.md`.

Màn hình đặt dưới route `/settlement` đã có sẵn khung `PagePlaceholder` của Kiên (SPECS Q6), chỉ hiện khi người dùng có quyền `SETTLEMENT:RUN` — người không có quyền vẫn thấy `PagePlaceholder` cũ kèm dòng giải thích cần quyền, không đổi chủ sở hữu bảng `tblSettlementRun`/`tblClearingCalendar`. Ghi rõ trong `docs/report/00-phan-cong.md` rằng Tuấn Anh làm hộ UI này.

## 2.6. Giao diện theo mẫu `assets/`

7 ảnh mẫu người dùng cung cấp dùng tông xanh đậm, banner gradient có minh họa địa danh Hà Nội, stepper nhiều bước, bảng lịch sử, QR vé chi tiết. Token hiện tại (`frontend/src/styles/tokens.css`) chỉ có màu phẳng — thêm token mới (`--gradient-hero`, `--color-primary-deep`), không xóa token cũ.

AI không vẽ được minh họa chi tiết (tháp rùa, xe buýt vẽ tay) giống hệt mẫu — chọn hướng (a) đã hỏi (SPECS Q11): giữ đúng bố cục/màu/gradient/card/stepper/QR/bảng như mẫu, thay phần minh họa chi tiết bằng hình học đơn giản cùng tông màu. Áp dụng cho toàn bộ 6 màn Thu kể cả hai màn không có trong ảnh mẫu (hồ sơ, gợi ý vé), để nhất quán toàn module (SPECS Q12). Theo yêu cầu bổ sung của người dùng trong lúc duyệt UI, màu header/footer dùng cùng dải gradient này trên toàn hệ thống, không chỉ 6 màn Thu.

## 2.7. Lỗi schema có sẵn, lộ ra khi code tính năng hủy vé

`tblPayment.Direction` khai `char(2)` từ V08, nhưng `CK_tblPayment_Direction` luôn cho phép giá trị `'OUT'` (3 ký tự) — một ràng buộc không bao giờ thỏa mãn được vì cột quá hẹp so với chính nó. Chưa ai từng ghi `Direction=OUT` trước UNI-75 nên lỗi chưa từng lộ. Hỏi lại (SPECS Q13) và được chọn mở rộng cột. Thử `char(3)` trước; PostgreSQL đệm khoảng trắng cho giá trị ngắn hơn (`'IN'` thành `'IN '`), vỡ `PaymentDirection.valueOf()` khi đọc lại qua JPA — sửa đúng kiểu SQL thành `varchar(3)` (không đệm), không hỏi lại vì ý định đã duyệt ("mở rộng cột") không đổi, chỉ kiểu SQL cụ thể sai. Ghi lại ở `docs/database/06-ticket-sales.md` §7.

## 2.8. Điểm cần xác nhận

- Dấu vân tay chống hủy đôi dùng `PassengerTicketId` làm khóa chống gửi trùng, chưa qua một vòng duyệt nghiệp vụ riêng như đơn vé (UNI-30); nhóm xem lại khi duyệt.
- Giới hạn nạp 10.000đ–20.000.000đ và bội số 1.000đ là ngưỡng UX đề xuất, không phải số liệu khóa từ nguồn nào — có thể đổi nếu nhóm có số khác.
- UI lập lịch phân bổ và lịch sử chuyến đi là UI/API làm hộ Bảo và Kiên theo yêu cầu người dùng; chủ bảng gốc (`tblRide`, `tblSettlementRun`, `tblClearingCalendar`) không đổi.
