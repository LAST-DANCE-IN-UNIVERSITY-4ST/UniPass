# Delivery: UNI-50

## 1. Task summary

Frontend STAFF đọc REST mạng UNI-15 để demo:

- Nav «Mạng lưới» → `/network`: list tuyến / điểm / thiết bị AFC; bảng điểm OUT với `cumulativeDistanceM` (hiển thị 700 / 12500 từ API); tra cứu + click hàng → `GET /routes/{code}` / `GET /stops/{code}` (Drawer, 404 hiện message).
- `/gate`: chọn tuyến / điểm / thiết bị seed — chưa quẹt.
- i18n vi/en; Vitest; overview 3 chương.

Không làm: HTTP `NetworkQuery`, quẹt, CRUD mạng, đổi backend.

## 2. Files staged

```text
.vibe/UNI-50/SESSION.md
.vibe/UNI-50/SPECS.md
.vibe/UNI-50/PLAN.md
.vibe/UNI-50/TEST.md
.vibe/UNI-50/DELIVERY.md
frontend/src/types/network.ts
frontend/src/services/networkService.ts
frontend/src/features/network/lib/networkErrorMessage.ts
frontend/src/features/network/components/NetworkCatalogView.tsx
frontend/src/features/network/components/GatePrepareForm.tsx
frontend/src/app/(dashboard)/network/page.tsx
frontend/src/app/(dashboard)/gate/page.tsx
frontend/src/components/layout/navConfig.ts
frontend/src/lib/i18n/dictionaries/vi.json
frontend/src/lib/i18n/dictionaries/en.json
frontend/tests/unit/network/networkService.test.ts
frontend/tests/unit/network/networkErrorMessage.test.ts
frontend/tests/unit/layout/navConfig.test.ts
frontend/tests/components/network/NetworkCatalogView.test.tsx
frontend/tests/components/network/GatePrepareForm.test.tsx
frontend/tests/components/layout/SidebarNavigation.test.tsx
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-50-mang-luoi-fe.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-50-mang-luoi-fe.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-50-mang-luoi-fe.md
```

## 3. Commit message

```text
UNI-50: FE danh mục mạng lưới và chuẩn bị cổng từ REST UNI-15
```

## 4. Deploy / run

1. Backend + seed UNI-15 chạy (`docker compose` / API health).
2. `cd frontend && npm install && npm run dev`
3. Đăng nhập STAFF → **Mạng lưới** / **Cổng soát vé**

## 5. Env names (no values)

`NEXT_PUBLIC_API_BASE_PATH`, `API_URL` (rewrite Next), biến backend JWT/DB như UNI-15

## 6. Step 4 test results

| Command | Result |
|---|---|
| `npm test -- tests/unit/network tests/components/network tests/unit/layout/navConfig.test.ts tests/components/layout/SidebarNavigation.test.tsx` | PASS (27 tests) |
| `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs` | OK |
| Verdict SPECS §6 | `KHỚP SPEC` |
