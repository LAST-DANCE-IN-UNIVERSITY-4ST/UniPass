# Session

- Jira: UNI-29
- Title: T7. Khóa chống gửi trùng (idempotency) (S–M)
- Session: 2026-10-29
- Status: done
- Updated: 2026-10-29

## Task

Người dùng giao ngày 29/10/2026 (UniBot), nhánh `feat/UNI-29`. Thuộc module Thu (Tuấn Anh).

Việc: service lưu và đọc `tblIdempotencyKey`. Cùng khóa thì trả lại kết quả lần đầu. Dùng chung cho tạo đơn và thanh toán.

Xong khi: gọi thanh toán hai lần cùng khóa chỉ trừ tiền một lần.

SRS: UP-SALE-05, UP-PLT-01.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-29 | 1 | opened | Gate `mode: auto`. Bảng `tblIdempotencyKey` đã có ở `V12__ai_idempotency.sql`; chưa có entity, repository hay service |
| 2026-10-29 | 1 | awaiting approval | `SPECS.md` viết xong, có 9 câu hỏi (Q1 đến Q9). Chờ trả lời và `approve 1` |
| 2026-10-29 | 1 | answers | Q1 a, Q2 đồng ý đề xuất, Q3 theo đề xuất, Q4 hỏi ví dụ thực tế rồi chọn b, Q5 cùng transaction, Q6 7 ngày và dòng quá hạn coi như không có, Q7 a, Q8 và Q9 theo đề xuất |
| 2026-10-29 | 1 | approved | `approve 1` |
| 2026-10-29 | 2 | auto-advance | covered by approve 1 |
| 2026-10-29 | 2 | new question | Khi chuẩn bị `PLAN.md` thấy hai con số đã duyệt ở Q2 mâu thuẫn: khóa client 80 và khóa lưu 120, nhưng `<LOẠI>:<UUID>:<khóa client>` dài tới 130. Thêm Q10 vào `SPECS.md`, `awaitingApproval: true`, chưa viết `PLAN.md` |
| 2026-10-29 | 2 | answer | Q10: chọn (a), khóa client tối đa 70 ký tự, không đổi schema. Cổng mở lại, viết `PLAN.md` |
| 2026-10-29 | 2 | plan written | `PLAN.md` (F1 đến F7, D1 đến D6) và `TEST.md` (T1 đến T12, U1 đến U7). Không có câu hỏi mới. D1 (khóa tư vấn PostgreSQL để vừa Q3 vừa Q5) cần bạn xem ở `approve 4` |
| 2026-10-29 | 3 | auto-advance | covered by approve 1 |
| 2026-10-29 | 3 | implemented | F1 đến F6 (11 file mới/sửa: 2 enum, `IdempotencyKeys`, 2 record, repository, service và impl, `ErrorCode`), review tĩnh xong, `SPECS.md` mục 6 điền. Sửa một lỗi của tôi khi review (`wasNull` đọc nhầm cột). Chưa biên dịch, chưa chạy test. Không có CRITICAL mới |
| 2026-10-29 | 4 | auto-advance | covered by approve 1 |
| 2026-10-29 | 4 | verified | 27 test mới đạt (14 kịch bản T1 đến T11, 13 đơn vị U1 đến U7); cả bộ 371/371; `docs/api` `check=ok`, không đổi. Viết 3 trang overview và mục lục. Chờ `approve 4` |
| 2026-10-29 | 4 | fix | Lần chạy đầu 7 ca lỗi: fixture của test ghi `Direction = OUT` vào cột `char(2)` (mua vé là `IN`, tôi chọn sai). Sửa fixture và `PLAN.md`, không đổi mã production hay Expected. Phát hiện kèm: `char(2)` không chứa được `OUT` (G4 trong `SPECS.md`, không đổi schema) |
| 2026-10-29 | 4 | review | Rà soát tĩnh có sửa một lỗi của tôi: `wasNull` đọc nhầm cột ở `toStoredKey`. Bỏ `try`, vòng lặp khỏi thân test cho đúng quy tắc test |
| 2026-10-29 | 4 | approved | `approve 4`; D1 đến D6 xác nhận |
| 2026-10-29 | 5 | opened | Viết `DELIVERY.md`, stage file của task |
| 2026-10-29 | 5 | staged | `DELIVERY.md` viết; file của task đã stage (không gồm `.mcp.json`, `docs/report/diagrams/`, `docs/report/review-pr-41.md`). Chờ người dùng commit và `approve 5` |
| 2026-10-29 | 5 | repair | Lệnh stage ghi 19 object rỗng vào `.git`, commit `42404f2` đọc không được; người dùng xác nhận xóa 20 file 0 byte và tôi ghi lại blob bằng `git hash-object -w`, mã băm khớp, `git fsck` sạch. Nguyên nhân chưa rõ |
| 2026-10-29 | 5 | done | `approve 5`. Task đóng. Hai dòng `repair` và `done` chưa nằm trong commit `42404f2` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu | `docs/specs/shared/srs-11-nen-tang.md` UP-PLT-01, §1.4, §1.5; `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-05, §4 | Lưu khóa cho lệnh tạo đơn và thanh toán; cùng khóa trả kết quả lần đầu; gọi thanh toán hai lần cùng khóa chỉ một lần trừ tiền. Job dọn, audit chuỗi băm, outbox, dead-letter không code |
| Thiết kế bảng và luồng | `docs/database/11-system-audit.md` §4.3 | Cột, luồng `INSERT … ON CONFLICT`, `COMPLETED` trả lại phản hồi cũ, `IN_PROGRESS` chờ hoặc 409, khác `RequestHash` thì 409; `Status` có `FAILED` nhưng luồng không nói |
| Quy tắc bán vé | `docs/database/06-ticket-sales.md` §4.x quy tắc 5, dòng `tblPayment` (khóa `PAYMENT:<order>:<attempt>`), cột `tblTicketOrder.IdempotencyKey` varchar(80) | Mọi API tạo đơn hoặc thanh toán bắt buộc khóa idempotency |
| Sổ cái | `docs/database/05-account-wallet.md` (đoạn Idempotency của ghi sổ cái) | Khóa `LEDGER:<loại>:<mã nguồn>`, kiểm tra và ghi cùng transaction |
| Phạm vi | `docs/database/00-danh-gia-va-pham-vi.md` mục 3; `docs/database/README.md` mục 4 | `tblIdempotencyKey` thuộc P0, bảng riêng không partition |
| Migration | `V12__ai_idempotency.sql`, `V08__sales.sql` | Bảng đã tạo, ràng buộc `Status` ∈ `IN_PROGRESS`, `COMPLETED`, `FAILED`; `tblTicketOrder.IdempotencyKey` có `UX_tblTicketOrder_Idempotency` |
| Mã hiện có | `ErrorCode.IDEMPOTENCY_CONFLICT` (409), `WalletServiceImpl.topUp` (`providerTxnId` = khóa của client), `RideWalletServiceImpl.postOnce` (chống trùng theo chuyến đi) | Chưa có chỗ nào đọc hay ghi `tblIdempotencyKey`; chưa có dịch vụ đơn hay thanh toán vé |
