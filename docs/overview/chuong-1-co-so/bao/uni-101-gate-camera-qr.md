Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: `.vibe/UNI-101/SPECS.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md` §4, `docs/specs/bao/00-module-do.md` §6

# Chương 1 — Cơ sở: Quét QR camera tại cổng (UNI-101)

## 1.1 Khảo sát

Demo kiến trúc (`02-cong-nghe-va-demo.md` §4) mô tả camera laptop nhìn QR trên điện thoại; ô dán chuỗi chỉ khi camera hỏng. UNI-100 đã nối `POST /taps` nhưng `/gate` dùng ô dán làm chính (SPECS F.23).

## 1.2 Mô tả bài toán

UNI-101 đưa camera + `jsQR` làm cách lấy `qrCode` chính trên `/gate`; vẫn gọi cùng API quẹt staff (`GATE:TAP`). Ô dán ẩn mặc định; hiện khi nhân viên bấm «Dán mã» hoặc khi camera lỗi (`getUserMedia` từ chối / không hỗ trợ) — panel tự chuyển sang chế độ dán (Answer Q4 **b**; sau sửa F1).

## 1.3 Tính cấp thiết

Không có quét quang học thì buổi bảo vệ lệch kịch bản demo §4 và thao tác khách phải copy chuỗi cho nhân viên.

## 1.4 Công nghệ

Next.js App Router, Ant Design, `jsqr` (Q1 **a**), `getUserMedia` trên `localhost`/HTTPS. Không đổi Spring / migration.

**Kết đoạn.** UNI-101 khôi phục đúng vai trò camera trong demo cổng mà không đụng hợp đồng `POST /taps`.
