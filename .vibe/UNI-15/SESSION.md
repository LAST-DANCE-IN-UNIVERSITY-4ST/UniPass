# Session

- Jira: UNI-15
- Title: [Đo] Mạng lưới — seed tuyến/điểm ZoneCode + NetworkQuery
- Opened: 2026-10-26T21:50:00+07:00
- Status: done
- Updated: 2026-10-27T22:25:00+07:00
- Asked by: Bảo (module Đo)
- Done when: Seed 1 buýt + 1 metro + 8–12 điểm có ZoneCode; đọc được RING1; cự ly từ CumulativeDistanceM; có NetworkQuery cho Tuấn Anh/Kiên và task quẹt sau. Mọi Answer đầy; approve 1 → … → approve 4/5 theo orchestrator.

## Task

UniBot: seed mạng lưới 1 buýt 1 metro 8–12 điểm ZoneCode + NetworkQuery.

Phạm vi: entity/repo 6 bảng mạng P0; seed; API đọc danh mục; interface `NetworkQuery`. Không CRUD admin đầy đủ, xe/ca, GPS.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-26T21:50:00+07:00 | 1 | opened | UniBot auto. Gate mới cho UNI-15 (mạng lưới). Thư mục `.vibe/UNI-15/` trước đó trống / bị bỏ khi chuyển sang UNI-11 |
| 2026-10-26T21:52:00+07:00 | 1 | awaiting-1 | SPECS.md DRAFT. Overview chức năng chưa có. Chờ Answer + `approve 1` |
| 2026-10-26T21:56:00+07:00 | 1 | answers partial | Điền Q58, Q-SEED, Q-VAR, Q-NET04, Q-API, Q-DEV theo lời người dùng. Còn trống Q-SYS, Q-SEED2, Q-DEV2. Chưa `approve 1` |
| 2026-10-26T21:59:00+07:00 | 1 | answers complete | Điền Q-SYS, Q-SEED2, Q-DEV2. Mọi Answer đầy. Chờ `approve 1` / `đồng ý bước 1` |
| 2026-10-26T22:00:00+07:00 | 1 | approved | Người dùng: `approve 1` |
| 2026-10-26T22:00:00+07:00 | 2 | plan written | PLAN.md + TEST.md |
| 2026-10-26T22:00:00+07:00 | 2 | auto-advance | covered by approve 1 → step 3 implement |
| 2026-10-26T22:05:00+07:00 | 3 | implemented | Entity/repo/NetworkQuery/catalog REST/DataSeeder |
| 2026-10-26T22:05:00+07:00 | 3 | review | CHƯA CHẠY TEST — không CRITICAL tiền |
| 2026-10-26T22:05:00+07:00 | 3 | auto-advance | covered by approve 1 → step 4 verify |
| 2026-10-26T22:06:00+07:00 | 4 | tests | Unit + NetworkSeedIT PASS; overview + openapi export |
| 2026-10-26T22:10:00+07:00 | 4 | awaiting-4 | Verdict KHỚP SPEC. Chờ `approve 4` |
| 2026-10-26T22:12:00+07:00 | 4 | approved | Người dùng: `approve 4` |
| 2026-10-26T22:12:00+07:00 | 5 | deliver | Stage + DELIVERY.md |
| 2026-10-26T22:13:00+07:00 | 5 | awaiting-5 | Đã stage. Chờ người dùng commit rồi `approve 5` |
| 2026-10-27T22:25:00+07:00 | 5 | done | Người dùng: `approve 5`. Task đóng. |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Overview chức năng mạng | `docs/overview/00-muc-luc.md`, `docs/overview/README.md`, `docs/overview/template.md` | Mục lục trống — chưa có trang overview cho mạng lưới |
| Bảng / quy tắc mạng | `docs/database/02-organization-network.md` (slim 26/10), `V03__network.sql` | 6 bảng P0; `Route.OrganizationId`; ZoneCode RING1/OUTSIDE; ModeId 1=BUS 2=METRO |
| SRS mạng | `docs/specs/bao/srs-02-mang-luoi.md` v0.2 | UP-NET-01..07; Q12 = 5 tổ chức |
| Module Đo + giao diện | `docs/specs/bao/00-module-do.md`, `docs/specs/architecture/03-giao-dien-module.md` | NetworkQuery: cự ly tích lũy, ZoneCode, OrganizationId |
| P0 + seed demo | `docs/database/00-danh-gia-va-pham-vi.md` §3–§5 | 1 bus + 1 metro + 8–12 điểm ZoneCode; metro 8.595 / 18.625 |
| Cự ly metro khóa | `docs/database/04-fare-product-catalog.md` §1; `docs/overview/template.md` | Ga 1→2 = 0,7 km (700 m); ga 1→12 = 12,5 km (12.500 m) — số km khóa cho giá, không phải bảng seed đầy đủ |
| Năm tổ chức + mã code | `docs/specs/kien/srs-01-dang-nhap.md` §3.3, Q12, Q58 | Tên loại tổ chức có; OrganizationCode/Name và task seed còn trống (Q58) |
| SYSTEM CreatedBy | `docs/database/01-iam-rbac.md` §3 | UUID cố định SYSTEM; Flyway chưa INSERT user/org |
| Code hiện tại | `DataSeeder.java`, entity dưới `vn.unipass` | Seeder rỗng; chưa entity Organization/Route/Stop/… |
| Demo cổng | `docs/specs/architecture/02-cong-nghe-va-demo.md` | Cần tuyến, điểm, thiết bị cổng đăng ký |

## References

| Name | Kind | URL / path | Asked user? | Decision |
|---|---|---|---|---|
| Spring Boot 3.4 layered | tool | orchestrator approved list | no | already approved — framework của task |
| Không thư viện mới | — | — | — | Chỉ stack đã duyệt |
