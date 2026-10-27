Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: `.vibe/UNI-24/SPECS.md` §6, `.vibe/UNI-24/PLAN.md`, `.vibe/UNI-24/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm tính cước

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Giao diện web chỉ hiển thị số mà API trả, không tự tính cước.

### 3.1.2. Backend
Spring Boot 3.4.13, Java 21. Công thức nằm ở một nơi duy nhất là `service.calculator.FareCalculator`. `FareController` gọi `FareService`, `FareServiceImpl` đọc `FareRuleRepository` rồi gọi `FareCalculator`.

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng bốn dòng `tblFareRule` đã nạp ở V18 (UNI-23).

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm entity `FareRule`, repository `FareRuleRepository`, hai enum `PaymentClass` và `FareRoundingMode`, lớp `FareCalculator`, DTO `FareWeightRateResponse` và ba mã lỗi `FARE_RULE_NOT_FOUND`, `FARE_RULE_CONFLICT`, `FARE_ROUNDING_UNSUPPORTED`. Xóa `FareConstants`. Cấu hình `spring.jackson.deserialization.accept-float-as-int=false` và bộ xử lý `HttpMessageNotReadableException` để số thực bị từ chối với 400.

### 3.2.2. Các API
Tiền tố `/api/v1/fares`. Mọi phản hồi theo `ApiResponse<T>`.

| Phương thức | Đường dẫn | Việc | Phản hồi chính |
|---|---|---|---|
| POST | `/quote` | Báo cước vé lượt (công khai) | `fareVnd`, `fareRuleCode`, `fareRuleId`, giá mở cửa, giá/km |

Lỗi: 400 sai đầu vào, 404 `FARE_RULE_NOT_FOUND`.

### 3.2.3. Cơ sở dữ liệu và kết nối
Truy vấn đọc `tblFareRule` nối `tblTransportMode`, lọc `ValidDuring @> ngày` và `Status = 'ACTIVE'` bằng SQL gốc. Cột `ValidDuring` không ánh xạ vào entity.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16.13 chạy bằng Docker, cổng 5435. Test kịch bản dùng database riêng `unipass_fare_test`, tạo mới mỗi lần chạy. Lệnh (từ `server/`, sau khi nạp `.env`): Maven wrapper chạy cả bộ test. Kết quả ngày 27/10/2026: **168/168 test đạt** (gồm test cũ của UNI-13).

**Hàng kiểm thử đơn vị (`FareCalculatorTest`, 8 hàng):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1, U2 | Metro 700 m = 8.595; 12.500 m = 18.625 | Đạt |
| U3 | Buýt 1.000 m, tiền mặt = 4.000 | Đạt |
| U4 | 1.234 m điện tử, cắt 3.555,3 thành 3.555 | Đạt |
| U5 | `fare_milli` của metro 700 m = 8.595.000 | Đạt |
| U6 | CEIL không cộng thêm 1.000 khi đã tròn | Đạt |
| U7 | Cự ly âm bị từ chối | Đạt |
| U8 | `HALF_UP` báo lỗi không hỗ trợ | Đạt |

**Ca kịch bản (`FareQuoteScenarioTest`, 24 test cho 17 ca):**

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Số bắt buộc | T1 đến T3 | 8.595; 18.625; 4.000 | Đạt |
| Làm tròn | T4 đến T7 | Điện tử không làm tròn lên nghìn; metro tiền mặt 9.000; cắt phần lẻ; cự ly 0 | Đạt |
| Kết quả và phương thức | T8, T9 | Phản hồi mang mã dòng giá; BRT như buýt | Đạt |
| Ngày | T10, T11 | Ngày mặc định theo giờ Việt Nam lúc 00:30 ngày 28/10; ngày trước mọi dòng giá trả 404 | Đạt |
| Đầu vào | T12 | Thiếu cách trả, cự ly âm, `1000.5`, thiếu phương thức đều 400 | Đạt |
| Đổi giá | T13 đến T15 | Ngày cũ giữ giá cũ, ngày mới giá mới; tính lại dòng đã đóng; `DRAFT` bị từ chối; dòng `RETIRED` bị bỏ qua | Đạt |
| Trọng số DTi | T16, T17 | Giá mở cửa và giá/km của buýt, metro, BRT; lệch giá thì 409; thiếu dòng thì 404 | Đạt |
| Không số cứng | T18 | Không còn số tiền cứng trong mã tính toán (kiểm bằng review) | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`.

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| §1.1 giá đọc từ bảng | `FareServiceImpl`, `FareRuleRepository` | T18 | Đạt |
| §1.2 chọn dòng giá, thiếu thì 404 | `findActive`, `requireActiveRule` | T11, T15 | Đạt |
| §1.3 FareQuote | `FareQuoteRequest/Response`, `calculateFare` | T1, T8 | Đạt |
| §1.4, §1.5 công thức và làm tròn | `FareCalculator` | U1 đến U6, T4 đến T6 | Đạt |
| §1.6 ba số bắt buộc | seed V18 + `FareCalculator` | U1 đến U3, T1 đến T3 | Đạt |
| §1.7 FareWeightRate | `getFareWeightRate` | T16, T17 | Đạt |
| §1.8, §1.9 đổi giá, chuyến cũ | truy vấn theo ngày, `quoteByFareRuleId` | T13, T14 | Đạt |
| §1.10 số thực, cự ly âm | `FareCalculator`, `GlobalExceptionHandler`, cấu hình Jackson | U7, T12 | Đạt |
| A1 `HALF_UP` | `FareCalculator.toVnd` | U8 | Đạt |

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 8 hàng đơn vị và 17 ca kịch bản của chức năng tính cước đều đạt trên PostgreSQL thật, cùng 168 test của cả dự án, và mã khớp spec srs-04 ở phạm vi UNI-24.
