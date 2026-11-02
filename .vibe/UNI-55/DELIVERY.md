# Delivery: UNI-55

## What landed

Task chỉ sửa tài liệu (Q92). Không có code, migration hay test. Bước 2–4 được bỏ qua theo câu trả lời Q92, như UNI-11.

Các câu trả lời của module Chia & Duyệt (Kiên) chốt ngày 30/10/2026 đã được ghi vào tài liệu: Q11, Q13, Q81–Q91, Q93–Q101. Các ô lệch Q2, Q58, Q59 được điền theo câu trả lời đã có. Nguyên văn câu trả lời ở `SPECS.md` §4.

Nội dung chính:

- Bù trừ không có dòng tiền mặt `CASH_OFFSET` (Q11).
- `PassAllocation` có thêm hàm đánh dấu phân bổ đã vào kỳ. Kiên viết chữ ký và bản tạm, Tuấn Anh viết bản thật (Q81).
- Dữ liệu của task khác được seed tạm bằng seeder bật theo biến môi trường (Q89–Q91).
- Quy trình duyệt:
  - Cấp 1: Trung tâm QL&ĐH. Sau cấp 1, kỳ ở trạng thái `LEVEL_1_APPROVED`.
  - Cấp 2: Sở Xây dựng. Kỳ có trợ giá thì Sở Tài chính (`FINANCE_APPROVER`) cùng duyệt, độc lập (Q93, Q96).
  - Người phải duyệt đọc từ `tblApprovalPolicy`, bảng này vào P0 (Q100, thay Q13).
  - Hệ thống kiểm `InputDataHash` lúc trình và trước mỗi lượt duyệt. Hash lệch thì kỳ tự chuyển `REJECTED` (Q95, Q101).
  - Từ chối phải ghi lý do và phải tính lại version mới (Q84).
  - Không có trạng thái `FINALIZED` (Q97).
  - Có sao kê tranh chấp thì kỳ giữ ở `CALCULATED` (Q98).
- Kế toán nhà vận hành đính kèm tệp bằng chứng khi từ chối sao kê. Thêm bảng mới `tblStatementEvidence`, tệp lưu trên đĩa (Q94).
- Yêu cầu mới trong srs-08: UP-CLR-21..29. P0 thành 46 bảng.

## Files to add

| File | Thay đổi |
|---|---|
| `docs/specs/kien/srs-08-bu-tru.md` | Bản 0.3. UP-CLR-01, 02, 06, 08, 14, 15 sửa; UP-CLR-21..29 mới; §3.1, §3.3, §4, §5.1 |
| `docs/database/08-revenue-clearing.md` | §4.3, §4.8–§4.12 sửa, §4.14 mới, §5, §6, §8, §9 Nhật ký thay đổi thiết kế mới |
| `docs/database/00-danh-gia-va-pham-vi.md` | P0 thêm `tblApprovalPolicy`, `tblStatementEvidence`, 46 bảng |
| `docs/database/01-iam-rbac.md` | §7 vai trò `FINANCE_APPROVER`, 12 vai trò |
| `docs/database/README.md` | §8 Q2, Q11, Q13, Q81–Q91, Q93–Q101 |
| `docs/specs/kien/srs-01-dang-nhap.md` | UP-IAM-10, 15, §3.3 (tài khoản `STC-003`), §5.1 Q58, Q59 |
| `docs/specs/kien/00-module-chia.md` | §1, §3 (15 bảng), §4, §5, §6, §7, §8, §9, §10 |
| `docs/specs/architecture/03-giao-dien-module.md` | §1, §2 (`SalesQuery`, `PassAllocation`, `RideQuery`), §3, §4 |
| `docs/report/00-phan-cong.md` | Phần của Kiên, câu hỏi Q11, Q13, Q81 |
| `.vibe/UNI-55/SESSION.md`, `SPECS.md`, `DELIVERY.md` | Hồ sơ task |

Không stage `.cursor/agent-gate.json`.

## Commit message

`UNI-55: record the clearing answers Q11, Q13, Q81-Q101 in the design and spec docs`

## Human does this

1. Xem các file trên. Một phần đã được bạn stage trước; phần sửa sau (Q93–Q101) chưa stage.
2. Stage cả task: `git add docs/specs/kien/srs-08-bu-tru.md docs/database/08-revenue-clearing.md docs/database/00-danh-gia-va-pham-vi.md docs/database/01-iam-rbac.md docs/database/README.md docs/specs/kien/srs-01-dang-nhap.md docs/specs/kien/00-module-chia.md docs/specs/architecture/03-giao-dien-module.md docs/report/00-phan-cong.md .vibe/UNI-55`
3. Commit với message ở trên, rồi gửi `approve 5`.

## Run

Không có lệnh chạy: task chỉ sửa Markdown.

## Config

Không thêm biến môi trường trong task này. Task code sau sẽ thêm biến cho đường dẫn và giới hạn tệp bằng chứng (Q94b, Q94c) và cờ bật seeder demo bù trừ (Q89). Tài khoản `STC-003` dùng `SEED_STAFF_EMAIL_DOMAIN` và `SEED_STAFF_PASSWORD` có sẵn.

## Tests that passed

Không có test: task không có code (Q92).

## Thay đổi thiết kế cần báo team

Không bảng hay cột nào bị xóa hoặc đổi tên. Các thay đổi đã ghi ở `docs/database/08-revenue-clearing.md` §9.

| Báo ai | Nội dung | Chỗ ghi |
|---|---|---|
| Tuấn Anh | `PassAllocation` có thêm hàm đánh dấu `INCLUDED_IN_SETTLEMENT` và `SettlementRunId`; Kiên viết chữ ký và bản tạm, anh viết bản thật và nhận lại (Q81) | 03-giao-dien-module §2, 08 §4.3 |
| Tuấn Anh | Seeder demo của Kiên ghi tạm vé vào `tblPassengerTicket` (Q91) | srs-08 §3.1 |
| Tuấn Anh | Bù trừ bỏ dòng tiền mặt: `SalesQuery` không còn phần tiền mặt cho Kiên (Q11). Tài liệu của anh còn nhắc phần này: `docs/specs/tuan-anh/srs-06-ban-ve.md` (§1, UP-SALE-08), `docs/specs/tuan-anh/00-module-thu.md`, `docs/report/nghiep-vu-thu-va-do.md`; tài liệu chung `docs/specs/architecture/01-tong-quan.md` | 08 §9, 03-giao-dien-module §2 |
| Tuấn Anh | Docker Compose cần một volume cho tệp bằng chứng (Q94b) | 08 §4.14 |
| Bảo | Seeder demo của Kiên tạo tạm 1 tuyến buýt và 1 tuyến metro (Q89). `RideQuery` cho Kiên trả cước vé lượt theo (tổ chức, tuyến, ngày) kèm `RideId` (Q82, Q83) | srs-08 §3.1, 03-giao-dien-module §2 |
| Cả nhóm | P0 thành 46 bảng (`tblApprovalPolicy`, `tblStatementEvidence`). Vai trò thứ 12 `FINANCE_APPROVER`. Điểm khối lượng ở `00-phan-cong.md` chưa tính lại | 00-danh-gia §3, 01 §7 |

Ghi chú ngoài phạm vi: dòng Q4 ở `docs/database/README.md` §8 ghi "Tuấn Anh hiểm và phí trung gian", có lẽ chữ gốc là "Bảo hiểm" bị thay tên nhầm. Chưa sửa.
