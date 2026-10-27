Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-50
Nguồn tham chiếu: `.vibe/UNI-50/SPECS.md`, `docs/api/do.md`, overview UNI-15

# Chương 1 — Cơ sở: Giao diện đọc danh mục mạng lưới

## 1.1 Khảo sát liên quan
UNI-15 đã seed và mở REST chỉ đọc (tuyến, điểm, thiết bị AFC, điểm trên biến thể). App shell STAFF (UNI-44) cần màn hình để hội đồng xem được seed đó trên trình duyệt, không chỉ Swagger.

## 1.2 Bài toán chức năng
Xây hai màn STAFF trên Next.js: `/network` (danh mục + bảng điểm OUT với `cumulativeDistanceM`) và `/gate` (chọn tuyến / điểm / thiết bị seed, chưa quẹt).

## 1.3 Cấp thiết
Không có UI thì không demo được RING1, serial cổng và số cum 700 / 12.500 m đã khóa cho bài giá.

## 1.4 Công nghệ
Next.js App Router, Ant Design, i18n vi/en, `apiClient` cookie session. FE không tính cự ly.

Kết đoạn: Chức năng là lớp client đọc REST mạng đã có từ UNI-15.
