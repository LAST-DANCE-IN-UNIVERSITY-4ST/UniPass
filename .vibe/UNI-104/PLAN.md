# PLAN — UNI-104 `/gate` lọc điểm theo tuyến, tự gán AFC, bỏ tab một lần quẹt

Spec: `.vibe/UNI-104/SPECS.md` APPROVED (`approve 1` 2026-11-06)
Framework: **Next.js** (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, i18n)
Mode: UniBot `auto`
Answers: Q1 **b** mọi tuyến · Q2 **a** `stop-sequence` · Q3 **a** read-only device · Q4 **a** Alert nếu 0 / min `deviceId` nếu nhiều · Q5 **a** luôn trip · Q6 **a** clear device khi clear stop/route · Q7 **a** chỉ frontend

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 b | Select điểm chỉ lấy điểm thuộc tuyến đã chọn (bus + metro + …) |
| Q2 a | Sau chọn `routeId` → `GET /routes/{routeId}/stop-sequence` → options từ `stops[]` |
| Q3 a | Ẩn Select device; ô read-only hiện serial (+ type); `deviceId` trong form state |
| Q4 a | 0 device ACTIVE cùng `stopId`: Alert i18n, không complete; nhiều: `deviceId` nhỏ nhất |
| Q5 a | Xóa Segmented / nhánh `single`; luôn luồng lên→xuống |
| Q6 a | Đổi tuyến / clear stop / reset: clear `deviceId`; chọn điểm: gán lại |
| Q7 a | Chỉ `frontend/**`; không Spring |

Backend / `POST /taps` / camera: **không đổi**.

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `pickDeviceForStop` | `devices: AfcDeviceDto[]`, `stopId: number` | `AfcDeviceDto \| undefined` — ACTIVE + `stopId` khớp; nếu nhiều lấy `deviceId` min | Q3 a, Q4 a |
| `GateContextForm` (cập nhật) | catalog routes/devices; stop-sequence theo route | Form: route → stops thuộc tuyến; stop → device read-only; Steps trip only; không Segmented single | Q1–Q6, §1.1 |
| `fetchRouteStopSequence` (giữ) | `routeId` | `RouteStopSequenceDto` | Q2 a — không sửa service |

## 3. Files

| Path | Action | Spec |
|---|---|---|
| `frontend/src/features/gate/lib/routeStopFilter.ts` | Đổi/`pickDeviceForStop`; bỏ hoặc không dùng `stopsForRoute` theo kind | Q1 b, Q4 a |
| `frontend/src/features/gate/components/GateContextForm.tsx` | Trip-only; load sequence; auto device; read-only Input; Alert thiếu device | Q1–Q6 |
| `frontend/src/app/(dashboard)/gate/page.tsx` | Comment cập nhật (bỏ single) | Q5 a |
| `frontend/src/lib/i18n/dictionaries/vi.json` | Keys: `deviceAuto` / `deviceMissing` / subtitle trip-only; có thể bỏ dùng `modeSingle` | Q3–Q5 |
| `frontend/src/lib/i18n/dictionaries/en.json` | Cùng keys | i18n |
| `frontend/tests/components/gate/GateContextForm.test.tsx` | Step 4 — sửa T theo UX mới (mock stop-sequence) | TEST T* |
| `frontend/tests/features/gate/pickDeviceForStop.test.ts` | Step 4 — unit U* | Unit behaviors |
| Overview 3 files `docs/overview/.../bao/uni-104-gate-context-ux.md` | Step 4 | overview-docs |

Không Spring. Không migration. Không API docs mới.

## 4. API docs

Không thêm/đổi endpoint. Không chạy `unipass docs`.

## 5. Overview paths (step 4)

- `docs/overview/chuong-1-co-so/bao/uni-104-gate-context-ux.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-104-gate-context-ux.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-104-gate-context-ux.md`

## 6. Test command (step 4)

```text
cd frontend && npm run test -- tests/components/gate/GateContextForm.test.tsx tests/features/gate/pickDeviceForStop.test.ts
```

(`node scripts/test-report.mjs UNI-104 --write` sau khi có kết quả)

## 7. Env

Không env mới.
