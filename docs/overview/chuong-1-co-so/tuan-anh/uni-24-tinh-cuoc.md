Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-24
Nguồn tham chiếu: `.vibe/UNI-24/SPECS.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/07-afc-events-rides.md`, `docs/database/can-cu-qd-3316.md`

# Chương 1 — Tính cước vé lượt từ bảng giá

Phần này nói vì sao cước vé lượt phải được tính từ bảng giá có ngày hiệu lực, công thức nào được dùng, và các quy tắc làm tròn tiền.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Hà Nội quy định cách tính giá vé lượt ([can-cu-qd-3316.md](../../../database/can-cu-qd-3316.md)):

| Phương thức | Giá mở cửa | Giá mỗi km |
|---|---|---|
| Xe buýt (kể cả BRT) | 3.000 đồng | 450 đồng |
| Đường sắt đô thị | 8.000 đồng | 850 đồng |

Cước = giá mở cửa + cự ly × giá một km. Thanh toán điện tử tính cự ly từ điểm lên đến điểm xuống. Tiền mặt tính cự ly từ điểm lên đến cuối tuyến và làm tròn lên đến nghìn đồng (srs-04, UP-FARE-03).

### 1.1.2. Ba số kiểm chứng

| Trường hợp | Cước |
|---|---|
| Metro, ga 1 đến ga 2 tuyến 2A (0,7 km), điện tử | 8.595 đồng |
| Metro, ga 1 đến ga 12 (12,5 km), điện tử | 18.625 đồng |
| Buýt 1 km, tiền mặt (3.450 làm tròn lên) | 4.000 đồng |

Ba số này lấy từ srs-04 UP-FARE-04 và dùng làm ca kiểm thử của công thức.

## 1.2. Vì sao đọc giá từ bảng

Tài liệu thiết kế yêu cầu không ghi cứng số tiền trong mã ([04-fare-product-catalog.md](../../../database/04-fare-product-catalog.md) mục 1). Khi nhà nước đổi giá, đội chỉ thêm một dòng giá mới có ngày hiệu lực và đóng dòng cũ, không sửa mã. Dòng giá cũ không bị sửa hay xóa, nên chuyến đã lưu mã dòng giá cũ luôn tính lại đúng giá cũ (UP-FARE-06).

## 1.3. Công thức số nguyên

Tiền là số nguyên đồng, cự ly là số nguyên mét. Công thức tính bằng phần nghìn đồng để tránh số thực ([07-afc-events-rides.md](../../../database/07-afc-events-rides.md) mục 4.4 C):

- `fare_milli = giá mở cửa × 1000 + cự ly (mét) × giá một km`
- `cước (đồng) = làm tròn theo dòng giá (fare_milli / 1000)`

Ví dụ: metro 700 m có `fare_milli = 8.000 × 1000 + 700 × 850 = 8.595.000`, tức 8.595 đồng.

## 1.4. Làm tròn

| Cách trả | Làm tròn | Nguồn |
|---|---|---|
| Điện tử | Không làm tròn lên nghìn. Phần lẻ dưới một đồng bị cắt: 3.555,3 đồng thành 3.555 | srs-04 Q6; người dùng chốt ngày 27/10/2026 (Q5 a) |
| Tiền mặt | Làm tròn lên đến nghìn đồng | srs-04 UP-FARE-03 |
| Kiểu `HALF_UP` | Chưa hỗ trợ, báo lỗi vì tài liệu chưa nêu quy tắc | người dùng chốt ngày 27/10/2026 (A1 a) |

## 1.5. Công nghệ

Chức năng chỉ dùng Spring Boot, JPA và PostgreSQL đã có trong dự án. Không thêm thư viện.
