# Session

- Jira: UNI-51
- Title: [Đo] Tìm kiếm debounce + phân trang danh mục mạng (FE/BE)
- Opened: 2026-10-27T22:56:00+07:00
- Status: deliver
- Updated: 2026-10-27T23:07:00+07:00
- Asked by: Bảo (module Đo)
- Done when: Ô tìm trên từng list mạng debounce ~300ms gọi GET có `q` + phân trang; đổi page/perPage gọi lại API; mọi Answer đầy; approve 1→…→4/5.

## Task

UniBot: tìm kiếm (debounce 300ms) + phân trang cho list mạng lưới. Query khác nhau theo loại list; UI có page và perPage.

Ghi chú: UNI-50 vẫn `awaiting-5` khi mở task này; gate chuyển sang UNI-51 theo yêu cầu người dùng.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27T22:56:00+07:00 | 1 | opened | UniBot auto. Gate từ UNI-50 → UNI-51 |
| 2026-10-27T22:56:00+07:00 | 1 | awaiting-1 | SPECS DRAFT. BE UNI-15 list chưa có q/page. Chờ Answer + `approve 1` |
| 2026-10-27T22:58:00+07:00 | 1 | answers partial | Q1=a Q2=c Q3=đồng ý Q4=debounce chỉ khi nhập Q5=a Q6=a. Còn Q5b (max size). |
| 2026-10-27T22:59:00+07:00 | 1 | answers complete | Q5b=50 Q7=a |
| 2026-10-27T22:59:00+07:00 | 1 | approved | Người dùng: `approve 1` |
| 2026-10-27T23:00:00+07:00 | 2 | plan written | PLAN.md + TEST.md |
| 2026-10-27T23:00:00+07:00 | 2 | auto-advance | covered by approve 1 → step 3 |
| 2026-10-27T23:10:00+07:00 | 3 | implemented | CatalogPageSupport + paged REST + FE debounce/pagination |
| 2026-10-27T23:10:00+07:00 | 3 | review | CHƯA CHẠY TEST — không CRITICAL tiền |
| 2026-10-27T23:10:00+07:00 | 3 | auto-advance | covered by approve 1 → step 4 verify |
| 2026-10-27T23:12:00+07:00 | 4 | tests | Java + Vitest PASS; openapi export; overview UNI-51 |
| 2026-10-27T23:12:00+07:00 | 4 | awaiting-4 | Verdict KHỚP SPEC. Chờ `approve 4` |
| 2026-10-27T23:07:00+07:00 | 4 | approved | Người dùng: `approve 4` |
| 2026-10-27T23:07:00+07:00 | 5 | deliver | DELIVERY.md + git add. Chờ commit rồi `approve 5` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| REST mạng hiện tại | `NetworkController.java`, `docs/api/do.md` | 6 GET; list trả `List<>` đầy đủ, **không** `q` / page / size |
| Envelope phân trang sẵn có | `PageResponse.java` | `page`, `size`, `totalElements`, `totalPages`, `items` — chưa dùng ở network |
| FE UNI-50 | `NetworkCatalogView`, `networkService` | Load full list một lần; Ant Table pagination client-side cho stops |
| Overview FE mạng | `docs/overview/.../uni-50-mang-luoi-fe.md` | Đã có; UNI-51 sẽ cập nhật / trang mới theo PLAN |

## References

| Name | Kind | Path | Asked? | Decision |
|---|---|---|---|---|
| Spring Boot + Next.js stack | tool | orchestrator approved | no | already approved |
| PageResponse | code | `vn.unipass.dto.response.PageResponse` | — | tái dùng nếu Answer đồng ý |
