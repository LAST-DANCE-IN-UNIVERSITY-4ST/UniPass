Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-23
Nguồn tham chiếu: `.vibe/UNI-23/SPECS.md`, `.vibe/UNI-23/PLAN.md`, `docs/database/04-fare-product-catalog.md`, `docs/database/02-organization-network.md`

# Chương 2 — Phân tích và thiết kế danh mục giá

## 2.1. Yêu cầu chức năng
- Lưu hai văn bản pháp lý QĐ 3316 và QĐ 3553, trạng thái `OFFICIAL`.
- Lưu hai phương thức vận tải: `BUS` = 1, `METRO` = 2.
- Lưu bốn quy tắc giá vé lượt: buýt và metro, mỗi loại hai cách trả tiền (điện tử, tiền mặt).
- Lưu ba sản phẩm vé thời gian: ngày, tuần, tháng, đều dùng cả buýt và metro.
- Lưu bốn mức giá của ba sản phẩm đó.

## 2.2. Thiết kế dữ liệu

| Bảng | Việc | Dòng seed |
|---|---|---|
| `tblLegalDocument` (mới) | Văn bản làm căn cứ | 2 |
| `tblTransportMode` (mới) | Phương thức vận tải | 2 |
| `tblFareRule` | Quy tắc giá vé lượt | 4 |
| `tblTicketProduct` | Sản phẩm vé thời gian | 3 |
| `tblTicketPrice` | Giá của sản phẩm | 4 |

Khóa ngoại mới, đều `ON DELETE RESTRICT`: `tblFareRule.ModeId` → `tblTransportMode`, `tblFareRule.LegalDocumentId` và `tblTicketPrice.LegalDocumentId` → `tblLegalDocument`. Mỗi khóa ngoại có một chỉ mục.

Quy tắc giá vé lượt:

| Mã | Giá mở cửa | Giá/km | Cự ly | Làm tròn |
|---|---|---|---|---|
| `BUS_ELECTRONIC_2025` | 3.000 | 450 | lên đến xuống | không |
| `BUS_CASH_2025` | 3.000 | 450 | đến hết tuyến | lên 1.000 |
| `METRO_ELECTRONIC_2025` | 8.000 | 850 | lên đến xuống | không |
| `METRO_CASH_2025` | 8.000 | 850 | cặp ga | lên 1.000 |

Cả bốn dòng ở trạng thái `ACTIVE`, `ValidDuring` từ 27/06/2025 không ngày kết thúc, gắn QĐ 3316.

Sản phẩm vé: `MULTI_DAY` (1 ngày), `MULTI_WEEK` (7 ngày), `MULTI_MONTH` (30 ngày), phạm vi `MULTIMODAL`. Chỉ vé tháng có giá ưu tiên.

| Sản phẩm | Phổ thông | Ưu tiên |
|---|---|---|
| `MULTI_DAY` | 50.000 | không có |
| `MULTI_WEEK` | 200.000 | không có |
| `MULTI_MONTH` | 500.000 | 250.000 |

Mọi dòng seed ghi `CreatedBy`, `UpdatedBy` là tài khoản `SYSTEM`.

## 2.3. Giao diện và API
Chức năng không thêm màn hình hay API. Việc đọc giá thuộc task engine giá của Tuấn Anh.

## 2.4. Điểm cần xác nhận
- Ngày hiệu lực giá vé thời gian: dữ liệu theo QĐ 3316 (27/06/2025), thông báo của Sở Xây dựng nói 01/09/2026. Engine tra giá theo ngày đi nên phải được người duyệt chốt ngày.
- Giá buýt cũ (QĐ 5290) chưa được seed.
- `tblTransportMode` là bảng của module Đo (Bảo); Bảo đã được báo.
