# Spec: UNI-50 — [Đo] Frontend đọc danh mục mạng lưới (UNI-15)

Status: `APPROVED` (2026-10-27, `approve 1`)
Database: `docs/database/02-organization-network.md` (chỉ đọc qua REST đã có); P0: UI không thêm bảng
SRS: `docs/specs/bao/srs-02-mang-luoi.md` (UP-NET đọc danh mục); giao diện HTTP: `docs/api/do.md`
Overview chức năng FE: chưa có trang riêng — sẽ viết ở bước 4 (`docs/overview/` theo PLAN)
Nguồn API: `.vibe/UNI-15/SPECS.md` §1 mục 12 (Answer Q-API), overview UNI-15 chương 3

## 1. Behavior

Chỉ câu đã có nguồn. Chỗ docs / task im lặng → mục 4 Questions.

1. Backend UNI-15 đã cung cấp REST chỉ đọc danh mục mạng (tuyến, điểm, điểm trên biến thể, thiết bị AFC), yêu cầu phiên đăng nhập STAFF; không public không auth (`.vibe/UNI-15/SPECS.md` §1 mục 12 Answer Q-API; `docs/api/do.md`).
2. Next.js chỉ **hiển thị** số / trường API trả về; không tính cước, không tự suy cự ly từ GPS / công thức khác (`docs/specs/architecture/02-cong-nghe-va-demo.md` §2; `AGENTS.md` / rule frontend: UI không tính giá).
3. App shell STAFF / PASSENGER đã có từ UNI-44; trang `/gate` hiện là `PagePlaceholder` (`.vibe/UNI-44/SPECS.md` §1.4; `frontend/src/app/(dashboard)/gate/page.tsx`).
4. Mọi chuỗi UI qua i18n `vi` / `en`, mặc định `vi`, có `fallback` (`.cursor/rules/unipass-frontend-i18n.mdc`).
5. Màu / layout theo design system hiện có; không hex tự do ngoài token (skill `unipass-design-system`).
6. Phạm vi màn hình cụ thể (route URL, tab nội dung, gắn vào nav hay vào `/gate`) — **Answer Q1, Q2**.
7. Ai được mở màn hình — **Answer Q3** (UNI-15 khóa caller REST là STAFF; FE phải khớp hoặc hỏi lệch).
8. Lỗi mạng / 401 / 404 khi gọi catalog — cách hiện trên UI — **Answer Q4**.
9. Quẹt thẻ, camera, token thiết bị (UP-IAM-07), CRUD mạng, UP-NET-04 — **không** thuộc UNI-50 trừ khi Answer mở rộng (`.vibe/UNI-15/SPECS.md` §2; `02-cong-nghe-va-demo.md` §4 bước quẹt là task cổng sau).

## 2. Out of scope

- Sửa / thêm endpoint Spring Boot mạng (đã xong UNI-15), trừ lỗi FE phát hiện bắt buộc hỏi lại.
- CRUD admin mạng, đổi lộ trình (UP-NET-04).
- Quẹt lên/xuống, hold/release, camera QR, đăng nhập bằng token thiết bị.
- Màn hình hành khách dùng catalog mạng (UNI-15 Q-API: không gắn REST catalog hành khách) — trừ Answer Q3 khác.
- Thư viện npm ngoài stack đã duyệt.

## 3. Data

