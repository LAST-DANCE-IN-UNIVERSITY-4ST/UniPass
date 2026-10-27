# Session

- Jira: UNI-50
- Title: [Đo] Frontend — màn hình đọc danh mục mạng lưới (UNI-15)
- Opened: 2026-10-27T22:26:00+07:00
- Status: deliver
- Updated: 2026-10-27T22:48:30+07:00
- Asked by: Bảo (module Đo)
- Done when: FE STAFF gọi REST UNI-15 (routes / stops / afc-devices / variant-stops), demo được seed mạng trên UI; mọi Answer đầy; approve 1 → … → approve 4/5 theo orchestrator.

## Task

UniBot: implement FE cho UNI-15 — nối Next.js với API mạng lưới chỉ đọc để demo được seed tuyến/điểm/thiết bị.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27T22:26:00+07:00 | 1 | opened | UniBot auto. Gate mới UNI-50. UNI-15 đã `done` (backend + REST). |
| 2026-10-27T22:26:00+07:00 | 1 | awaiting-1 | SPECS.md DRAFT. Chờ Answer + `approve 1` |
| 2026-10-27T22:29:00+07:00 | 1 | answers partial | Điền Q1=c, Q2=a c, Q3=a, Q4=a, Q5=a, Q6=a. Thêm Q2b vì a+c xung đột. Chưa `approve 1` |
| 2026-10-27T22:31:00+07:00 | 1 | answers complete | Q2b=1. Mọi Answer đầy. Chờ `approve 1` / `đồng ý bước 1` |
| 2026-10-27T22:32:00+07:00 | 1 | approved | Người dùng: `approve 1` |
| 2026-10-27T22:32:00+07:00 | 2 | plan written | PLAN.md + TEST.md |
| 2026-10-27T22:32:00+07:00 | 2 | auto-advance | covered by approve 1 → step 3 implement |
| 2026-10-27T22:40:00+07:00 | 3 | implemented | FE networkService, NetworkCatalogView, GatePrepareForm, nav /network |
| 2026-10-27T22:40:00+07:00 | 3 | review | CHƯA CHẠY TEST — không CRITICAL tiền |
| 2026-10-27T22:40:00+07:00 | 3 | auto-advance | covered by approve 1 → step 4 verify |
| 2026-10-27T22:45:00+07:00 | 4 | tests | Vitest 22 PASS; overview UNI-50 3 chương |
| 2026-10-27T22:45:00+07:00 | 4 | awaiting-4 | Verdict KHỚP SPEC. Chờ `approve 4` |
| 2026-10-27T22:46:00+07:00 | 4 | scope delta | Q7=a: bổ sung getRoute/getStop + drawer trước approve 4; NetworkQuery HTTP → task sau |
| 2026-10-27T22:48:00+07:00 | 4 | tests | Vitest 27 PASS sau Q7 a. Verdict KHỚP SPEC. Chờ `approve 4` |
| 2026-10-27T22:48:30+07:00 | 4 | approved | Người dùng: `approve 4` |
| 2026-10-27T22:48:30+07:00 | 5 | deliver | DELIVERY.md + git add. Chờ commit rồi `approve 5` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Overview mạng (UNI-15) | `docs/overview/00-muc-luc.md`, `chuong-1/2/3 .../bao/uni-15-mang-luoi.md` | Có 3 chương; ch.3 ghi «Không có màn hình riêng trong UNI-15» |
| Overview UNI-50 | `docs/overview/` | Chưa có trang chức năng FE mạng |
| REST mạng | `docs/api/do.md`, OpenAPI Network | GET `/routes`, `/stops`, `/afc-devices`, variant stops — JWT |
| Spec backend | `.vibe/UNI-15/SPECS.md` Q-API | REST chỉ đọc; caller session STAFF; không public |
| Shell FE | `.vibe/UNI-44/SPECS.md`, `navConfig.ts`, `/gate` placeholder | STAFF có `/gate`; chưa mục «Mạng lưới» |
| Demo cổng | `docs/specs/architecture/02-cong-nghe-va-demo.md` §4 | Cổng chọn tuyến/điểm/chiều rồi quẹt — quẹt thuộc task sau |
| P0 | `docs/database/00-danh-gia-va-pham-vi.md` | Bảng mạng P0 đã seed ở UNI-15; task này chỉ UI đọc |

## References

| Name | Kind | URL / path | Asked user? | Decision |
|---|---|---|---|---|
| Next.js + Ant Design + Vitest | tool | orchestrator approved (frontend stack 2026-10-14) | no | already approved |
| Không thư viện npm mới | — | — | — | Chỉ stack đã duyệt trừ khi Answer khác |
