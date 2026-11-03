Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-38
Nguồn tham chiếu: `.vibe/UNI-38/SPECS.md`, `docs/api/thu.md`

# Chương 1 — Ba màn hình hành khách: mua vé, thẻ & QR, gợi ý

## 1.1. Khảo sát

Chưa có hệ thống vé liên thông trong nước nào gộp cả ba luồng (mua vé, thẻ ảo QR động, gợi ý AI) trên một trang web chạy được cả điện thoại lẫn máy tính cổng soát vé, như mục tiêu ABT của UniPass.

## 1.2. Mô tả bài toán

Ba màn hình hành khách, chạy trên điện thoại: T16a mua vé và thanh toán (chọn gói, xem giá server chốt, trả bằng ví), T16b xem thẻ của tôi và mã QR tự đổi mỗi 30 giây, T16c xem gợi ý đổi gói rẻ hơn (chỉ đọc). Không màn hình nào tính giá hay số tiền tiết kiệm — mọi số hiển thị lấy thẳng từ API.

## 1.3. Tính cấp thiết

Hoàn thiện luồng demo "đăng ký → mua vé → quẹt → chia DTi → duyệt" đã nêu ở `docs/database/00-danh-gia-va-pham-vi.md` — ba màn hình này là phần hành khách tự thao tác được, không cần script test giả.

## 1.4. Công nghệ

Next.js App Router, Ant Design, Tailwind CSS (đúng `unipass-frontend`, `unipass-design-system`). Thêm `qrcode.react@4.2.0` (UNI-38 Q3) để vẽ QR từ chuỗi server đã ký — không có thư viện QR nào trước đó trong repo. Backend Spring Boot thêm hai endpoint đọc nhỏ (không migration): `GET /transit-accounts/mine`, `GET /ticket-recommendations/mine`.
