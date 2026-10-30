# Session

- Jira: UNI-30
- Title: T8. Đơn vé, thanh toán, phát hành vé (L, phụ thuộc T3, T4, T7)
- Session: 2026-10-29
- Status: done
- Updated: 2026-10-30

## Task

Người dùng giao ngày 29/10/2026 (UniBot), nhánh `feat/UNI-30`. Thuộc module Thu (Tuấn Anh).

Việc: API tạo đơn, dòng đơn (giá chốt lúc đặt), thanh toán, rồi phát N vé cho dòng số lượng N. Đơn chuyển `PAID` rồi `ISSUED`. `PassengerTicketId` sinh trước khi ghi DB. Hoàn tiền là thanh toán mới.

Xong khi: mua vé tháng ưu tiên ra đúng 250.000. Đổi bảng giá sau thì đơn cũ không đổi.

SRS: UP-SALE-01, 02, 03, 05. **Chặn bởi câu hỏi A3 (cách thanh toán trong demo)**: không tìm thấy "A3" trong repo; hỏi người dùng ở SPECS Q1.

Phụ thuộc: T3 (UNI-25, giá vé thời gian theo đối tượng), T4 (UNI-26, sổ cái và ví), T7 (UNI-29, khóa chống gửi trùng) đã có mã.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-29 | 1 | opened | Gate `mode: auto`, thay file cổng của UNI-29 (UNI-29 còn dòng `done` của `SESSION.md` chưa commit; xem tin báo cuối UNI-29) |
| 2026-10-29 | 1 | awaiting approval | `SPECS.md` viết xong, có 10 câu hỏi (Q1 đến Q10). Q1 là câu "A3" của ticket. Chờ trả lời và `approve 1` |
| 2026-10-30 | 1 | answers | Q1 a (chỉ `WALLET`), Q2 chấp nhận, Q3 a, Q4 chấp nhận cả hai, Q5 hỏi lại, rồi đồng ý đề xuất (1 vé mỗi dòng, 3 dòng mỗi đơn), Q6 a và `TicketNo` dạng `TK-YYYYMM-#######`, Q7 a, Q8 chấp nhận, Q9 a, Q10 a |
| 2026-10-30 | 1 | approved | `approve 1` |
| 2026-10-30 | 2 | auto-advance | covered by approve 1 |
| 2026-10-30 | 2 | plan written | `PLAN.md` (F1 đến F13, D1 đến D13) và `TEST.md` (T1 đến T19, U1 đến U7). Không có câu hỏi mới. D3 (dòng sổ gắn `TicketOrderId`), D4 (khóa dòng đơn), D7 (UUID v4) cần bạn xem ở `approve 4`. Một ca tôi tự bịa (sản phẩm bị tắt sau khi đặt) đã bỏ khỏi `TEST.md` |
| 2026-10-30 | 3 | auto-advance | covered by approve 1 |
| 2026-10-30 | 3 | implemented | F1 đến F11 (V19, 4 enum, 3 entity mới và 3 entity sửa, 4 repository, 2 calculator, 8 DTO, service và impl, controller, cấu hình OpenAPI, 4 mã lỗi, 2 thông điệp), review tĩnh xong, `SPECS.md` mục 6 điền. Chưa biên dịch, chưa chạy test. Không có CRITICAL mới |
| 2026-10-30 | 4 | auto-advance | covered by approve 1 |
| 2026-10-30 | 4 | tests | 46 test mới (21 HTTP, 4 dịch vụ, 21 unit) đạt sau khi sửa lỗi của chính test (tên cột `riderclassapplied` gõ sai, `smallint` trả `Integer`; bộ khôi phục bảng giá xóa dòng giá đã được đơn tham chiếu, đổi sang tắt bằng khoảng rỗng). `docs/api` sinh lại, `check=ok`, thêm hai endpoint |
| 2026-10-30 | 4 | new question | Cả bộ: 1 ca lỗi. `SchemaMigrationTest` khẳng định phiên bản migration mới nhất là `18` (file ngoài `PLAN.md`), nay là `19` vì V19 (Q6 a). Sửa nó là đổi một giá trị Expected và đụng file ngoài kế hoạch, nên dừng hỏi. `awaitingApproval: true` |
| 2026-10-30 | 4 | answer | Người dùng đồng ý (a) và tự sửa `SchemaMigrationTest` (18 thành 19). Ghi vào `PLAN.md` mục 4 là file ngoài danh sách |
| 2026-10-30 | 4 | tests | Cả bộ 417 test, 0 lỗi. `TEST.md` T1 đến T19 và U1 đến U7 đạt; `SPECS.md` mục 6 `KHỚP SPEC` |
| 2026-10-30 | 4 | docs | Ba trang overview `uni-30-don-ve-thanh-toan.md` và dòng trong `00-muc-luc.md`. `sync-claude-rules --check` và `diff` skills sạch |
| 2026-10-30 | 4 | awaiting approval | Chờ `approve 4` |
| 2026-10-30 | 4 | approved | `approve 4` |
| 2026-10-30 | 5 | delivered | `DELIVERY.md` đã viết; commit `54d0dba` do người vận hành tạo. Chờ `approve 5` |
| 2026-10-30 | 5 | approved | `approve 5`. Task done |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu | `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-01, 02, 03, 05, §3.2, §5 | Lưu đơn, dòng đơn, vé, thanh toán; giá chốt lúc đặt; giá ưu tiên bằng 50% giá thường; gửi lại cùng khóa không tạo thêm đơn và không trừ tiền lần hai; một dòng số lượng N phát N vé; hoàn tiền là thanh toán mới |
| Thiết kế bảng | `docs/database/06-ticket-sales.md` §3, §4.2 đến §4.5, §5, §6 | Máy trạng thái đơn, cột dòng đơn và vé, `PassengerTicketId` sinh ở app trước khi ghi DB trong cùng transaction với `PAID` → `ISSUED`, bảng ghi sổ cái theo `Purpose` và `Method` |
| Migration | `V08__sales.sql`, `V06__fare.sql`, `V18__fare_catalog_seed.sql` | Cột `tblTicketOrder.IdempotencyKey` (duy nhất, 80), `tblPayment.Direction char(2)`, ba sản phẩm `MULTI_DAY`, `MULTI_WEEK`, `MULTI_MONTH` đều `TIME_PASS`, đa phương thức, `ON_FIRST_USE`, `PRORATA_DTI`, `RequiresIdentifiedHolder = true` |
| Demo | `docs/specs/architecture/02-cong-nghe-va-demo.md` §3, §4, §6 | Ba vé: 50.000, 200.000, 500.000 phổ thông và 250.000 ưu tiên; "chọn vé tháng và thanh toán, vé chưa chạy hạn"; không làm vé lượt |
| Phạm vi | `docs/database/00-danh-gia-va-pham-vi.md`, `docs/report/00-phan-cong.md` | Mua vé tháng ưu tiên đúng 250.000; đơn vé, thanh toán, `TicketLifecycle` chưa làm |
| Mã nền | `TicketPriceService` (UNI-25), `IdempotencyService` (UNI-29), `LedgerService`, `AccountOwnership`, `EntitlementService` | Giá và loại giá có sẵn; khóa chống trùng có sẵn (loại `TICKET_ORDER`, `PAYMENT`, khóa client ≤ 70 ký tự); chưa có entity cho đơn, dòng đơn, vé; `EntitlementService` chưa có bản thật (mặc định từ chối ưu tiên) |
| Câu A3 | `grep` toàn `docs/`, `.vibe/`, `CLAUDE.md` | Không có |
