# PLAN — UNI-71 Frontend cổng: chọn ngữ cảnh mạng

Spec: `.vibe/UNI-71/SPECS.md` APPROVED (`approve 1` 2026-11-02)
Framework: **Next.js** (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, `unipass-responsive-ui`, i18n)
Mode: UniBot `auto`

## 1. Quyết định

| Id | Chốt |
|---|---|
| Q1 a | Form `/gate`: tuyến + điểm + chiều + thiết bị; GET UNI-59; **chưa** quẹt |
| Q2 c | Không API/stub quẹt trong task này |
| Q3 a | Giữ App Shell + login staff |
| Q4 | N/A |
| Q5 b | Desktop chính + dùng được mobile |
| Q6 a | Có Playwright e2e sau approve 3 |

## 2. Functions

| Name | In | Out / errors | Spec |
|---|---|---|---|
| `listRoutes` / `listStops` / `listDevices` | — | DTO arrays từ GET public | Q1 a, UNI-59 |
| `GateContextForm` | options API | Chọn routeId, stopId, direction (`BOARD`\|`ALIGHT`), deviceId; hiện tóm tắt chọn; **không** POST quẹt | Q1 a, Q2 c |
| `GatePage` | — | Render form trong shell (thay placeholder) | Q1 a, Q3 a |

Direction chỉ state UI (chưa API). Không tính cước.

## 3. Files

| Path | Action |
|---|---|
| `frontend/src/types/network.ts` | DTO Route/Stop/AfcDevice |
| `frontend/src/services/networkCatalogService.ts` | `apiRequest` GET `/routes`, `/stops`, `/afc-devices` |
| `frontend/src/features/gate/components/GateContextForm.tsx` | Form Ant Design Select |
| `frontend/src/features/gate/lib/direction.ts` | `BOARD` / `ALIGHT` constants + label keys |
| `frontend/src/app/(dashboard)/gate/page.tsx` | Dùng GateContextForm |
| `frontend/src/lib/i18n/dictionaries/vi.json`, `en.json` | Namespace `gate.*` |
| `frontend/tests/components/gate/GateContextForm.test.tsx` | Vitest T |
| `frontend/tests/components/gate/direction.test.ts` | Vitest U1–U2 |
| `frontend/e2e/gate-context.spec.ts` | Playwright Q6 a |
| Overview 3 files `docs/overview/.../bao/uni-71-cong-chon-ngu-canh.md` | Step 4 |

No new npm packages. No Spring changes (API đã có).

## 4. API docs

Không thêm/đổi endpoint server. FE chỉ tiêu thụ GET đã document trong `docs/api/do.md`.

## 5. Overview paths

- `docs/overview/chuong-1-co-so/bao/uni-71-cong-chon-ngu-canh.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-71-cong-chon-ngu-canh.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-71-cong-chon-ngu-canh.md`

## 6. Test command

```text
cd frontend && npm run test -- GateContextForm
cd frontend && npm run test:e2e -- e2e/gate-context.spec.ts
```

(Step 4: `npm run test:report` + Playwright report + `node scripts/test-report.mjs UNI-71 --write`)

## 7. Env

`NEXT_PUBLIC_API_BASE_PATH` (đã có) — names only in DELIVERY.
