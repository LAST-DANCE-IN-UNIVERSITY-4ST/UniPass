# DELIVERY — UNI-71

## 1. Tóm tắt

Màn staff `/gate`: form chọn tuyến, điểm dừng, chiều (`BOARD`/`ALIGHT`), thiết bị AFC từ GET catalog UNI-59; hiện tóm tắt chọn; **không** quẹt / không tính cước. Giữ App Shell + login staff. Vitest T1–T6 + U1–U2; Playwright T7 (mock auth/catalog). Overview `uni-71-cong-chon-ngu-canh` × 3.

## 2. File đã stage

- `frontend/src/types/network.ts`
- `frontend/src/services/networkCatalogService.ts`
- `frontend/src/features/gate/components/GateContextForm.tsx`
- `frontend/src/features/gate/lib/direction.ts`
- `frontend/src/app/(dashboard)/gate/page.tsx`
- `frontend/src/lib/i18n/dictionaries/vi.json`
- `frontend/src/lib/i18n/dictionaries/en.json`
- `frontend/tests/components/gate/GateContextForm.test.tsx`
- `frontend/tests/components/gate/direction.test.ts`
- `frontend/e2e/gate-context.spec.ts`
- `frontend/playwright.config.ts` (`baseURL` → `localhost:3000`)
- `docs/overview/chuong-1-co-so/bao/uni-71-cong-chon-ngu-canh.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-71-cong-chon-ngu-canh.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-71-cong-chon-ngu-canh.md`
- `docs/overview/00-muc-luc.md` (chỉ thêm dòng UNI-71; dòng UNI-58/59 để commit task tương ứng)
- `.vibe/UNI-71/` (SESSION, SPECS, PLAN, TEST, DELIVERY)

## 3. Commit message đề xuất

```text
UNI-71: form cổng chọn tuyến điểm chiều và thiết bị AFC
```

## 4. Chạy / deploy

1. Backend UNI-59 đã có GET catalog; bật `SEED_NETWORK_DEMO=true` khi cần dữ liệu demo.
2. `frontend/.env` / `.env.local`: `API_URL`, `NEXT_PUBLIC_API_BASE_PATH=/api/v1`.
3. `cd frontend && npm install && npm run dev`
4. Đăng nhập staff → menu «Cổng soát vé» → `/gate`.
5. Test: `npm run test -- tests/components/gate --pool=threads`; e2e cần server `localhost:3000` rồi `npx playwright test e2e/gate-context.spec.ts`.

Không commit/push/deploy từ agent.

## 5. Biến môi trường (tên only)

| Tên | Vai trò |
|---|---|
| `NEXT_PUBLIC_API_BASE_PATH` | Prefix API trên web origin (đã có) |
| `API_URL` | Đích rewrite Next → Spring |
| `SEED_NETWORK_DEMO` | Seed catalog phía server (UNI-59) |
| `PLAYWRIGHT_BASE_URL` | Tuỳ chọn; mặc định `http://localhost:3000` |

## 6. Kết quả test bước 4

| Id | Result |
|---|---|
| T1–T6 | Đạt (Vitest `GateContextForm`) |
| T7 | Đạt (Playwright) |
| U1–U2 | Đạt (`direction.test.ts`) |
| U3 | Đạt (trong T3) |
| SPECS §6 | `KHỚP SPEC` |

## 7. Thay đổi thiết kế cần báo team

Không có (không drop/rename/move bảng hay cột).
