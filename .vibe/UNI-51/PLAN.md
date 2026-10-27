# Plan: UNI-51 — Tìm kiếm debounce + phân trang danh mục mạng

Status: `APPROVED` (auto sau `approve 1`)
Spec: `.vibe/UNI-51/SPECS.md`

## 1. Framework

**Spring Boot** (mở rộng REST network) + **Next.js** (UI `/network`). Hai phần trong cùng task (Q1 a). Không thư viện npm mới — debounce bằng `setTimeout` / hook nội bộ.

## 2. Hàm

| Hàm | Vào | Ra | Lỗi | Spec |
|---|---|---|---|---|
| `CatalogPageSupport.validate(page, size)` | page≥1, 1≤size≤50 | — | `INVALID_KEY` 400 | Q3, Q5, Q5b |
| `CatalogPageSupport.slice(list, page, size)` | list đã lọc | `PageResponse` | — | Q3 |
| `listRoutes(q, page, size)` | optional q | `PageResponse<RouteResponse>` | 400 | Q1 a, Q2 c, Q3 |
| `listStops(q, page, size)` | optional q | `PageResponse<StopResponse>` | 400 | Q2, Q3 |
| `listDevices(q, page, size)` | optional q | `PageResponse<AfcDeviceResponse>` | 400 | Q2, Q3 |
| `listVariantStops(route, dir, q, page, size)` | bắt buộc route+dir | `PageResponse<…>` | 400; 404 ROUTE_NOT_FOUND | Q2 c, Q7 a |
| `useDebouncedValue(value, 300)` | chuỗi | giá trị sau 300ms | — | Q4 |
| `NetworkCatalogView` | — | Ô search (debounce) + Table page/size (gọi ngay); giữ Tra cứu exact | — | Q4, Q5, Q6 a |

Match `q` (contains, ignore case): route code/name; stop code/name; device serial; variant stopCode+stopName (Q7 a). `q` blank = không lọc.

## 3. Files

### Backend

| File | Việc |
|---|---|
| `service/calculator/CatalogPageSupport.java` | validate + slice (pure) |
| `service/NetworkCatalogService.java` | Đổi chữ ký list → PageResponse + q/page/size |
| `service/impl/NetworkCatalogServiceImpl.java` | Lọc + slice |
| `controller/NetworkController.java` | `@RequestParam` q, page (default 1), size (default 10); OpenAPI |
| `ErrorCode` / docs | Dùng `INVALID_KEY` khi page/size ngoài khoảng |

### Frontend

| File | Việc |
|---|---|
| `types/network.ts` | `PageResult<T>` |
| `services/networkService.ts` | Query string; trả `PageResult` |
| `features/network/hooks/useDebouncedValue.ts` | 300ms |
| `features/network/components/NetworkCatalogView.tsx` | Search + server pagination 4 tab |
| `features/network/components/GatePrepareForm.tsx` | Load selects: `page=1&size=50&q=` |
| `dictionaries` vi/en | `network.search*`, pagination labels nếu cần |

### Tests (bước 4)

| File |
|---|
| `server/.../calculator/CatalogPageSupportTest.java` |
| `server/.../service/NetworkCatalogPagingTest.java` (domain, fake lists / service với mock repo nếu cần — ưu tiên calculator + service unit với in-memory) |
| `frontend/tests/unit/network/useDebouncedValue.test.ts` |
| `frontend/tests/unit/network/networkService.test.ts` (sửa) |
| `frontend/tests/components/network/NetworkCatalogView.test.tsx` (sửa) |

### Overview (bước 4)

| File |
|---|
| `docs/overview/chuong-1-co-so/bao/uni-51-mang-luoi-paging.md` |
| `docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-51-mang-luoi-paging.md` |
| `docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-51-mang-luoi-paging.md` |
| `docs/overview/00-muc-luc.md` |

## 4. API docs

| Endpoint | Tag | Auth | Errors | Group |
|---|---|---|---|---|
| `GET /routes?q&page&size` | Network | bearer | 400 INVALID_KEY | `2-do` |
| `GET /stops?q&page&size` | Network | bearer | 400 | `2-do` |
| `GET /afc-devices?q&page&size` | Network | bearer | 400 | `2-do` |
| `GET /routes/{code}/variants/{dir}/stops?q&page&size` | Network | bearer | 400; 404 ROUTE_NOT_FOUND | `2-do` |

Export: `node scripts/export-openapi.mjs` hoặc `unipass docs` → `docs/api/do.md`, `openapi.json`.

## 5. Lệnh test

```text
cd server && .\mvnw.cmd test "-Dtest=CatalogPageSupportTest,NetworkCatalogPagingTest"
cd frontend && npm test -- tests/unit/network tests/components/network
```
