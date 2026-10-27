# Plan: UNI-50 — Frontend đọc danh mục mạng lưới (UNI-15)

Status: `APPROVED` (auto sau `approve 1`)
Spec: `.vibe/UNI-50/SPECS.md` (`APPROVED`)

## 1. Framework

Next.js App Router trong `frontend/` + Ant Design + Tailwind + Zustand, TypeScript strict (`unipass-frontend`, `unipass-nextjs`, `unipass-design-system`, `unipass-responsive-ui`, `unipass-frontend-i18n`). Không công thức tiền / cự ly trên FE (SPECS §1.2). Không đổi backend. Không endpoint mới → không phần API docs.

## 2. Hàm / thành phần

| Hàm / thành phần | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| `listRoutes()` | — | `Route[]` từ `GET /routes` | `ApiError` | §1.1; Q1 c; `docs/api/do.md` |
| `listStops()` | — | `Stop[]` từ `GET /stops` | `ApiError` | §1.1 |
| `listAfcDevices()` | — | `AfcDevice[]` từ `GET /afc-devices` | `ApiError` | §1.1 |
| `listVariantStops(routeCode, directionCode)` | mã tuyến, chiều (`OUT` demo) | `RouteVariantStop[]` từ `GET /routes/{code}/variants/{dir}/stops` | `ApiError` | §1.1; Q5 a |
| `getRoute(routeCode)` | mã tuyến | `Route` từ `GET /routes/{code}` | `ApiError` (404 ROUTE_NOT_FOUND) | Q7 a |
| `getStop(stopCode)` | mã điểm | `Stop` từ `GET /stops/{code}` | `ApiError` (404 STOP_NOT_FOUND) | Q7 a |
| `networkErrorMessage(error, t)` | lỗi bất kỳ | text UI: message server; status 0 → i18n mạng; còn lại generic | — | Q4 a |
| `NetworkCatalogView` | — | Bảng tuyến, điểm, thiết bị; chọn tuyến → bảng điểm OUT; click hàng tuyến/điểm → Drawer gọi `getRoute` / `getStop` | hiện lỗi / 404 | Q1 a; Q2 a; Q5 a; Q7 a |
| `GatePrepareForm` | — | Select tuyến / điểm / thiết bị từ API; hiện lựa chọn đã chọn; **không** gọi API quẹt | hiện lỗi | Q1 b; Q2b = 1 |
| `getNavItemsForUserType` (sửa) | `STAFF` | Thêm mục `nav.network` → `/network` (8 mục) | — | Q2 a; Q3 a |

## 3. Files (chỉ các file này)

| File | Việc | Spec |
|---|---|---|
| `frontend/src/types/network.ts` | DTO khớp `RouteResponse`, `StopResponse`, `AfcDeviceResponse`, `RouteVariantStopResponse` | §3 |
| `frontend/src/services/networkService.ts` | 4 hàm GET qua `apiRequest` | §1.1 |
| `frontend/src/features/network/lib/networkErrorMessage.ts` | Q4 a | Q4 |
| `frontend/src/features/network/components/NetworkCatalogView.tsx` | UI `/network` | Q1 a, Q5 a |
| `frontend/src/features/network/components/GatePrepareForm.tsx` | UI `/gate` chọn seed | Q1 b, Q2b |
| `frontend/src/app/(dashboard)/network/page.tsx` | Client page gắn `NetworkCatalogView` | Q2 a |
| `frontend/src/app/(dashboard)/gate/page.tsx` | Thay `PagePlaceholder` bằng `GatePrepareForm` | Q1 b |
| `frontend/src/components/layout/navConfig.ts` | Thêm STAFF nav `/network` | Q2 a |
| `frontend/src/lib/i18n/dictionaries/vi.json` | `nav.network`, namespace `network.*` | §1.4 |
| `frontend/src/lib/i18n/dictionaries/en.json` | Cùng khóa | §1.4 |

### Test files (bước 4 — chưa tạo ở bước 3)

| File | Việc |
|---|---|
| `frontend/tests/unit/network/networkService.test.ts` | Unit behaviors U* gọi service + fake fetch |
| `frontend/tests/unit/network/networkErrorMessage.test.ts` | U lỗi mạng / message server |
| `frontend/tests/unit/layout/navConfig.test.ts` | Sửa U1: STAFF 8 mục gồm `/network` |
| `frontend/tests/components/layout/SidebarNavigation.test.tsx` | Sửa T3: hiện «Mạng lưới» |
| `frontend/tests/components/network/NetworkCatalogView.test.tsx` | Screen T* catalog + bảng cum |
| `frontend/tests/components/network/GatePrepareForm.test.tsx` | Screen T* chọn cổng |

### Overview (bước 4 — chưa tạo ở bước 3)

| File |
|---|
| `docs/overview/chuong-1-co-so/bao/uni-50-mang-luoi-fe.md` |
| `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-50-mang-luoi-fe.md` |
| `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-50-mang-luoi-fe.md` |
| `docs/overview/00-muc-luc.md` (thêm hàng) |

## 4. Lệnh test

```bash
cd frontend && npm test -- tests/unit/network tests/components/network tests/unit/layout/navConfig.test.ts tests/components/layout/SidebarNavigation.test.tsx
```

Sau dictionary: `node .cursor/skills/unipass-frontend/scripts/check-i18n.mjs`  
Sau UI: `node .cursor/skills/unipass-design-system/scripts/check-design-tokens.mjs`

## 5. API docs

Không áp dụng (không đổi Spring controller).
