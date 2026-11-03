Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: `.vibe/UNI-59/SPECS.md`, `docs/database/02-organization-network.md`, `docs/specs/bao/srs-02-mang-luoi.md`, hợp đồng UNI-58

# Chương 1 — Cơ sở: Mạng lưới và dữ liệu seed (UNI-59)

Người đọc thấy vì sao module Đo phải có danh mục tuyến/điểm có `ZoneCode` và `NetworkQuery` thật trước khi gắn tap/ride và hold cước Thu.

## 1.1 Khảo sát

UP-NET-01..07 yêu cầu lưu mạng P0 và seed demo; UNI-58 đã khóa chữ ký `NetworkQuery` (SeqNo + `zoneCode` + `operatorOrganizationId`) và đưa `tblRouteOperator` vào P0. Migration `V03` chưa có `tblRouteOperator`; production trước UNI-59 chỉ có `NotConnectedNetworkQuery`.

## 1.2 Mô tả bài toán

Cần migration `tblRouteOperator`, seed 1 buýt + 1 metro + 8 điểm theo Answer Q4 (OUTSIDE cho bài 6 km; RING1 chỉ sau terminal), bean `NetworkQueryImpl`, và GET list read-only cho cổng demo (Q3 b). Không CRUD HTTP (Q1 a).

## 1.3 Tính cấp thiết

Thu giữ cọc theo `distanceToTerminalMetres` (15.000 m → hold 9.750) và cự ly xuống 6.000 m. Seed sai ZoneCode hoặc abs seq ngược sẽ phá bài buýt và miễn RING1.

## 1.4 Công nghệ

Spring Boot 3.4, Flyway `V19__route_operator.sql`, JPA entity/repository mạng, `ApplicationRunner` seed khi `SEED_NETWORK_DEMO=true`.

**Kết đoạn.** UNI-59 là nền mạng đọc được: seed cố định + query + list, không màn quản trị.
