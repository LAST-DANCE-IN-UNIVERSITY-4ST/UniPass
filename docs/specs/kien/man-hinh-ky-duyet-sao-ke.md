# Bàn giao màn hình: kỳ, sao kê, duyệt (module Chia & Duyệt)

| Mục | Giá trị |
|---|---|
| Mục đích | Để task màn hình (`frontend/`) code đúng mà không phải hỏi lại. Task backend UNI-73 chưa làm màn hình (Q113) |
| Người phụ trách | Kiên |
| Nguồn nghiệp vụ | [quy trình nghiệp vụ](../../report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md) §7, §8; [srs-08](srs-08-bu-tru.md) UP-CLR-13..33 |
| API | [docs/api/chia-duyet.md](../../api/chia-duyet.md) (tạo lại bằng `scripts/unipass.sh docs`) |
| Trạng thái | `DRAFT` |

Quy tắc chung (theo `unipass-frontend`, `unipass-design-system`, `unipass-responsive-ui`):

- Màn hình chỉ hiển thị số nguyên VND mà API trả về, không tính tiền, không tính hạn (đồng hồ chỉ đếm xuôi đến `confirmDeadlineAt`).
- Tiếng Việt mặc định, có tiếng Anh. Mọi chữ qua `t('khoá', { fallback })`.
- Nhân viên dùng màn hình máy tính (≥ 1024 px). Không cần bản điện thoại cho các màn này.
- Mã lỗi của API (`message`) hiện nguyên văn; không tự dịch mã.
- Hai trang có sẵn trong menu là chỗ trống: `/settlement` (kỳ, duyệt) và `/statements` (sao kê đơn vị).

## 1. Ai thấy màn nào

| Màn | Quyền (permission) | Vai trò |
|---|---|---|
| M1 Việc chờ | `STATEMENT:CONFIRM`, `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` (một trong ba) | Kế toán nhà vận hành, người lập, người duyệt |
| M2 Danh sách kỳ | `SETTLEMENT:READ` | Người lập, người duyệt, kiểm toán, `FINANCE_VIEWER`; kế toán nhà vận hành chỉ thấy kỳ có sao kê của đơn vị mình, chỉ đầu kỳ |
| M3 Chi tiết kỳ | `SETTLEMENT:READ` | Như M2; kế toán nhà vận hành chỉ thấy đầu kỳ (không có tổng tiền), sao kê và dòng của đơn vị mình |
| M4 Sao kê của đơn vị | `SETTLEMENT:READ` (xem), `STATEMENT:CONFIRM` (xác nhận, từ chối) | Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`) |
| M5 Duyệt kỳ | `SETTLEMENT:APPROVE` | `CLEARING_APPROVER` (cấp 1), `REGULATOR_APPROVER` (Sở Giao thông Vận tải), `FINANCE_APPROVER` (Sở Tài chính, kỳ có trợ giá) |
| M6 So sánh phiên bản | `SETTLEMENT:READ` | Như M3 |

Ẩn nút nào người dùng không có quyền; nhưng vẫn xử lý `403` từ API.

## 2. M1 Việc chờ (trang đầu của mỗi vai trò)

- Gọi `GET /settlement-tasks`. Hiển thị một thẻ cho mỗi việc, mới nhất trước.
- Mỗi việc có `taskType`:

| `taskType` | Ai thấy | Nội dung thẻ | Bấm vào |
|---|---|---|---|
| `CONFIRM_STATEMENT` | Kế toán nhà vận hành | Số sao kê `statementNo`, kỳ `runNo`, **đồng hồ đếm ngược đến `confirmDeadlineAt`** (còn mấy ngày giờ; quá hạn thì chữ "đang tự xác nhận") | M4 |
| `CALCULATE` | Người lập | Kỳ mới mở chưa tính | M3 |
| `RECALCULATE` | Người lập | Kỳ có sao kê bị từ chối, hoặc kỳ bị từ chối | M3 |
| `SUBMIT` | Người lập | Mọi sao kê đã xác nhận hoặc tự xác nhận; nêu `autoConfirmedStatementNos` nếu có | M3 |
| `APPROVE_RUN` | Người duyệt đúng cấp | Kỳ chờ duyệt; nêu `autoConfirmedStatementNos` để người duyệt thấy sao kê nào do hệ thống tự xác nhận | M5 |

- Trạng thái: đang tải (khung chờ), rỗng ("Không có việc nào đang chờ"), lỗi (thông báo, nút thử lại).
- Từ UNI-81 (Q1 A, 11/11/2026): có chuông thông báo trong app (số chưa đọc, 10 thông báo mới nhất, trang `/notifications`) cho các bước của kỳ và sao kê. Thư (`EMAIL`) chỉ gửi với các mã đã chọn ở `.vibe/UNI-81/PLAN.md` §14.1. Không có thông báo đẩy (`PUSH`). Người dùng vẫn mở màn này để xử lý việc.

## 3. M2 và M3 Kỳ quyết toán

M2 (`GET /settlement-runs?page&size`): bảng kỳ, mới nhất trước: `runNo`, tháng (`periodStart`), phiên bản (`runVersion`), trạng thái (`status`), tổng doanh thu (`totalGrossRevenueVnd`). Người lập có nút "Mở kỳ" (`POST /settlement-runs`, nhập tháng `yyyy-MM`).

M3 (`GET /settlement-runs/{id}`): đầu trang là thông tin kỳ (kế toán nhà vận hành: các trường tổng tiền, `inputDataHash`, `calculatedBy`, `notes` không có trong phản hồi, màn hình ẩn khối tổng); bên dưới là danh sách sao kê của phiên bản hiện tại và các dòng.

| Thành phần | Dữ liệu | Ghi chú |
|---|---|---|
| Đầu kỳ | `runNo`, `status`, `runVersion`, `notes` (lý do bị từ chối gần nhất) | `status` có huy hiệu màu: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED` |
| Bảng sao kê | `statementNo`, `organizationCode`, `status`, `grossRevenueVnd`, `confirmDeadlineAt`, `autoConfirmed` | Sao kê `AUTO_CONFIRMED` có nhãn "Tự xác nhận" khác màu với "Đã xác nhận". `DISPUTED` có lý do `confirmComment` |
| Lịch sử duyệt | `GET /settlement-runs/{id}/approvals`: `stepNo`, `decision`, `decidedAt`, `comment`, **`evidenceFiles`** | Mỗi tệp có nút tải: `GET /settlement-runs/{id}/decision-evidence/{evidenceId}/download` |
| Phiên bản | Nút "So sánh phiên bản" (M6) khi `runVersion` ≥ 2 | |