| Nguồn | Đọc / ghi | Ghi chú |
|---|---|---|
| `GET {API_BASE}/routes` | Đọc (FE) | `docs/api/do.md` |
| `GET {API_BASE}/routes/{routeCode}` | Đọc | Tuỳ Answer Q1 |
| `GET {API_BASE}/routes/{routeCode}/variants/{direction}/stops` | Đọc | Cum + SeqNo; Answer Q1 |
| `GET {API_BASE}/stops`, `/stops/{code}` | Đọc | `zoneCode` RING1/OUTSIDE |
| `GET {API_BASE}/afc-devices` | Đọc | Seed GATE-*/BUS-VAL-* |
| `useAuthStore` / cookie session | Đọc | Cùng `apiClient` UNI-14 |
| Bảng DB trực tiếp | — | Không; chỉ qua REST |

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | UNI-15 overview ch.3 «không màn hình»; `02-cong-nghe-va-demo.md` §4; `navConfig.ts` (STAFF: có `/gate`, chưa mục mạng) | Demo FE UNI-15 gồm gì? **(a)** Một trang STAFF mới (vd `/network`) xem danh sách tuyến + điểm + thiết bị từ API; **(b)** Thay placeholder `/gate` bằng form chọn tuyến / điểm / thiết bị (seed) để chuẩn bị demo cổng — **chưa** quẹt; **(c)** Cả (a) và (b). Chọn một. | c |
| Q2 | Q1; UNI-44 Q1 danh sách nav STAFF đã khóa | Nếu có trang danh mục (Q1 a hoặc c): **(a)** Thêm mục nav STAFF mới (nhãn đề xuất «Mạng lưới», href `/network`); **(b)** Không thêm nav — chỉ vào từ `/dashboard` hoặc link nội bộ; **(c)** Gộp nội dung danh mục vào `/gate` (một trang, nhiều tab). Chọn một. (Nếu Q1 = chỉ b thì Q2 có thể trả «không áp dụng / theo b».) | a (chốt qua Q2b = 1; không gộp danh mục vào `/gate`) |
| Q3 | UNI-15 Answer Q-API (REST = STAFF đã đăng nhập); UNI-44 phân STAFF/PASSENGER | Ai được mở màn hình này? **(a)** Mọi `UserType = STAFF` đã đăng nhập (khớp Q-API); **(b)** Chỉ một số role (ghi rõ: SYS_ADMIN / ORG_ADMIN / …). PASSENGER bị chặn theo shell hiện có? | a (mọi STAFF; PASSENGER bị chặn theo shell UNI-44) |
| Q4 | `apiClient.ts` (`ApiError`); UNI-14 lỗi mạng/i18n | Khi API lỗi: **(a)** Hiện message envelope / `ApiError` qua `message` Ant Design + i18n cho mất mạng (status 0), giống auth; **(b)** Cách khác (mô tả). 401 đã có sẵn: session hết → login? Giữ hành vi `apiClient` hiện tại? | a |
| Q5 | `docs/api/do.md` variant stops; khóa cum 700 / 12500 (04 §1, UNI-15) | Trên UI có cần **bảng điểm theo tuyến** (gọi `.../variants/OUT/stops`, hiện `seqNo`, `cumulativeDistanceM`, `zoneCode`) để demo cự ly ga1→2 / ga1→12 bằng số API, **không** tự trừ trên FE? **(a)** Có — chọn một tuyến rồi hiện bảng điểm OUT; **(b)** Không — chỉ list routes/stops/devices phẳng. | a |
| Q6 | skill frontend Vitest; UNI-14 chỉ Vitest | Kiểm thử bước 4: **(a)** Chỉ Vitest (fake `fetch`, không cần backend chạy); **(b)** Thêm Playwright e2e với backend. Đề xuất (a). | a |
| Q2b | Q2 «a c»; Q1 = c | Q2 chọn cả **a** và **c**. Chốt một: **(1)** Nav «Mạng lưới» → `/network` (danh mục + bảng điểm); `/gate` chỉ form chọn tuyến/điểm/thiết bị (Q1b), **không** nhân đôi bảng danh mục. **(2)** Không có `/network` riêng — mọi thứ (danh mục + chọn cổng) nằm trong `/gate` nhiều tab; nav chỉ giữ «Cổng soát vé». **(3)** Có `/network` trong nav **và** `/gate` cũng có tab danh mục trùng. Chọn 1 / 2 / 3. | 1 |
| Q7 | `NetworkController` 6 GET; FE trước đó chỉ 4 list | Đủ REST UNI-15 trên demo? **(a)** Bổ sung FE `GET /routes/{code}` + `GET /stops/{code}` (click hàng → chi tiết, hiện 404). **(b)** Chỉ list đủ. **(c)** a + màn cự ly 2 điểm (cần BE `NetworkQuery`). | a — chi tiết route/stop trên FE; API còn thiếu (`NetworkQuery` HTTP, …) làm task sau |

## 5. References

| Item | Kind | Source | Decision |
|---|---|---|---|
| Next.js App Router + Ant Design + Zustand + Tailwind | tool | orchestrator / frontend stack 2026-10-14 | Giữ — không thêm thư viện trừ khi Q duyệt |
| Vitest | tool | Next.js testing guide (đã duyệt) | Theo Answer Q6 |
| Overview FE mạng | docs | chưa có | Viết 3 trang ở bước 4 sau test pass |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC` (bước 4 — mọi Result PASS)

| Behavior / yêu cầu | Code | Test | Kết quả |
|---|---|---|---|
| REST chỉ đọc + STAFF (Q1/Q3) | `networkService.ts`, `/network` `/gate` | T1–T4, T9–T10, U1–U3, U7 | PASS |
| Không tính cự ly trên FE (Q5) | `NetworkCatalogView` hiện cum API | T5, U4 | PASS |
| Nav `/network` (Q2/Q2b) | `navConfig.ts` | T1, U7 | PASS |
| Gate chỉ chọn seed, không quẹt (Q1b) | `GatePrepareForm` | T8 | PASS |
| Lỗi mạng / message (Q4) | `networkErrorMessage` | T6–T7, U5–U6 | PASS |
| Chi tiết `GET /routes/{code}` + `/stops/{code}` (Q7 a) | `getRoute`/`getStop` + Drawer | T11–T12, U8–U10 | PASS |
| i18n + design tokens | dictionaries | check-i18n / check-design-tokens | OK |

Review bước 4 (sau Q7 a): 6 REST catalog UNI-15 đã có UI. `NetworkQuery` HTTP → task sau. Verdict: `KHỚP SPEC`.
