# DELIVERY — UNI-101

## 1. Tóm tắt

`/gate` lấy `qrCode` bằng **camera + jsQR** (auto `POST /taps`), cooldown **700ms**; ô dán ẩn mặc định, hiện khi lỗi camera hoặc nút «Dán mã». Backend/`POST /taps`/`GATE:TAP` **không đổi**. Phụ lục B lọc device **ngoài** task (Q5 a).

## 2. File đã stage

Kiểm tra: `git diff --cached --name-only`

- `frontend/package.json`, `frontend/package-lock.json` (`jsqr@^1.4.0`)
- `frontend/src/features/gate/components/GateTapPanel.tsx`
- `frontend/src/features/gate/components/QrCameraScanner.tsx`
- `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json`
- `frontend/tests/components/gate/GateTapPanel.test.tsx`
- `docs/overview/00-muc-luc.md`
- `docs/overview/chuong-1-co-so/bao/uni-101-gate-camera-qr.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-101-gate-camera-qr.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-101-gate-camera-qr.md`
- `.vibe/UNI-101/` (toàn bộ: SESSION, SPECS, PLAN, TEST, DELIVERY, REVIEW, REVIEW-2)

## 3. Commit message (đề xuất)

```text
UNI-101: quét QR camera jsQR tại /gate, giữ ô dán làm fallback
```

## 4. Chạy / deploy

1. FE: Node **≥ 20.19** (khuyến nghị **24.13** theo `frontend/package.json`) — `cd frontend && npm install && npm run dev`
2. Mở `http://localhost:3000/gate` (staff `GATE:TAP`); tab khác `/card` (hành khách) để hiện QR
3. Cho phép quyền camera trình duyệt; đủ sáng, khoảng cách ~một gang tay
4. BE không cần build lại nếu đã chạy UNI-100

## 5. Biến môi trường (tên, không giá trị)

Không thêm biến mới. Camera cần secure context (`localhost` hoặc HTTPS). Giữ các biến tap/QR đã có từ UNI-100 / fare-medium signing trên server.

## 6. Kết quả test (bước 4)

- Vitest: `GateTapPanel.test.tsx` — **6/6 Đạt** (U1 + T1–T5); `node scripts/test-report.mjs UNI-101 --write` — T1–T5 **Đạt**
- `npm run build` (frontend) — **pass**
- `REVIEW.md`: `KHỚP SPEC`; `REVIEW-2.md`: **3/3**

## 7. Thay đổi thiết kế cần báo team

**Không có** (không drop/rename bảng/cột; không migration; không đổi API).

## 8. REVIEW

- Round 1: F1 (onCameraError → paste) đã vá; F2 Expected T4 chỉnh in-flight + U1
- Round 2: N1 thiếu T5 → đã thêm T5; điểm **3/3**