Hành động của người lập (chỉ người tạo kỳ):

| Nút | API | Khi nào bật | Lỗi cần xử lý |
|---|---|---|---|
| Tính kỳ | `POST /settlement-runs/{id}/calculations` | Kỳ `DRAFT` | `SETTLEMENT_RUN_NOT_DRAFT` (409) |
| Tính lại | `POST /settlement-runs/{id}/recalculations` | Kỳ `REJECTED`, hoặc `CALCULATED` có sao kê `DISPUTED`. Không bật khi chờ duyệt, đã duyệt | `SETTLEMENT_RUN_NOT_RECALCULABLE` (409) |
| Trình duyệt | `POST /settlement-runs/{id}/submit` | Kỳ `CALCULATED`, mọi sao kê `CONFIRMED` hoặc `AUTO_CONFIRMED` (kiểm trước ở máy khách, nhưng tin API) | `SETTLEMENT_STATEMENTS_NOT_CONFIRMED`, `SETTLEMENT_INPUT_DATA_CHANGED` (409: hiện "dữ liệu đầu vào đã đổi, hãy tính lại") |

## 4. M4 Sao kê của đơn vị (kế toán nhà vận hành)

`GET /operator-statements/{id}` trả `statement`, `routeItems`, `evidenceFiles`.

Hiển thị:

- Đầu: `statementNo`, `status`, tổng `grossRevenueVnd`. Số phiên bản `runVersion`.
- **Đồng hồ đếm ngược** đến `confirmDeadlineAt` khi `status = DRAFT`. `confirmDeadlineAt` rỗng (phiên bản cũ) thì không hiện đồng hồ. Khi `autoConfirmed = true` hiện "Hệ thống đã tự xác nhận".
- Bảng `routeItems` theo tuyến và phương thức: số lượt lên `boardingsCount`, cự ly (đổi mét sang km một chữ số thập phân khi hiển thị), số tiền.
- Phiên bản cũ của đơn vị: dùng `GET /settlement-runs/{id}/statements?version=n` để xem lý do và tệp cũ.
- Nút "So sánh với phiên bản trước" (M6) khi `runVersion` ≥ 2.

Hành động (khi `status = DRAFT` và kỳ `CALCULATED`):

| Nút | Bước | API | Điều kiện |
|---|---|---|---|
| Đính kèm tệp | Tùy chọn khi xác nhận, **bắt buộc khi từ chối** | `POST /operator-statements/{id}/evidence` (multipart, trường `file`), `DELETE .../evidence/{evidenceId}` | PDF, DOCX, XLSX, CSV, PNG, JPG; ≤ 5 MB mỗi tệp; ≤ 5 tệp. Tải lên trước khi gửi quyết định |
| Xác nhận | Một thao tác | `POST /operator-statements/{id}/confirm` (JSON `{ "comment": "..." }` tùy chọn) | |
| Từ chối | Hộp thoại: lý do (≤ 500 ký tự, bắt buộc) + danh sách tệp đã tải (ít nhất 1) | `POST /operator-statements/{id}/dispute` (JSON `{ "comment": "..." }`) | Nút "Gửi từ chối" khóa đến khi có lý do và ít nhất 1 tệp |

Sau khi gửi từ chối, tệp không xóa, không thay (nút xóa biến mất). Tải tệp: `GET .../evidence/{evidenceId}/download`.

