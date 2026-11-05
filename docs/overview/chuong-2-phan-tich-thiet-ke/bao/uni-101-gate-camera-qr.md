Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: `.vibe/UNI-101/SPECS.md`, `.vibe/UNI-101/PLAN.md`

# Chương 2 — Phân tích và thiết kế: Quét QR camera tại cổng (UNI-101)

## 2.1 Yêu cầu chức năng

- Camera mặc định trên `GateTapPanel` khi đã chọn ngữ cảnh (Q4 **b**).
- Decode khung hình bằng `jsQR` → tự `processTap` (Q2 **a**).
- Cooldown **700ms** giữa các lần chấp nhận decode (Q3 **a**).
- Nút «Dán mã» / «Dùng camera»; paste gọi `POST /taps` như UNI-100.
- Camera lỗi: `QrCameraScanner` gọi `onCameraError(message)` → `GateTapPanel` `setInputMode("paste")` (Q4 **b**; F1 đã nối callback).
- Không đổi backend; không lọc thiết bị theo stop (Q5 **a**).

## 2.2 Luồng nghiệp vụ

Staff chọn route/stop/direction/device → bật camera → khách đưa `/card` QR → decode → `POST /taps` → hiện Cho đi / Từ chối. `getUserMedia` lỗi → scanner báo `onCameraError` → panel tự mở ô dán (không cần bấm «Dán mã» trước).

## 2.3 Thiết kế lớp

`QrCameraScanner` (media + canvas + jsQR, `onCameraError`) → `GateTapPanel` (`submitQr` / `inFlightRef` / `onCameraError` → paste) → `tapService.processTap` (giữ nguyên).

## 2.4 Dữ liệu

Không ghi bảng mới. Chỉ gửi payload tap đã có.

**Kết đoạn.** Thiết kế FE-only bám Answers Q1–Q6; hợp đồng quẹt giữ nguyên UNI-100.
