Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-15
Nguồn tham chiếu: `.vibe/UNI-15/SPECS.md`, `docs/database/02-organization-network.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế: Mạng lưới

## 2.1 Yêu cầu chức năng
- Seed 5 tổ chức (FMC, SOXD, STC, TRANSERCO, METRO_HN), 2 tuyến (`BUS_01`, `METRO_2A`), 18 điểm, 4 thiết bị AFC (srs-02 UP-NET-01, UP-NET-07; Answer Q58, Q-SEED2, Q-DEV2).
- Đọc `ZoneCode` RING1/OUTSIDE (UP-NET-02).
- `NetworkQuery`: cự ly = \|cum↓ − cum↑\|; `organizationIdOfRoute`; `zoneCode` (UP-NET-03, UP-NET-05).
- REST GET danh mục tuyến / điểm / variant-stops / thiết bị (Answer Q-API).

## 2.2 Ngoài phạm vi
Đổi lộ trình (UP-NET-04), CRUD admin, xe/ca, GPS, chiều IN, token thiết bị (UP-IAM-07).

## 2.3 Luồng
Khởi động ứng dụng → đảm bảo SYSTEM → seed org/route/stop/device nếu thiếu → client đã đăng nhập gọi REST hoặc service nội bộ gọi `NetworkQuery`.

## 2.4 Thiết kế dữ liệu
Bảng P0: `tblOrganization`, `tblRoute` (+`OrganizationId`), `tblRouteVariant`, `tblStop`, `tblRouteVariantStop`, `tblAfcDevice` (02 §4). Metro cum khóa: ga1→2 = 700 m, ga1→12 = 12.500 m (04 §1).
