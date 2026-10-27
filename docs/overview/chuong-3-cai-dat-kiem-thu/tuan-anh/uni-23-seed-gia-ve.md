Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: `.vibe/UNI-23/SPECS.md` §6, `.vibe/UNI-23/PLAN.md`, `.vibe/UNI-23/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm danh mục giá

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này.

### 3.1.2. Backend
Không thêm lớp Java.

### 3.1.3. PostgreSQL
PostgreSQL 16 chạy bằng `docker compose`. Flyway áp V01–V18 khi máy chủ Spring Boot khởi động; container `postgres` chỉ tạo vai trò `unipass_app`, không tạo bảng.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Một migration mới: `server/src/main/resources/db/migration/V18__fare_catalog_seed.sql`. Không sửa V03 và V06 vì Flyway kiểm checksum của file đã chạy. Hai tài liệu thiết kế `00-danh-gia-va-pham-vi.md` và `README.md` được sửa để P0 có 44 bảng.

### 3.2.2. Các API
Không thêm hay đổi API.

### 3.2.3. Cơ sở dữ liệu và kết nối
V18 tạo `tblLegalDocument`, `tblTransportMode`, thêm ba khóa ngoại và ba chỉ mục, rồi insert 15 dòng: 2 văn bản, 2 phương thức, 4 quy tắc giá, 3 sản phẩm, 4 mức giá. Dòng con tìm dòng cha theo mã, không gõ số id.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16.13 (`postgres:16-alpine`) chạy bằng Docker, cổng 5435. Test dùng database riêng `unipass_schema_test`, tạo mới mỗi lần chạy. Lệnh (từ `server/`, sau khi nạp `.env`): `sh ./mvnw -B -Dtest=SchemaMigrationTest test`. Kết quả ngày 27/10/2026: **24/24 test đạt**.

**Ca kịch bản (17 ca, TEST.md):**

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Migration | T1, T16 | Migrate trên database trống lên phiên bản 18; lần hai không áp gì, số dòng giữ nguyên | Đạt |
| Sản phẩm và giá vé thời gian | T2–T5 | 3 sản phẩm `MULTIMODAL` hiệu lực 1, 7, 30 ngày; 4 giá 50.000 / 200.000 / 500.000 / 250.000; chỉ vé tháng có giá ưu tiên | Đạt |
| Quy tắc giá vé lượt | T6–T8, T17 | 4 dòng 3.000 + 450 và 8.000 + 850; cự ly và làm tròn từng cách trả; `ACTIVE`, hiệu lực từ 27/06/2025; số khóa 8.595 / 18.625 (metro) và 3.450 trước làm tròn (buýt tiền mặt) | Đạt |
| Văn bản và phương thức | T9–T11 | QĐ 3316 và 3553 `OFFICIAL`; mọi giá gắn QĐ 3316; `BUS` = 1, `METRO` = 2 | Đạt |
| Ràng buộc | T12, T13, T15 | Khóa ngoại từ chối giá trị lạ; không xóa được dòng còn được dùng; có đủ chỉ mục | Đạt |
| Audit | T14 | Mọi dòng seed do `SYSTEM` tạo | Đạt |

Task không có logic Java nên không có hàng kiểm thử đơn vị. Ca engine 8.595 / 18.625 / 4.000 và chia 216.585 + 83.415 thuộc task khác của Tuấn Anh.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1 migration mới | `V18__fare_catalog_seed.sql` | T1, T16 | Đạt |
| §1.3 văn bản pháp lý | V18, `tblLegalDocument` | T9, T12, T13 | Đạt |
| §1.4 phương thức vận tải | V18, `tblTransportMode` | T11, T12, T13 | Đạt |
| §1.5, §1.6 quy tắc giá | V18, `tblFareRule` | T6, T7, T8 | Đạt |
| §1.7 sản phẩm vé | V18, `tblTicketProduct` | T2, T3 | Đạt |
| §1.8 giá vé | V18, `tblTicketPrice` | T4, T5 | Đạt |
| §1.9 căn cứ và hiệu lực | V18 | T8, T10 | Đạt |
| §1.10 người tạo | V18 | T14 | Đạt |
| Chỉ mục khóa ngoại | V18 | T15 | Đạt |
| Số khóa 8.595 / 18.625 / 3.450 | dữ liệu `tblFareRule` | T17 | Đạt |

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 17 ca kịch bản của danh mục giá đều đạt trên PostgreSQL 16 thật, và migration V18 khớp spec ở phạm vi UNI-23. Hai điểm còn chờ người duyệt (ngày hiệu lực giá vé thời gian và giá buýt cũ) ghi ở mục 2.4 chương 2.
