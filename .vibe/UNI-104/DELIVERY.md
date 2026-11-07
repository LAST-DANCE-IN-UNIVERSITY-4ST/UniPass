# DELIVERY — UNI-104

## 1. Task summary

UX màn `/gate` (module Đo):

- Chọn tuyến → danh sách điểm lấy từ `GET /routes/{routeId}/stop-sequence` (mọi mode).
- Chọn điểm → tự gắn thiết bị AFC ACTIVE cùng `stopId` (nhiều → `deviceId` nhỏ nhất); ô read-only; Alert nếu không có device.
- Bỏ tab «Một lần quẹt»; chỉ luồng quẹt lên → xuống.
- Không đổi Spring / `POST /taps` / camera.

## 2. Files staged

Production:

- `frontend/src/features/gate/lib/routeStopFilter.ts`
- `frontend/src/features/gate/components/GateContextForm.tsx`
- `frontend/src/app/(dashboard)/gate/page.tsx`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`

Tests:

- `frontend/tests/components/gate/GateContextForm.test.tsx`
- `frontend/tests/features/gate/pickDeviceForStop.test.ts`

Overview:

- `docs/overview/chuong-1-co-so/bao/uni-104-gate-context-ux.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-104-gate-context-ux.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-104-gate-context-ux.md`
- `docs/overview/00-muc-luc.md`

Task log:

- `.vibe/UNI-104/` (SESSION, SPECS, PLAN, TEST, DELIVERY, REVIEW, REVIEW-2)

**Không stage:** `.cursor/agent-gate.json`, `.env`, `frontend/package.json` / `package-lock.json` (chỉ `npm install` lại `pdfmake@0.3.12` đã khai từ UNI-78 để build local — không thuộc PLAN UNI-104).

## 3. Commit message

```text
UNI-104: lọc điểm theo tuyến và tự gắn AFC trên cổng, bỏ quẹt một lần
```

## 4. Run / deploy

1. `cd frontend && npm install` (nếu máy thiếu `pdfmake` thì build sẽ fail — dependency đã có trong package.json từ UNI-78).
2. `npm run dev` → mở `/gate` với staff có `GATE:TAP`.
3. Backend catalog (`/routes`, `/afc-devices`, `/routes/{id}/stop-sequence`) như demo hiện có — không migration mới.

## 5. Environment variables (names only)

- `NEXT_PUBLIC_API_BASE_PATH` (đã dùng sẵn)

Không biến mới.

## 6. Step 4 test results

| Run | Command | Result |
|---|---|---|
| Scenario + unit | `cd frontend && npm run test -- tests/components/gate/GateContextForm.test.tsx tests/features/gate/pickDeviceForStop.test.ts` | **11/11 Đạt** (T1–T6, U1–U4) |
| Build | `cd frontend && npm run build` | OK 2026-11-06 |
| Review | `REVIEW.md` / `REVIEW-2.md` | `KHỚP SPEC` / **3/3** |

## 7. Thay đổi thiết kế cần báo team

Không có (không drop/rename/move bảng hoặc cột).
