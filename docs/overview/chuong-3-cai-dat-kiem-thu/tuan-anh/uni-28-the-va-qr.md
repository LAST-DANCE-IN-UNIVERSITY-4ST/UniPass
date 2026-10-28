Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: `.vibe/UNI-28/SPECS.md` §6, `.vibe/UNI-28/PLAN.md`, `.vibe/UNI-28/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm thẻ và QR 30 giây

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Màn hình "Thẻ của tôi" là task frontend khác; task này chỉ cung cấp API.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `FareMediumServiceImpl` giữ quy tắc thẻ và QR; `PassengerFareMediumServiceImpl` kiểm chủ tài khoản rồi gọi nó. Quy tắc thuần ở `service.calculator` (`QrCodeFormat`, `QrFreshness`); mật mã ở `security` (`QrCodeSigner` Ed25519, `TokenHasher` HMAC-SHA256), chỉ dùng JDK.

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng `tblFareMedium` (V07) và hai chỉ mục có sẵn: `UX_tblFareMedium_One_Active_Card` và `UX_tblFareMedium_Token`.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm hai enum (`MediumType`, `FareMediumStatus`), entity `FareMedium`, repository, cấu hình `FareMediumProperties` (bốn biến `FARE_MEDIUM_*`), `QrCodeSigner`, `TokenHasher`, `QrCodeFormat`, `QrFreshness`, hai service cùng bản cài, các DTO và sáu mã lỗi mới. `scripts/init-env.mjs` và `docker-compose.yml` được thêm bốn biến.

### 3.2.2. Các API
Bốn endpoint của hành khách đăng nhập: `GET /api/v1/fare-media/mine`, `POST /api/v1/fare-media/app-qr`, `POST /api/v1/fare-media/{id}/block`, `GET /api/v1/fare-media/{id}/qr`. Tài liệu: [docs/api/thu.md](../../../api/thu.md), sinh lại bằng `scripts/unipass.sh docs` (`check=ok`).

### 3.2.3. Cơ sở dữ liệu và kết nối
Hai kích hoạt đồng thời được chỉ mục duy nhất phân xử, và lỗi vi phạm đổi sang 409. Đổi loại thẻ flush lần khóa thẻ cũ trước khi chèn thẻ mới, vì Hibernate chạy INSERT trước UPDATE khi flush chung. Khóa ký, khóa công khai và bí mật đến từ `.env`; thiếu hoặc sai thì ứng dụng không khởi động.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker. Test kịch bản dùng database `unipass_wallet_test`; khóa Ed25519 của test do JDK sinh, không dùng khóa thật. Lệnh: `scripts/unipass.sh test` (cần bốn biến `FARE_MEDIUM_*` trong `.env`, tạo bằng `node scripts/init-env.mjs`). Kết quả ngày 28/10/2026: **344/344 test đạt**, trong đó 54 test của UNI-28.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Kích hoạt | T1 | Một dòng `APP_QR` `ACTIVE` với mã băm, nhãn khóa, không hết hạn | Đạt |
| Một thẻ đang dùng | T2, T17 | Thẻ thứ hai bị từ chối 409; bốn luồng đồng thời chỉ một thắng | Đạt |
| CCCD | T3 | Căn cước không chiếm chỗ của thẻ, theo cả hai thứ tự | Đạt |
| Đổi loại thẻ | T4 đến T6 | Khóa cũ rồi kích hoạt mới; thẻ mới lỗi thì thẻ cũ vẫn `ACTIVE`; chưa có thẻ cũ thì chỉ kích hoạt | Đạt |
| Khóa thẻ | T7 | `BLOCKED`, `LOST`, lý do bắt buộc, không khóa hai lần, thẻ đã khóa không kích hoạt lại | Đạt |
| Tài khoản | T8, T9 | Không có 404; khóa hoặc đóng 422; UID chỉ lưu dạng băm; UID trùng 409 | Đạt |
| Cấp QR | T10, T15 | Dạng `UP1.<id>.<giây>.<chữ ký>`, kiểm được bằng khóa công khai, hạn 30 giây; QR cũ không bị thu hồi | Đạt |
| Tra QR | T11 đến T14 | Ra đúng thẻ và tài khoản; 29 giây dùng được, 30 giây hết hạn, tương lai bị từ chối; QR giả, sửa, sai khóa là 400 kể cả khi đã cũ; thẻ khóa, mất, hết hạn là 422 | Đạt |
| API hành khách | T16, T18 | Tự kích hoạt, liệt kê, khóa, lấy QR; người khác 403; chưa đăng nhập 401; danh sách rỗng khi chưa có ví | Đạt |
| Nhật ký | T19 | Có dòng kích hoạt, khóa, từ chối; không chứa QR, UID hay chữ ký | Đạt |
| Khóa từ môi trường | T20 | Không giá trị mặc định, không số ngẫu nhiên yếu, không thư viện mới (kiểm bằng grep) | Đạt |

**Hàng kiểm thử đơn vị (`QrCodeFormatTest`, `QrFreshnessTest`, `QrCodeSignerTest`, `TokenHasherTest`, 35 test cho U1 đến U8):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1 | Dựng và tách chuỗi QR, tải trọng ký đúng dạng | Đạt |
| U2 | Mọi chuỗi sai dạng là `QR_CODE_INVALID`, không lỗi nào khác | Đạt |
| U3 | Tuổi −1, 30, 31 giây bị từ chối; 0 đến 29 giây dùng được | Đạt |
| U4 | Tuổi tính bằng giây epoch, qua nửa đêm không đổi kết quả | Đạt |
| U5 | Chữ ký đúng khóa thì đạt; khóa khác, tải trọng đổi, chữ ký đổi thì sai | Đạt |
| U6 | Khóa, khóa công khai không khớp, nhãn khóa hay bí mật thiếu hoặc ngắn thì ứng dụng không khởi động | Đạt |
| U7 | Băm có khóa bí mật: lặp lại giống nhau, UID khác hoặc bí mật khác cho kết quả khác | Đạt |
| U8 | Giá trị băm không chứa UID | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`; các quyết định thiết kế D1 đến D11 chờ người dùng xác nhận.

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 8 hàng đơn vị và 20 ca kịch bản của chức năng thẻ và QR 30 giây đều đạt trên PostgreSQL thật, cùng 344 test của cả dự án. Thẻ thứ hai bị từ chối khi thẻ đầu còn `ACTIVE`, và QR từ 30 giây tuổi trở lên không dùng được nữa.
