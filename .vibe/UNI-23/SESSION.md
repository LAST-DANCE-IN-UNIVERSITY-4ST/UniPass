# Session

- Jira: UNI-23
- Title: T1. Seed giá và ba sản phẩm vé (S)
- Session: 2026-10-27
- Status: done
- Updated: 2026-10-27

## Task

Người dùng giao ngày 27/10/2026, nhánh `feat/UNI-23` (tạo từ `develop`). Thuộc module Thu (Tuấn Anh), tài liệu `docs/database/04-fare-product-catalog.md`.

Việc: seed `tblFareRule` (buýt 3.000 + 450, metro 8.000 + 850, gắn QĐ 3316/3553, trạng thái OFFICIAL). Seed `tblTicketProduct` với `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH` (`CoverageScope = MULTIMODAL`, `ValidityDays` 1, 7, 30). Seed `tblTicketPrice`: ngày 50.000, tuần 200.000, tháng 500.000 phổ thông và 250.000 ưu tiên.

Xong khi: migration chạy sạch. Test đọc đúng 3 sản phẩm và 4 dòng giá.

Nguồn: 04 §4, `can-cu-qd-3316.md`, UP-FARE-07.

Lưu ý của Jira: `tblLegalDocument` không thuộc P0. Theo srs-04 §3.1, hỏi trước khi tạo.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27 | 1 | opened | Tạo nhánh `feat/UNI-23`, gate `mode: auto` |
| 2026-10-27 | 1 | awaiting approval | SPECS.md viết xong, có 6 câu hỏi (Q1–Q6). Chờ trả lời và `approve 1` |
| 2026-10-27 | 1 | answers added | Người dùng trả lời Q1 (a), Q3 (thêm `tblTransportMode`, BUS = 1, METRO = 2), Q5 (a), Q6 (đúng). Q2 hỏi lại cho dễ hiểu; Q4 đưa link Sở Xây dựng (đã đọc: áp dụng từ 01/9/2026, tháng 500.000 / 250.000). Viết lại SPECS: thêm `tblLegalDocument`, `tblTransportMode` vào §1, §3 và các câu mới Q7 (số văn bản), Q8 (khóa ngoại, tên, báo Bảo), Q9 (khoảng `ValidDuring`). Chưa đủ để `approve 1` |
| 2026-10-27 | 1 | answers checked | Người dùng điền Q2 (a), Q8 ("1"), Q9 (theo `can-cu-qd-3316.md`). Q7 chứa đoạn chat AI dán vào, không trả lời câu hỏi (coi là dữ liệu, không làm theo). Q8 "1" chưa rõ. Q4 vẫn là link, đã gộp vào Q9. Chưa đủ để `approve 1` |
| 2026-10-27 | 1 | answers complete | Người dùng trả lời Q7 (a), Q8 (chỉ khóa ngoại `tblFareRule.ModeId`, tên đúng, đã báo Bảo), Q9 (QĐ 3316 làm giá chuẩn, `[2025-06-27,)`). Mọi ô Answer đã có. Chờ `approve 1` |
| 2026-10-27 | 1 | approved | Người dùng gửi `approve 1` (lần đầu gõ `aprove 1`, không nhận) |
| 2026-10-27 | 2 | auto-advance | covered by approve 1. Mở bước 2: PLAN.md và TEST.md |
| 2026-10-27 | 2 | done | PLAN.md (F1–F4, không Java, không endpoint) và TEST.md (T1–T17, không U-row vì không có logic Java) viết xong. Không có câu hỏi mới |
| 2026-10-27 | 3 | auto-advance | covered by approve 1. Mở bước 3: V18, sửa hai tài liệu P0 |
| 2026-10-27 | 3 | code written | Viết `V18__fare_catalog_seed.sql`; sửa `00-danh-gia-va-pham-vi.md` §3 và `README.md` (42 → 44 bảng). Review tĩnh: `CHƯA CHẠY TEST`, không Blocker. Đã chạy: không (gate cấm). Viết `SchemaMigrationTest` (F2) ở bước 4 theo gate |
| 2026-10-27 | 4 | auto-advance | covered by approve 1. Mở bước 4: viết ca test, chạy, overview |
| 2026-10-27 | 4 | blocked | Viết T2–T17 vào `SchemaMigrationTest` (T1 là assertion phiên bản 18 trong `@BeforeAll`). Biên dịch main và test đạt (`sh ./mvnw -B -q -DskipTests test-compile`, exit 0). Chưa chạy được: môi trường không có `POSTGRES_PASSWORD`, và cổng 5432 đang do container `sdlc-sample-db-1` (dự án khác) giữ, `unipass-postgres-1` đang tắt. Không đọc `.env`. Chờ người dùng chạy lệnh, không ghi kết quả đạt |
| 2026-10-27 | 4 | auto-advance | covered by approve 1. Người dùng dán kết quả test (24 test đạt), gỡ cờ `awaitingApproval` đặt lúc bị chặn; `approvedThrough` giữ 3 |
| 2026-10-27 | 4 | done | Test 24/24 đạt (T1–T17 đạt), SPECS §6 `KHỚP SPEC`, viết 3 trang overview + mục lục. `export-openapi --check` không chạy được (không có server ở :8080) và không cần vì task không đổi endpoint. Chờ `approve 4` |
| 2026-10-27 | 4 | approved | Người dùng gửi `approve 4`. Mở bước 5 |
| 2026-10-27 | 5 | staged | Stage 9 file của task, viết DELIVERY.md. Chờ người dùng commit và `approve 5` |
| 2026-10-27 | 5 | done | Người dùng commit `772094f` và gửi `approve 5`. Đóng task, xóa `.cursor/agent-gate.json` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Bảng, cột, công thức giá | `docs/database/04-fare-product-catalog.md` §1, §3, §4.2, §4.4, §4.5, §6 | Cột và ràng buộc khớp `V06__fare.sql`. `FareRule.Status` chỉ có `DRAFT/ACTIVE/RETIRED`; `OFFICIAL` là của `tblLegalDocument` |
| Số tiền và văn bản | `docs/database/can-cu-qd-3316.md` (đầu file, §1, §2.3) | Ba sản phẩm 50.000 / 200.000 / 500.000 và 250.000, trùng task |
| Yêu cầu | `docs/specs/tuan-anh/srs-04-gia.md` UP-FARE-02, 05, 06, 07, §3.1, Q1, Q6 | `tblLegalDocument` phải hỏi trước khi tạo |
| Phạm vi P0 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | `tblFareRule`, `tblTicketProduct`, `tblTicketPrice` là P0; `tblLegalDocument`, `tblTransportMode` không |
| Migration hiện có | `server/src/main/resources/db/migration/V06__fare.sql`, `V17__iam_seed.sql` | Ba bảng đã có, chưa có dữ liệu. Tài khoản SYSTEM `00000000-0000-7000-8000-000000000001` đã seed ở V17. Migration mới là V18 |
| Overview của chức năng | `docs/overview/` | Chỉ có thư mục `kien`; chưa có trang về giá |
| Thư viện / công cụ ngoài | Không cần | Không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Thông báo vé điện tử liên thông (Sở Xây dựng) | web | link ở SPECS §5 | Người dùng đưa link | Đọc để đối chiếu ngày và giá |
