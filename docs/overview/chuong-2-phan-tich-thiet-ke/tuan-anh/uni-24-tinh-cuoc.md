Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: `.vibe/UNI-24/SPECS.md`, `.vibe/UNI-24/PLAN.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/architecture/03-giao-dien-module.md`, `docs/database/04-fare-product-catalog.md`

# Chương 2 — Phân tích và thiết kế tính cước

## 2.1. Yêu cầu chức năng

- Tính cước một chuyến từ phương thức, cự ly mét, cách thanh toán và ngày; trả số tiền và mã dòng giá (giao diện `FareQuote`, UP-FARE-01 đến 04).
- Trả giá mở cửa và giá một km của một phương thức tại một ngày, để tính trọng số DTi (giao diện `FareWeightRate`).
- Tính lại cước đúng giá của một dòng giá đã lưu, kể cả dòng đã đóng, để chuyến cũ không bị tính lại theo giá mới (UP-FARE-06).
- BRT tính như xe buýt.

## 2.2. Chọn dòng giá

Dòng giá được chọn theo bốn điều kiện cùng lúc:

| Điều kiện | Nguồn |
|---|---|
| Phương thức: `BUS` (kể cả `BRT`) hoặc `METRO` | 08-revenue-clearing.md, ví dụ BRT |
| Cách trả: `ELECTRONIC` hoặc `CASH` | 04 mục 4.2 |
| Ngày nằm trong khoảng hiệu lực `ValidDuring` | 04 mục 4.2 |
| Trạng thái `ACTIVE` | 04 mục 4.2 |

Ràng buộc loại trừ của cơ sở dữ liệu bảo đảm tối đa một dòng khớp. Ngày không truyền thì lấy ngày hôm nay theo giờ Việt Nam (`Asia/Ho_Chi_Minh`). Không có dòng khớp thì báo lỗi 404 `FARE_RULE_NOT_FOUND`, không bao giờ trả 0 đồng.

## 2.3. Thiết kế lớp

| Lớp | Việc |
|---|---|
| `FareController` | Nhận `POST /fares/quote`, trả `ApiResponse<FareQuoteResponse>` |
| `FareServiceImpl` | Chọn dòng giá, gọi công thức, ghi nhật ký `tblSystemLog`, ném `AppException` |
| `FareCalculator` | Công thức số nguyên thuần, không dùng Spring hay đồng hồ |
| `FareRuleRepository`, `FareRule` | Đọc `tblFareRule`; lọc ngày bằng SQL vì cột `daterange` không ánh xạ vào entity |

Ba thao tác của `FareService`:

| Thao tác | Dùng cho |
|---|---|
| `calculateFare(request)` | Báo cước (có HTTP, `POST /fares/quote`) |
| `quoteByFareRuleId(id, mét)` | Tính lại giá của dòng đã lưu; chấp nhận dòng `ACTIVE` và đã đóng, từ chối `DRAFT` |
| `getFareWeightRate(mode, ngày)` | Giá mở cửa và giá/km; điện tử và tiền mặt phải cùng giá, khác giá thì `FARE_RULE_CONFLICT` (409) |

Hai thao tác sau là giao diện Java cho Bảo và phần phân bổ DTi, không có HTTP.

## 2.4. API

`POST /api/v1/fares/quote` (công khai, không cần đăng nhập).

| Trường yêu cầu | Bắt buộc | Ghi chú |
|---|---|---|
| `transportMode` | có | `BUS`, `METRO`, `BRT` |
| `paymentClass` | có | `ELECTRONIC`, `CASH` |
| `distanceMetres` | có | số nguyên mét, không âm; số thực bị từ chối 400 |
| `onDate` | không | ngày ISO; mặc định hôm nay theo giờ Việt Nam |

Phản hồi: `fareVnd`, `fareRuleCode`, `fareRuleId`, `baseFareVnd`, `perKmVnd`, `paymentClass`, `onDate`, `formulaDescription`.

| Lỗi | HTTP |
|---|---|
| Thiếu hoặc sai trường, cự ly âm, số thực, JSON hỏng | 400 |
| Không có dòng giá còn hiệu lực | 404 |
| Điện tử và tiền mặt khác giá (chỉ `FareWeightRate`) | 409 |
| Dòng giá dùng cách làm tròn chưa hỗ trợ (`HALF_UP`) | 422 |

## 2.5. Thay đổi liên quan

- Từ chối số thực: cấu hình `accept-float-as-int=false` và bộ xử lý `HttpMessageNotReadableException` trả 400. Áp cho mọi endpoint, theo quy tắc "số thực không được làm tròn".
- Xóa `FareConstants`: các hằng số tiền không còn trong mã.

## 2.6. Điểm cần xác nhận

- Ngày hiệu lực giá vé thời gian (UNI-23) còn lệch giữa QĐ 3316 và thông báo của Sở Xây dựng.
- Giá buýt cũ (QĐ 5290) chưa nạp, nên ngày trước 27/06/2025 trả 404.
- Chưa có chức năng quản trị để thêm dòng giá mới và đóng dòng cũ trong một giao dịch.
