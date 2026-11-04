Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: `.vibe/UNI-31/SPECS.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-09, `docs/database/06-ticket-sales.md` §4.4, `docs/specs/architecture/03-giao-dien-module.md` (`TicketLifecycle`)

# Chương 1 — Vòng đời vé thời gian (TicketLifecycle)

Phần này nói vé tháng, tuần, ngày đã mua (UNI-30) bắt đầu có hạn dùng từ khi nào, và module Đo hỏi hạn vé qua đâu khi hành khách quẹt lên xe hay vào ga.

## 1.1. Khảo sát

### 1.1.1. Bài toán vé chưa có hạn

Vé thời gian được phát ra ở trạng thái `ISSUED` nhưng chưa có ngày hiệu lực (UNI-30). Nếu hạn dùng tính từ lúc mua, hành khách mua trước rồi dùng sau sẽ bị trừ bớt những ngày không đi. Hệ thống Octopus (Hồng Kông) và Suica (Nhật Bản) tính hạn vé tháng từ lần quẹt đầu, không từ lúc mua, để hành khách mua trước mà không mất ngày.

### 1.1.2. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-SALE-09 | Vé tháng chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu. Hết hạn thì `EXPIRED` |

Ca kiểm tra đã chốt: quẹt lần đầu với vé `ISSUED` phải làm vé thành `ACTIVE`; vé hết hạn phải bị từ chối; vé thời gian không bao giờ trừ ví.

## 1.2. Các khái niệm

Vé thời gian có ba mốc: phát hành (`ISSUED`, chưa có hạn), kích hoạt (`ACTIVE`, có `ValidFrom`/`ValidTo`), hết hạn (`EXPIRED`). Mốc kích hoạt chỉ xảy ra một lần, ở lần quẹt hợp lệ đầu tiên; `ValidTo = ValidFrom + ValidityDays` của sản phẩm (1 ngày, 7 ngày hoặc 30 ngày), tính theo lịch, không cộng ngày lễ (`docs/database/06-ticket-sales.md` §4.4).

Module Đo (Bảo) không đọc trực tiếp bảng vé của module Thu; mọi câu hỏi "vé này còn hạn không" và "vé này đã kích hoạt chưa" đi qua một giao diện riêng, `TicketLifecycle` (`docs/specs/architecture/03-giao-dien-module.md`).

## 1.3. Những tình huống phải xử lý

| Tình huống | Hệ thống làm gì |
|---|---|
| Vé mới mua, chưa quẹt (`ISSUED`) | Luôn coi là còn hạn, vì chưa bắt đầu đếm ngày |
| Quẹt lần đầu | Đặt `ActivatedAt`, `ValidFrom`, `ValidTo`, chuyển `ACTIVE` |
| Quẹt lại khi đã `ACTIVE`, còn hạn | Coi là còn hạn, không đổi gì |
| Quẹt khi đã quá `ValidTo` | Từ chối; nhân lúc đó tự ghi `EXPIRED`, không cần job riêng |
| Tài khoản không có vé thời gian nào | Từ chối, không phải lỗi hệ thống |
| Tài khoản có nhiều vé cùng lúc | Chọn vé `ACTIVE` còn hạn trước, không có thì chọn vé `ISSUED` mới mua nhất |

## 1.4. Công nghệ

Spring Boot 3.4, không migration, không bảng mới. Không có endpoint HTTP: đây là một interface nội bộ giữa hai service trong cùng tiến trình, giống cách `Wallet`/`FareMedium` đã làm cho module Đo ở các task trước.
