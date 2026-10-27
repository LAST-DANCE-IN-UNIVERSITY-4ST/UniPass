Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: `.vibe/UNI-25/SPECS.md` §6, `.vibe/UNI-25/PLAN.md`, `.vibe/UNI-25/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm tra giá vé thời gian

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Giao diện web chỉ hiển thị giá mà backend trả.

### 3.1.2. Backend
Spring Boot 3.4.13, Java 21. Quy tắc chọn hạng giá nằm ở một nơi duy nhất là `service.calculator.RiderClassSelector`. `TicketPriceServiceImpl` đọc hai repository, hỏi `EntitlementService` rồi gọi bộ chọn.

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng các dòng `tblTicketProduct` và `tblTicketPrice` đã nạp ở V18 (UNI-23).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm enum `RiderClass`, hai entity chỉ đọc `TicketProduct` và `TicketPrice`, hai repository, giao diện `EntitlementService` và bản mặc định `DenyAllEntitlementService`, `RiderClassSelector`, `TicketPriceService` cùng bản cài, DTO `TicketPriceQuote`, và ba mã lỗi `TICKET_PRODUCT_NOT_FOUND`, `TICKET_PRICE_NOT_FOUND`, `PRIORITY_PRICE_NOT_ALLOWED`.

### 3.2.2. Các API
Chức năng không có endpoint HTTP, nên tài liệu `docs/api` không đổi (đã kiểm sau khi sinh lại).

### 3.2.3. Cơ sở dữ liệu và kết nối
Truy vấn đọc `tblTicketPrice` theo sản phẩm, hạng giá và `ValidDuring @> ngày` bằng SQL gốc. Cột `ValidDuring` không ánh xạ vào entity. Bản `Entitlement` mặc định được dùng khi ứng dụng chưa có bean `EntitlementService` nào, nên khi Bảo thêm bản thật thì bản đó tự được dùng.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16.13 chạy bằng Docker. Test kịch bản dùng database riêng `unipass_fare_test`, tạo mới mỗi lần chạy. Lệnh: `scripts/unipass.sh test` (nạp `.env`, chạy Maven). Kết quả ngày 27/10/2026: **202/202 test đạt**, trong đó 34 test của UNI-25.

**Hàng kiểm thử đơn vị (`RiderClassSelectorTest`, 7 hàng):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | Hạng trống, sản phẩm cho ưu tiên, khách được xác nhận: `PRIORITY` | Đạt |
| U2 | Hạng trống, khách không được xác nhận: `STANDARD` | Đạt |
| U3 | Hạng trống, sản phẩm không cho ưu tiên: `STANDARD` | Đạt |
| U4 | Yêu cầu `STANDARD` giữ nguyên `STANDARD` | Đạt |
| U5 | Yêu cầu `PRIORITY`, đủ điều kiện: `PRIORITY` | Đạt |
| U6 | Yêu cầu `PRIORITY`, khách chưa xác nhận: báo lỗi, không hạ về `STANDARD` | Đạt |
| U7 | Yêu cầu `PRIORITY`, sản phẩm không cho ưu tiên: báo lỗi | Đạt |

**Ca kịch bản (`TicketPriceScenarioTest` và `TicketPriceDefaultEntitlementScenarioTest`, 27 test cho 19 ca):**

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Giá ưu tiên | T1 đến T4 | Vé tháng ưu tiên 250.000 và mã dòng giá đúng; giá thường 500.000 gấp đôi giá ưu tiên; tự chọn hạng ra `PRIORITY` | Đạt |
| Không đủ điều kiện | T5 đến T8, T19 | Khách chưa xác nhận hoặc không có mã: `STANDARD`; yêu cầu `PRIORITY` bị từ chối (kể cả khi không có mã hành khách); vé ngày và tuần từ chối `PRIORITY` | Đạt |
| Giá thường | T9, T10 | Vé ngày 50.000, vé tuần 200.000, vé tháng 500.000 | Đạt |
| Lỗi | T11 đến T13, T20 | Thiếu dòng `PRIORITY` thì 404, không lùi về giá thường; ngày trước mọi dòng giá; sản phẩm không có, ngừng bán, hoặc mã sản phẩm trống | Đạt |
| Đổi giá và ngày | T14, T15 | Ngày trước đổi giá giữ giá cũ, ngày sau lấy giá mới; ngày trống lấy ngày Việt Nam (00:30 ngày 28/10) | Đạt |
| Hỏi đúng ngày | T16 | Khách được xác nhận chỉ vào ngày 27/10 nhận `PRIORITY` ngày đó và `STANDARD` ngày sau | Đạt |
| Bản mặc định | T17 | Khi chưa có `Entitlement` thật, mọi khách nhận `STANDARD`; yêu cầu `PRIORITY` bị từ chối | Đạt |
| Không số cứng | T18 | Không còn số tiền cứng và không có phép tính giá ưu tiên (kiểm bằng review) | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1, §1.2 tra giá theo sản phẩm, hạng, ngày | `TicketPriceServiceImpl`, `TicketPriceRepository` | T1, T2, T10, T12, T14 | Đạt |
| §1.3 vé ngày, tuần chỉ `STANDARD` | `RiderClassSelector` | T8, T9, U3, U7 | Đạt |
| §1.4 `PRIORITY` cần sản phẩm cho phép và `Entitlement` xác nhận | `RiderClassSelector`, `isEntitled` | T1, T4 đến T7, T16, T19, U1 đến U7 | Đạt |
| §1.5 giá ưu tiên là dòng riêng, bằng 50% giá thường | dữ liệu V18, `findActive` | T3, T11, T18 | Đạt |
| §1.7 kết quả mang mã dòng giá | `TicketPriceQuote` | T1 | Đạt |
| §1.8 giao diện `Entitlement`, bản mặc định | `EntitlementService`, `DenyAllEntitlementService` | T16, T17 | Đạt |
| §1.9 thiếu dòng giá hoặc sản phẩm thì báo lỗi | ba mã lỗi mới | T11, T12, T13, T20 | Đạt |
| Ngày trống = hôm nay giờ Việt Nam | `Clock` | T15 | Đạt |

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 7 hàng đơn vị và 19 ca kịch bản của chức năng tra giá vé thời gian đều đạt trên PostgreSQL thật, cùng 202 test của cả dự án. Vé tháng ưu tiên ra đúng 250.000 đồng, bằng 50% giá thường 500.000 đồng, và mã khớp spec srs-04 UP-FARE-05 và srs-06 UP-SALE-03 ở phạm vi UNI-25.
