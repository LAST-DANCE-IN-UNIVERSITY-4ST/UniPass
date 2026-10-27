Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-50
Nguồn tham chiếu: `.vibe/UNI-50/SPECS.md`, Answer Q1–Q6, Q2b

# Chương 2 — Phân tích và thiết kế: FE mạng lưới

## 2.1 Yêu cầu chức năng
- Nav STAFF «Mạng lưới» → `/network`: bảng tuyến, điểm, thiết bị; chọn tuyến → bảng điểm chiều OUT (seq, cum mét, zone) từ API (Q1 c, Q2 a, Q5 a, Q2b = 1).
- Click hàng hoặc ô tra cứu → `GET /routes/{code}` / `GET /stops/{code}` (Drawer; 404 hiện message) — Q7 a.
- `/gate`: form chọn tuyến / điểm / thiết bị; hiện lựa chọn; không gọi API quẹt (Q1 b).
- Chỉ `UserType = STAFF` (Q3 a); PASSENGER bị chặn theo shell UNI-44.
- Lỗi: message server hoặc i18n mất mạng (Q4 a).

## 2.2 Ngoài phạm vi
CRUD mạng, UP-NET-04, camera/quẹt, token thiết bị, HTTP bọc `NetworkQuery` (cự ly 2 điểm) — task sau.

## 2.3 Luồng
Đăng nhập STAFF → `/network` gọi GET catalog → chọn tuyến tải variant OUT; hoặc `/gate` chọn ngữ cảnh demo.

## 2.4 Thiết kế client
`networkService` → `apiRequest`; DTO TypeScript khớp `docs/api/do.md`. Không calculator trên FE.

Kết đoạn: Thiết kế tách danh mục và chuẩn bị cổng, tránh nhân đôi UI.
