# Session

- Jira: UNI-25
- Title: T3. Tra giá vé thời gian theo đối tượng (S, phụ thuộc T1)
- Session: 2026-10-27
- Status: done
- Updated: 2026-10-27

## Task

Người dùng giao ngày 27/10/2026, tạo nhánh `feat/UNI-25` từ `develop` (đã có UNI-23 và UNI-24). Thuộc module Thu (Tuấn Anh).

Việc: hàm tra giá theo (sản phẩm, `RiderClass`, ngày). `PRIORITY` chỉ dùng khi `Entitlement` (bản giả của Bảo) xác nhận khách còn hiệu lực.

Xong khi: vé tháng ưu tiên đúng 250.000, bằng 50% giá thường.

SRS: UP-FARE-05, UP-SALE-03. Phụ thuộc T1 (UNI-23, đã có dữ liệu giá).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27 | 1 | opened | Tạo nhánh `feat/UNI-25` từ `develop` (`e34207f`), gate `mode: auto` |
| 2026-10-27 | 1 | awaiting approval | SPECS.md viết xong, có 8 câu hỏi (Q1 đến Q8). Chờ trả lời và `approve 1` |
| 2026-10-27 | 1 | answered | Người dùng điền đủ 8 ô Answer (Q1 c, Q2 a, Q3 đồng ý, Q4 a, Q5 đồng ý, Q6 đồng ý, Q7 đồng ý, Q8 hợp lý) |
| 2026-10-27 | 1 | approved | Người dùng gửi `approve 1` |
| 2026-10-27 | 2 | auto-advance | covered by approve 1. Mở bước 2: PLAN.md và TEST.md |
| 2026-10-27 | 2 | done | PLAN.md (F1 đến F13, không endpoint, không migration) và TEST.md (T1 đến T18, U1 đến U7) viết xong. Không có câu hỏi mới. Ba quyết định thiết kế D1 đến D3 ghi ở PLAN §3 |
| 2026-10-27 | 3 | auto-advance | covered by approve 1. Mở bước 3: viết mã theo PLAN |
| 2026-10-27 | 3 | done | Viết F1 đến F12; biên dịch production đạt; review tĩnh vào SPECS §6, không Blocker, không CRITICAL mở. Không có file ngoài PLAN |
| 2026-10-27 | 4 | auto-advance | covered by approve 1. Mở bước 4: viết test, chờ người dùng chạy |
| 2026-10-27 | 4 | blocked | Viết `RiderClassSelectorTest` (U1 đến U7), `TicketPriceScenarioTest` (T1 đến T16, 17 test) và `TicketPriceDefaultEntitlementScenarioTest` (T17, 2 test). Biên dịch test đạt. Chưa chạy được vì không có `.env` trong môi trường UniBot. Chờ người dùng chạy `unipass test`; chưa ghi kết quả đạt |
| 2026-10-27 | 4 | tests passed | Người dùng chạy: ba lớp 30 test đạt, cả bộ 198 test đạt, 0 lỗi. Ghi kết quả vào TEST.md và SPECS §6 (`KHỚP SPEC`). `scripts/unipass.sh docs`: `export=ok`, `check=ok`, `docs/api` không đổi (không có endpoint), ứng dụng khởi động với bản `Entitlement` mặc định. Viết 3 trang overview và mục lục. Chờ `approve 4` |
| 2026-10-27 | 4 | decision | Người dùng bỏ D3 (ghi `passengerId` vào log để kiểm tra, bản demo), đồng ý D1 và D2, yêu cầu chạy `unipass-review` trước khi giao. Gỡ cờ `awaitingApproval` để sửa log |
| 2026-10-27 | 4 | review | Chạy `unipass-review`. Không Blocker, không Major, không CRITICAL mở. 4 phát hiện Minor, 5 đề xuất. Bỏ D3 (ghi `passengerId` vào log, người dùng quyết định). Thêm T19, T20; cần chạy lại test (34 test ba lớp, 202 test cả bộ). Kết luận tạm thời `KHÔNG KHỚP` vì hai ca mới và thay đổi log chưa có kết quả chạy |
| 2026-10-27 | 4 | tests passed again | Người dùng chạy lại sau review: ba lớp 34 test, cả bộ 202 test, 0 lỗi. T19 và T20 đạt, thay đổi log đã nằm trong lần chạy. Kết luận `KHỚP SPEC`. Cập nhật overview chương 3 (202 test, T19, T20). Chờ `approve 4` |
| 2026-10-27 | 4 | approved | Người dùng gửi `approve 4`. Mở bước 5 |
| 2026-10-27 | 5 | staged | Stage 20 file của UNI-25 (mã, test, overview, DELIVERY.md). Không stage: `.env.example`, `.mcp.json`, log `.vibe`. Chờ người dùng commit và `approve 5` |
| 2026-10-27 | 5 | extension | Người dùng yêu cầu stage cả thư mục `.vibe/UNI-25/` và sửa workflow để lần sau tự stage cả thư mục task. Gỡ cờ `awaitingApproval` tạm thời để stage; bật lại sau khi xong |
| 2026-10-27 | 5 | done | Người dùng commit (`53d2aae`) và gửi `approve 5`. Đóng task, xóa `.cursor/agent-gate.json` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu | `docs/specs/tuan-anh/srs-04-gia.md` UP-FARE-05; `srs-06-ban-ve.md` UP-SALE-02, UP-SALE-03, §4 | Giá vé tháng theo sản phẩm, đối tượng, khoảng ngày; vé tháng ưu tiên bằng 50% giá thường của chính sản phẩm |
| Quy tắc tra giá | `docs/database/06-ticket-sales.md` §6 mục 1; `04-fare-product-catalog.md` §4.4, §4.5 | Tra `tblTicketPrice` theo `(Product, RiderClass, ngày <@ ValidDuring)`. Có `PRIORITY` APPROVED còn hiệu lực và sản phẩm `AllowsPriorityPrice` thì dùng `PRIORITY`, ngược lại `STANDARD`. Snapshot vào dòng đơn |
| Đối tượng | `docs/database/03-passenger-identity-entitlement.md` §4.4, §4.5 | `EntitlementClass = PRIORITY` cho `PRIORITY_STUDENT`, `PRIORITY_IZ_WORKER`. `tblPassengerEntitlement`: `ApprovalStatus`, `ValidFrom`, `ValidTo` (NULL = vô thời hạn) |
| Giao diện | `docs/specs/architecture/03-giao-dien-module.md` dòng `Entitlement` và §3 | Bảo cung cấp, Tuấn Anh dùng. Tên hàm, tham số và lỗi chốt ở `PLAN.md` của task đầu tiên cần nó (là task này). Bên dùng viết bản giả trong test |
| Dữ liệu | `V06__fare.sql`, `V18__fare_catalog_seed.sql` | `MULTI_MONTH`: `STANDARD` 500.000 và `PRIORITY` 250.000, `[2025-06-27,)`. Vé ngày, tuần chỉ `STANDARD`. `AllowsPriorityPrice` chỉ true ở `MULTI_MONTH` |
| Mã hiện có | `server/src/main/java` | Có `FareRule`, `FareRuleRepository`, `FareServiceImpl` (UNI-24). Chưa có entity `TicketProduct`, `TicketPrice`, chưa có giao diện `Entitlement` |
| Overview của chức năng | `docs/overview/` | Có trang cho dữ liệu giá (UNI-23) và tính cước (UNI-24); chưa có trang cho tra giá vé thời gian |
| Thư viện / công cụ ngoài | Không cần | Không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |
