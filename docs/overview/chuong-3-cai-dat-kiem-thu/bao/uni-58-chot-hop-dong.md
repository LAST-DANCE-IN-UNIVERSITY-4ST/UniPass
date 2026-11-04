# Chương 3 — Cài đặt và thử nghiệm: UNI-58

## 3.1 Kiến trúc

Không đổi process Spring. Cập nhật tài liệu + script `check-locks.mjs` trong `.vibe/UNI-58/`.

## 3.2 Cài đặt Server API

Không có.

## 3.3 Cài đặt Client UI

Không có.

## 3.4 Test cases

| Id | Việc | Kết quả |
|---|---|---|
| T1–T10 | Chuỗi khóa có trong docs đích | Đạt |
| U1–U5 | Hành vi hợp đồng (SeqNo, RING1, Q8 vé tháng, P0 RouteOperator, RideId) | Đạt |

Lệnh: `node .vibe/UNI-58/check-locks.mjs` → `ok 15/15` (2026-10-30).

## 3.5 Giao diện kết quả

Không màn hình. Trạng thái dán: **Sẵn sàng dán** khi review `KHỚP SPEC`.

**Kết đoạn.** UNI-58 đã khóa nghiệp vụ trên giấy và kiểm chứng bằng script đọc tài liệu.
