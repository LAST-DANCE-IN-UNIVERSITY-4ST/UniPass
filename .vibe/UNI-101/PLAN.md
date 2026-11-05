# PLAN — UNI-101 `/gate` quét QR camera (jsQR)

Spec: `.vibe/UNI-101/SPECS.md` APPROVED (`approve 1` 2026-11-04)
Framework: **Next.js** (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, i18n)
Mode: UniBot `auto`
Answers: Q1 **a** jsQR · Q2 **a** auto `processTap` · Q3 **a** cooldown **700ms** · Q4 **b** ô dán ẩn mặc định · Q5 **a** không phụ lục B · Q6 **a** Vitest, không Playwright

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 a | Thêm npm `jsqr`; `getUserMedia` + `<video>`/`<canvas>` + `jsQR(...)` |
| Q2 a | Decode hợp lệ → set `qrCode` + gọi `processTap` một lần |
| Q3 a | Cooldown **700ms** sau mỗi lần chấp nhận decode (tránh spam khung hình) |
| Q4 b | Mặc định camera; hiện ô dán khi lỗi camera hoặc nút «Dán mã» |
| Q5 a | Không đổi catalog / `afc-devices` |
| Q6 a | Vitest component (mock scanner); không Playwright mới |

Backend / `POST /taps` / `GATE:TAP`: **không đổi**.

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `QrCameraScanner` | `active`, `disabled`, `onScan(raw)`, cooldown 700ms | Gọi `onScan` khi `jsQR` đọc được chuỗi không rỗng; báo lỗi nếu không xin được camera | Q1 a, Q3 a, demo §4 |
| `GateTapPanel` (cập nhật) | `context`, `onTapResult` | Chế độ `camera` (mặc định) / `paste`; camera: `onScan` → `processTap`; paste: TextArea + «Gửi quẹt» như UNI-100 | Q2 a, Q4 b, §1.5 |
| `processTap` (giữ) | TapRequest FE | TapResponseDto | UNI-100 — không sửa service |

Không validate `UP1.` trên FE (BE `QrCodeFormat.parse`).

## 3. Files

| Path | Action |
|---|---|
| `frontend/package.json` | Thêm dependency `jsqr` (+ types nếu package không kèm) |
| `frontend/src/features/gate/components/QrCameraScanner.tsx` | **Viết lại** dùng jsQR (thay WIP `html5-qrcode`) |
| `frontend/src/features/gate/components/GateTapPanel.tsx` | Camera mặc định + paste ẩn; auto tap; `active={!submitting}` |
| `frontend/src/lib/i18n/dictionaries/vi.json` | Keys `gate.scanHint`, `gate.camera*`, `gate.usePaste`, `gate.useCamera`, … |
| `frontend/src/lib/i18n/dictionaries/en.json` | Cùng keys |
| `frontend/tests/components/gate/GateTapPanel.test.tsx` | Step 4 — Vitest T (đã có mock skeleton; chỉnh khớp Q4 b / cooldown) |
| Overview 3 files `docs/overview/.../bao/uni-101-gate-camera-qr.md` | Step 4 |

Không Spring. Không migration. Không đụng `GateContextForm` catalog (Q5 a). Có thể chỉnh copy `tripStep*Desc` i18n nếu còn chữ «dán» làm chính.

## 4. API docs

Không thêm/đổi endpoint. Không chạy `unipass docs`.

## 5. Overview paths (step 4)

- `docs/overview/chuong-1-co-so/bao/uni-101-gate-camera-qr.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-101-gate-camera-qr.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-101-gate-camera-qr.md`

## 6. Test command (step 4)

```text
cd frontend && npm run test -- tests/components/gate/GateTapPanel.test.tsx
```

(`node scripts/test-report.mjs UNI-101 --write` sau khi có kết quả)

## 7. Env

Không env mới. Camera cần secure context: `http://localhost:3000/gate` (đã ghi SPECS).

## 8. Hằng số từ Answer

| Name | Value | Oracle |
|---|---|---|
| `SCAN_COOLDOWN_MS` | `700` | SPECS Q3 Answer `a, N=700ms` |