Lỗi cần xử lý: `STATEMENT_DISPUTE_REASON_REQUIRED` (400), `STATEMENT_DISPUTE_EVIDENCE_REQUIRED` (400), `EVIDENCE_FILE_TYPE_UNSUPPORTED`, `EVIDENCE_FILE_SIZE_EXCEEDED`, `EVIDENCE_FILE_COUNT_EXCEEDED`, `EVIDENCE_FILE_EMPTY` (400), `STATEMENT_NOT_DRAFT` (409: sao kê đã xác nhận, từ chối hay tự xác nhận), `UNAUTHORIZED` (403: sao kê của đơn vị khác).

## 5. M5 Duyệt kỳ (người duyệt)

Mở từ việc `APPROVE_RUN`. Hiện nội dung M3 chỉ đọc, thêm khung quyết định.

Thứ tự người dùng làm:

1. Đọc kỳ, sao kê (sao kê tự xác nhận có nhãn riêng), lịch sử và so sánh phiên bản (M6).
2. Tùy chọn đính kèm tệp: `POST /settlement-runs/{id}/decision-evidence` (multipart `file`; xóa tệp chờ: `DELETE /settlement-runs/{id}/decision-evidence/{evidenceId}`). Cùng loại tệp và giới hạn như M4.
3. Bấm một trong hai:

| Nút | API | Điều kiện nút |
|---|---|---|
| Duyệt | `POST /settlement-runs/{id}/approve` (JSON `{ "comment": "..." }` tùy chọn) | Luôn bật; tệp tùy chọn |
| Từ chối | `POST /settlement-runs/{id}/reject` (JSON `{ "comment": "..." }`) | Khóa đến khi có lý do (≤ 500 ký tự) và **ít nhất 1 tệp đã tải** |

Lỗi: `MAKER_CANNOT_APPROVE` (422, người lập), `SETTLEMENT_RUN_NOT_AWAITING_APPROVAL` (409), `APPROVER_ALREADY_DECIDED` (409), `POLICY_ALREADY_APPROVED` (409), `APPROVAL_POLICY_NOT_MATCHED` (403), `APPROVAL_REJECT_REASON_REQUIRED`, `APPROVAL_REJECT_EVIDENCE_REQUIRED` (400), `SETTLEMENT_INPUT_DATA_CHANGED` (409: kỳ đã bị hệ thống tự từ chối, tải lại trang).

Kết quả: duyệt cấp 1 thì kỳ `LEVEL_1_APPROVED`; đủ cấp 2 thì `APPROVED` (khóa số, hiện "Đã phê duyệt"). Kỳ có trợ giá cần cả Sở Giao thông Vận tải và Sở Tài chính, thứ tự nào cũng được: hiện "Đang chờ Sở còn lại" khi mới một Sở duyệt.

## 6. M6 So sánh phiên bản

`GET /settlement-runs/{id}/comparisons?fromVersion&toVersion`. Mặc định so phiên bản hiện tại với liền trước. Nhà vận hành chỉ nhận đơn vị mình.

| Dữ liệu | Hiển thị |
|---|---|
| `organizations[]`: `organizationCode`, `fromTotalVnd`, `toTotalVnd`, `deltaVnd` | Một khối cho mỗi đơn vị |
| `lines[]`: `routeId`, `revenueClass`, `fromAmountVnd`, `toAmountVnd`, `deltaVnd` | Bảng theo tuyến và loại doanh thu. `deltaVnd` dương màu tăng, âm màu giảm, 0 màu trung tính |

Chỉ có số tiền; không có số lượt lên, cự ly theo phiên bản. Lỗi: `SETTLEMENT_VERSION_NOT_FOUND` (404): hiện "Chưa có phiên bản trước để so sánh".

## 7. Trạng thái cần có trên mọi màn

Đang tải, rỗng, lỗi (có nút thử lại), không đủ quyền (`403`), phiên hết hạn (`401`, về trang đăng nhập).

## 8. Kịch bản kiểm thử màn hình (gợi ý cho task màn hình)

| # | Kịch bản | Thấy gì |
|---|---|---|
| S1 | Kế toán Transerco mở M1 | Chỉ sao kê của Transerco, có đồng hồ đếm ngược |
| S2 | Kế toán bấm "Từ chối" khi chưa có tệp | Nút "Gửi từ chối" khóa |
| S3 | Kế toán tải `.docx` rồi từ chối | Thành công; tệp có trong lịch sử |
| S4 | Sao kê `AUTO_CONFIRMED` | Có nhãn "Tự xác nhận"; không còn nút xác nhận, từ chối |
| S5 | Người duyệt bấm "Từ chối" khi chưa có tệp | Nút khóa |
| S6 | Người duyệt cấp 2 mở M1 khi kỳ còn ở cấp 1 | Không có việc |
| S7 | Người lập xem M3 khi có sao kê `DISPUTED` | Nút "Tính lại" bật, nút "Trình duyệt" khóa |

## 9. Chưa làm (không đưa vào màn hình)

Chữ ký số của người duyệt (tạm thời chưa làm), tách khoản tranh chấp, xác nhận nhanh khi tính lại, tạm ứng, thông báo gửi đi, lịch làm việc (hạn 5 ngày đếm liên tục theo lịch).
