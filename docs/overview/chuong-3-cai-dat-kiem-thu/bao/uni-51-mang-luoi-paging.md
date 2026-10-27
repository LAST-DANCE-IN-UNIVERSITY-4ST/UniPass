Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-51
Nguồn tham chiếu: `.vibe/UNI-51/TEST.md`

# Chương 3 — Cài đặt: paging mạng lưới

## 3.1 Kiến trúc
`CatalogPageSupport` → `NetworkCatalogServiceImpl` → `NetworkController`; FE `networkService` + `NetworkCatalogView`.

## 3.2 API
`GET /routes|/stops|/afc-devices|/routes/{code}/variants/{dir}/stops` với `q`, `page`, `size`; data = `PageResponse`.

## 3.3 Client
Ô search từng tab; Table `pagination` server; Tra cứu exact riêng.

## 3.4 Kiểm thử
| Suite | Result |
|---|---|
| `CatalogPageSupportTest,NetworkCatalogPagingTest` | PASS |
| Vitest `tests/unit/network` + `tests/components/network` | PASS (16) |
| `node scripts/export-openapi.mjs` | wrote docs/api |

Kết đoạn: Search/page đã kiểm và export OpenAPI.
