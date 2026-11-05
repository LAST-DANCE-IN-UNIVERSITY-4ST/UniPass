Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: `.vibe/UNI-101/TEST.md`, `PLAN.md`

# Chương 3 — Cài đặt và thử nghiệm: Quét QR camera tại cổng (UNI-101)

## 3.1 Kiến trúc

FE `frontend/src/features/gate/components/{QrCameraScanner,GateTapPanel}.tsx`; dependency `jsqr@^1.4.0`.

## 3.2 Server API

Không đổi endpoint (không xuất OpenAPI mới).

## 3.3 Client UI

`/gate` — camera preview, nút Dán mã / Dùng camera, kết quả tap Alert. i18n `gate.scan*` / `usePaste` / `useCamera`. Khi camera lỗi, `GateTapPanel` nhận `onCameraError` và chuyển `inputMode` sang `paste` (F1).

## 3.4 Test cases

Lệnh: `cd frontend && npm run test -- tests/components/gate/GateTapPanel.test.tsx` (Node ≥ 20.19 / 24 theo `package.json`).

| Id | Mô tả | Result |
|---|---|---|
| T1 | Camera mặc định, ẩn ô dán | Đạt |
| T2 | Scan → POST `/taps` + hiện rideId | Đạt |
| T3 | Chế độ dán tay vẫn gửi | Đạt |
| T4 | Hai lần scan khi in-flight → một POST (chống kép lúc đang gửi; cooldown 700ms bằng U1) | Đạt |
| T5 | Lỗi camera → tự chuyển ô dán | Đạt |
| U1 | `SCAN_COOLDOWN_MS === 700` | Đạt |
| U2 | Decode gọi processTap (gộp T2) | Đạt |

`npm run build` (frontend): OK 2026-11-04.

### Đối chiếu spec (chép từ `.vibe/UNI-101/SPECS.md` §6)

Kết luận: `KHỚP SPEC`

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| Q1 a jsQR | `package.json` `jsqr`; `QrCameraScanner.tsx` import/`jsQR(...)` | (thư viện; mock scanner ở test) | Đạt |
| Q2 a auto `processTap` | `GateTapPanel` `onCameraScan` → `submitQr` → `processTap` | T2 / U2 | Đạt |
| Q3 a cooldown 700ms | `SCAN_COOLDOWN_MS` + chặn trong tick | U1 (+ T4 in-flight) | Đạt |
| Q4 b camera mặc định, paste khi lỗi/nút | `inputMode`; `onCameraError` → `setInputMode("paste")` | T1, T3, T5 | Đạt |
| Q5 a không lọc device | Không đụng `GateContextForm` / catalog | — | Đạt (ngoài phạm vi) |
| Q6 a Vitest | `GateTapPanel.test.tsx` | Unit-test run 6/6 | Đạt |
| §1.5 `POST /taps` giữ | `processTap({… qrCode })` | T2, T3 | Đạt |
| §1.7 không tính cước FE | Chỉ hiện `fareAmountVnd` từ API | — | Đạt |

## 3.5 Giao diện kết quả

Staff thấy khung camera; sau quét hiện «Quẹt thành công» / «Quẹt bị từ chối» kèm ride/cước/số dư từ API. Camera lỗi → ô dán tự hiện.

**Kết đoạn.** Ca T1–T5 và U1–U2 Đạt; F1 đã nối fallback paste; UI đã `approve ui`; đối chiếu `KHỚP SPEC`.
