Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: `.vibe/UNI-104/SPECS.md`, `.vibe/UNI-104/PLAN.md`

# Chương 2 — Phân tích và thiết kế: UX ngữ cảnh cổng (UNI-104)

## 2.1 Yêu cầu chức năng

- Mọi tuyến: Select điểm chỉ từ `stop-sequence` của `routeId` (Q1 **b**, Q2 **a**).
- Chọn điểm → gán device ACTIVE cùng `stopId`; nhiều device → `deviceId` nhỏ nhất; 0 device → Alert (Q3 **a**, Q4 **a**).
- Ô thiết bị read-only; `deviceId` vẫn gửi trong ngữ cảnh tap.
- Không Segmented «Một lần quẹt»; luôn Steps lên→xuống (Q5 **a**).
- Đổi tuyến / clear điểm / reset chuyến: clear device (Q6 **a**).
- Chỉ frontend (Q7 **a**).

## 2.2 Luồng nghiệp vụ

Staff chọn tuyến → tải `stop-sequence` → chọn điểm lên → device tự điền → quẹt BOARD → clear điểm/device khi sang bước xuống hoặc «Chuyến mới» → chọn điểm xuống → device mới → quẹt ALIGHT. Camera/paste giữ UNI-101. Nếu tải sequence lỗi: Alert i18n `gate.sequenceLoadError`, danh sách điểm rỗng (REVIEW P5; không có Answer riêng).

## 2.3 Thiết kế lớp

`pickDeviceForStop` (pure, ACTIVE + `stopId`, nhiều thì `deviceId` min) → `GateContextForm` (catalog + form + Alert thiếu device) → `GateTapPanel` (không đổi hợp đồng tap; hiện số cước API trả về).

## 2.4 Dữ liệu

Đọc `GET /routes`, `GET /afc-devices`, `GET /routes/{id}/stop-sequence` (variant đầu, `stops[]` theo `seqNo`). Không migration. Không đổi `POST /taps`.

**Kết đoạn.** Thiết kế FE bám Answers Q1–Q7; quan hệ stop–device lấy từ catalog seed.
