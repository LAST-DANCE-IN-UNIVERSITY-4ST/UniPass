Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-50
Nguồn tham chiếu: `.vibe/UNI-50/TEST.md`, `PLAN.md`

# Chương 3 — Cài đặt và kiểm thử: FE mạng lưới

## 3.1 Kiến trúc
`page.tsx` → `NetworkCatalogView` / `GatePrepareForm` → `networkService` → `apiClient` → Spring `/routes|/stops|/afc-devices|.../variants/OUT/stops`.

## 3.2 API (đã có UNI-15)
Không thêm endpoint. Client gọi JWT/session qua rewrite Next.

## 3.3 Client
- `frontend/src/app/(dashboard)/network/page.tsx`
- `frontend/src/app/(dashboard)/gate/page.tsx`
- `features/network/components/*`, `services/networkService.ts`, nav `/network`

## 3.4 Kết quả kiểm thử
| Id | Expected | Result |
|---|---|---|
| T1–T12 | Theo TEST.md | PASS |
| U1–U10 | Theo Unit behaviors | PASS |

Lệnh: `cd frontend && npm test -- tests/unit/network tests/components/network tests/unit/layout/navConfig.test.ts tests/components/layout/SidebarNavigation.test.tsx` (PASS sau Q7 a, 2026-10-27).

## 3.5 Giao diện kết quả
STAFF sidebar: «Mạng lưới»; trang danh mục 4 tab; cổng hiện form chọn seed và cảnh báo chưa quẹt.

Kết đoạn: FE demo được seed UNI-15; quẹt để task sau.
