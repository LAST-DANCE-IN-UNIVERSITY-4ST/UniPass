# Delivery: UNI-51

## 1. Task summary

Tìm kiếm debounce + phân trang danh mục mạng (BE + FE):

- REST list trả `PageResponse` với `q`, `page` (1-based), `size` (mặc định 10, max 50): `/routes`, `/stops`, `/afc-devices`, `/routes/{code}/variants/{dir}/stops`.
- Match contains (ignore case): route code/name; stop code/name; device serial; variant stopCode+stopName.
- FE `/network`: ô search debounce 300ms; đổi trang/perPage gọi API ngay; Tra cứu exact giữ riêng (UNI-50).
- Overview 3 chương + OpenAPI `docs/api/`.

## 2. Files staged

```text
.vibe/UNI-51/
server/src/main/java/vn/unipass/service/calculator/CatalogPageSupport.java
server/src/main/java/vn/unipass/service/NetworkCatalogService.java
server/src/main/java/vn/unipass/service/impl/NetworkCatalogServiceImpl.java
server/src/main/java/vn/unipass/controller/NetworkController.java
server/src/test/java/vn/unipass/service/calculator/CatalogPageSupportTest.java
server/src/test/java/vn/unipass/service/NetworkCatalogPagingTest.java
frontend/src/types/network.ts
frontend/src/services/networkService.ts
frontend/src/features/network/hooks/useDebouncedValue.ts
frontend/src/features/network/components/NetworkCatalogView.tsx
frontend/src/features/network/components/GatePrepareForm.tsx
frontend/src/lib/i18n/dictionaries/vi.json
frontend/src/lib/i18n/dictionaries/en.json
frontend/tests/unit/network/
frontend/tests/components/network/
docs/overview/00-muc-luc.md
docs/overview/chuong-1-co-so/bao/uni-51-mang-luoi-paging.md
docs/overview/chuong-2-phan-tich-thiet-ke/bao/uni-51-mang-luoi-paging.md
docs/overview/chuong-3-cai-dat-kiem-thu/bao/uni-51-mang-luoi-paging.md
docs/api/openapi.json
docs/api/do.md
docs/api/README.md
docs/api/thu.md
docs/api/chia-duyet.md
```

## 3. Commit message

```text
UNI-51: tìm kiếm debounce và phân trang danh mục mạng lưới
```

## 4. Deploy / run

1. Restart API (schema không đổi).
2. `cd frontend && npm run dev`
3. STAFF → Mạng lưới: gõ search / đổi trang.

## 5. Env names (no values)

Như UNI-15/50: `API_BASE_PATH`, `NEXT_PUBLIC_API_BASE_PATH`, `API_URL`, JWT/DB vars.

## 6. Step 4 test results

| Command | Result |
|---|---|
| `.\mvnw.cmd test "-Dtest=CatalogPageSupportTest,NetworkCatalogPagingTest"` | PASS |
| `npm test -- tests/unit/network tests/components/network` | PASS (16) |
| `node scripts/export-openapi.mjs` | wrote docs/api |
| Verdict | `KHỚP SPEC` |
