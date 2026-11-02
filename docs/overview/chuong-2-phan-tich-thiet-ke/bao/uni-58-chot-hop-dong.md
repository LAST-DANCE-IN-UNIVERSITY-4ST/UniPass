# Chương 2 — Phân tích và thiết kế: UNI-58

## 2.1 Yêu cầu chức năng

Điền Answer Q1–Q16 vào SPECS; phản ánh vào README §8, SRS Bảo, `03-giao-dien-module`, `nghiep-vu` T1–T9, P0 `tblRouteOperator`, sửa B.1 miễn RING1.

## 2.2 Nghiệp vụ đã chốt (tóm tắt)

| Chủ đề | Quyết định (Answer) |
|---|---|
| Snapshot org | `tblRouteOperator` vào P0 (Q1 a) |
| NetworkQuery | Giữ SeqNo; thêm `zoneCode`, `operatorOrganizationId` (Q2 a) |
| Hold | Lên → terminal; không tap-out → không release (Q3) |
| Thiếu tap-out | Ví: cự ly = hold; vé tháng/miễn: demo không suy luận (Q4) |
| RING1 | `FREE_ENTITLEMENT` + `WAIVED` (Q5 b) |
| Thanh toán demo | Không tiền mặt / không vé lượt quầy (Q6 a) |
| Gian lận | Chưa gắn số, cấm hard-code (Q7 d) |
| Snapshot cột | Có `FareRuleId`, `RouteVariantId` (Q8–Q9 a) |
| Nhận diện | Chỉ QR app (Q10) |
| Seed | Ngoài RING1 mặc định (Q11) |
| Cự ly ngược | Lỗi nghiệp vụ (Q12 a) |
| RideQuery | Danh sách trường Q13 (có ModeId, OrganizationId, DistanceM, …) |
| RideId | Đo sinh lúc OPEN; ổn định khi gửi lại (Q14) |
| Dữ liệu trễ / cohort | Demo không; free-ticket not built (Q15–Q16 a) |

## 2.3 Phân tích tĩnh / động

Không có luồng runtime mới. Bên dùng chỉ đọc interface đã mô tả trong `03`.

## 2.4 Lớp thiết kế & CSDL

Đưa `tblRouteOperator` vào P0 (nhật ký `02`). Không thêm `ZONE_WAIVER` vào enum (nhật ký `07`). Migration để task mạng sau.

**Kết đoạn.** Thiết kế của UNI-58 là bảng quyết định và hợp đồng đã ghi, không phải lớp Java mới.
