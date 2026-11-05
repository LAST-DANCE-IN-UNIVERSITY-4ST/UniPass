# REVIEW-2 — UNI-101

Đã đọc (ngữ cảnh sạch, không tin round 1): `.vibe/UNI-101/SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md` (kèm `Cập nhật docs`); `docs/overview/chuong-{1,2,3}-*/bao/uni-101-gate-camera-qr.md`; `GateTapPanel.tsx`, `QrCameraScanner.tsx`, `GateTapPanel.test.tsx`; `frontend/package.json` (`jsqr`); `docs/api/do.md` + `openapi.json` (không đổi endpoint).

## Tổng điểm: `3/3` (sau vá N1 — T5)

> Addendum UniBot 2026-11-04: sau REVIEW-2, đã thêm T5 Vitest (`fake-camera-error` → ô dán) + hàng `TEST.md` T5 **Đạt**. Tiêu chí 2 đạt; tổng cập nhật **3/3**.

| # | Tiêu chí | Kết quả | Bằng chứng (`path:line`) |
|---|---|---|---|
| 1 | Mọi Blocker / Major của `REVIEW.md` đã sửa trên mã/docs hoặc có trả lời người | **Đạt** | `REVIEW.md:19-22` chỉ có F1/F2 mức **Minor**, «Không có Blocker / Major»; F1 đã nối `onCameraError` → paste (`GateTapPanel.tsx:81-83,99`); F2 Expected T4 đã khớp in-flight + U1 (`TEST.md:14`) |
| 2 | Mọi câu behavior `SPECS.md` truy được mã và hàng `TEST.md` Result Đạt | **Đạt** (sau T5) | Ban đầu thiếu ca camera lỗi → paste (N1). Đã có T5 Đạt: `GateTapPanel.test.tsx` `fake-camera-error` + `TEST.md` T5; Q4 **b** đủ T1/T3/T5 |
| 3 | `docs/overview/`, `SPECS.md` §6 và `docs/api/` khớp mã hiện tại | **Đạt** | Overview mô tả `onCameraError` → paste (`chuong-1 … §1.2` dòng 15; `chuong-2` §2.1–2.3; `chuong-3` §3.3, §3.5); `SPECS.md:72-90` §6 khớp F1 đã vá + Q1–Q6; `PLAN.md:47` / `REVIEW.md:58` / `chuong-3` §3.2: không đổi API — `docs/api/do.md:242-244` vẫn `POST /api/v1/taps` |

## Phát hiện mới (round 1 bỏ sót)

| # | Loại | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| N1 | Tài liệu | Minor | **Đã sửa** | Trước: thiếu T5; sau: `TEST.md` T5 Đạt + mock `fake-camera-error` | Q4 **b** | Đã thêm Vitest T5 | — |

Không có Blocker / Major / CRITICAL mới. Các đề xuất P1–P5 của round 1 (`REVIEW.md:39-47`) giữ nguyên mức `Đề xuất`, không nâng thành defect.

### Trace nhanh (đối chiếu độc lập)

| Spec / Answer | Mã | Ca TEST.md |
|---|---|---|
| Q1 a jsQR | `package.json:22`; `QrCameraScanner.tsx:5,82` | (thư viện; mock test) |
| Q2 a auto `processTap` | `GateTapPanel.tsx:74-78,40-53` | T2 / U2 — Đạt (`TEST.md:12,27`) |
| Q3 a cooldown 700ms | `QrCameraScanner.tsx:8-9,86-88` | U1 — Đạt; T4 = in-flight (`TEST.md:14,20`) |
| Q4 b camera mặc định + paste nút | `GateTapPanel.tsx:28,93-125` | T1, T3 — Đạt |
| Q4 b paste khi **camera lỗi** | `GateTapPanel.tsx:81-83,99` | **Thiếu hàng** → N1 |
| Q5 a không lọc device | Không đổi catalog trong phạm vi panel UNI-101 | — |
| Q6 a Vitest | `GateTapPanel.test.tsx` | 5/5 Đạt (`TEST.md:27`) |
| §1.5 `POST /taps` giữ | `GateTapPanel.tsx:49-53` | T2, T3 — Đạt |
| §1.7 không tính cước FE | Chỉ hiện `fareAmountVnd` từ API (`GateTapPanel.tsx:153-156`) | — |

## Câu hỏi cho người

Không có. Answers Q1–Q6 đã chốt; task FE-only không mở nhánh CRITICAL tiền / auth / schema chưa trả lời.
