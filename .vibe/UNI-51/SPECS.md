# Spec: UNI-51 — [Đo] Tìm kiếm debounce + phân trang danh mục mạng

Status: `APPROVED` (2026-10-27, `approve 1`)
Database: `docs/database/02-organization-network.md` (chỉ đọc); P0: không thêm bảng
SRS / API gốc: `.vibe/UNI-15/SPECS.md`, `docs/api/do.md`; FE nền: `.vibe/UNI-50/SPECS.md`
Overview: sẽ viết/ cập nhật ở bước 4 theo PLAN

## 1. Behavior

Chỉ câu đã có nguồn. Im lặng → mục 4.

1. UNI-15/UNI-50: REST list mạng trả **toàn bộ** `List` — không query tìm, không phân trang server (`NetworkController`; `docs/api/do.md`).
2. Đã có kiểu `PageResponse<T>` với `page`, `size`, `totalElements`, `totalPages`, `items` (`PageResponse.java`) — **chưa** gắn network.
3. Người dùng yêu cầu (task text): gõ ô tìm → **debounce ~300 ms** → gọi GET phân trang; query theo loại list (điểm / tuyến / … gọi API list tương ứng); UI có **page** và **perPage**; đổi trang cũng gọi API lại.
4. FE không tính cước / cự ly (`02-cong-nghe-va-demo.md` §2).
5. STAFF đã đăng nhập mới gọi catalog (UNI-15 Q-API; UNI-50 Q3 a) — trừ Answer lệch.
6. Phạm vi list nào được search+page, tên tham số, có sửa BE hay chỉ FE lọc giả — **Answer Q1–Q6**.

## 2. Out of scope

- CRUD mạng, UP-NET-04, quẹt / `NetworkQuery` HTTP (UNI-50 Q7: task sau).
- Thư viện debounce npm mới trừ khi Answer duyệt (có thể `setTimeout` thuần).
- Đổi auth / shell ngoài nav đã có.

## 3. Data

| Nguồn | Đọc / ghi | Ghi chú |
|---|---|---|
| `tblRoute` / `tblStop` / `tblAfcDevice` / variant stops | Đọc (BE nếu mở rộng) | Qua repository; không thêm cột |
| REST list hiện tại | Đọc | Cần mở rộng theo Answer |
| FE `/network` (UNI-50) | Sửa UI | Ô search + phân trang server |

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `NetworkController` list không có `q`/`page`; `PageResponse.java` | Backend **bắt buộc** mở rộng list (trả `PageResponse`, nhận `q`/`page`/`size`) trong UNI-51, hay FE chỉ lọc/cắt trang trên full list đã tải (không đổi BE)? Đề xuất: **mở BE** — khớp «gọi API khi gõ / đổi trang». Chọn: **(a)** BE+FE; **(b)** chỉ FE client-side. | a |
| Q2 | Task text «điểm hoặc tuyến»; tabs UNI-50: routes / stops / devices / variant | List nào có search + phân trang server? **(a)** Chỉ `GET /routes` và `GET /stops`; **(b)** Thêm `GET /afc-devices`; **(c)** Cả bốn (kể cả variant stops — khi đã chọn tuyến). Chọn một. | c |
| Q3 | Task «query truyền lên là điểm hoặc tuyến»; `PageResponse` dùng `size` | Tên query param: đề xuất `q` (chuỗi tìm), `page` (1-based), `size` (= perPage trên UI). Tìm trên: route → `routeCode` / `routeName` (contains, không phân biệt hoa thường); stop → `stopCode` / `stopName`; device (nếu có) → `deviceSerial`. Đồng ý hay sửa tên / field? | đồng ý |
| Q4 | Debounce «tầm 300ms» | Debounce cố định **300 ms**; đổi `q` reset về `page = 1`; đổi `size` cũng reset `page = 1`. Đồng ý? | Debounce **chỉ khi nhập** (tránh gọi API liên tục quá tải server). **Ấn chuyển trang hoặc đổi perPage thì không debounce** — gọi API ngay. (Đổi `q` / `size` → reset `page = 1` vẫn áp dụng trừ khi nói khác.) |
| Q5 | `size` mặc định; seed ~18 stops | Mặc định `size` / perPage trên UI: **(a)** 10; **(b)** 12 (khớp Table stops UNI-50); **(c)** số khác (ghi rõ). Tối đa `size` bao nhiêu (đề xuất 50)? | a (mặc định 10) |
| Q6 | `GET /routes/{code}` và lookup Drawer UNI-50 | Ô «Tra cứu» exact-code + Drawer UNI-50: **(a)** Giữ riêng (exact GET by code); search list là ô khác (debounce + page); **(b)** Gộp một ô — gõ debounce search list, không còn tra cứu exact riêng. Đề xuất (a). | a |
| Q5b | Q5; `PageResponse.size` | Tối đa `size` / perPage server chấp nhận? Đề xuất **50** (lớn hơn → 400). Chọn số hoặc «đồng ý 50». | 50 |
| Q7 | Q2 = c; variant stops | Tab «Điểm theo tuyến»: `q` match **(a)** `stopCode` + `stopName`; **(b)** thêm `seqNo`; **(c)** khác. | a |

## 5. References

| Item | Kind | Source | Decision |
|---|---|---|---|
| Next.js + Ant Design + Spring Boot | tool | orchestrator | Giữ |
| Debounce | — | `setTimeout` / hook nội bộ | Chờ Q; không npm mới trừ duyệt |
| `PageResponse` | code | đã có trong server | Tái dùng nếu Q1 = a |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC` (bước 4 — mọi Result PASS)

| Behavior / yêu cầu | Code | Test | Kết quả |
|---|---|---|---|
| BE PageResponse + q/page/size (Q1–Q3, Q5b) | `NetworkController`, `CatalogPageSupport` | T1–T7, U1–U6 | PASS |
| Debounce chỉ khi gõ (Q4) | `useDebouncedValue` + catalog | T9–T10, U7 | PASS |
| 4 list (Q2 c, Q7 a) | service list* | T2–T5 | PASS |
| Tra cứu exact giữ riêng (Q6 a) | Drawer | T11 | PASS |
| OpenAPI | `docs/api/` | export | OK |

Review bước 4: không Blocker/Major. Verdict: `KHỚP SPEC`.
