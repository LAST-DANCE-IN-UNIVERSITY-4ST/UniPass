Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: `.vibe/UNI-73/SPECS.md` §6, `.vibe/UNI-73/PLAN.md`, `.vibe/UNI-73/TEST.md`

# Chương 3 — Cài đặt và kiểm thử đồng bộ quy trình kỳ, sao kê và duyệt

## 3.1. Kiến trúc

Backend Spring Boot 3.4, Java 21, kiến trúc phân tầng. Hàm tính thuần nằm ở `service.calculator` (`StatementDeadlineCalculator`, `SettlementVersionComparator`, `EvidenceValidator`). Dịch vụ và việc chạy định kỳ nằm ở `service.impl`. CSDL PostgreSQL, migration `V21__clearing_process_sync.sql`.

## 3.2. Cài đặt phía server

### 3.2.1. API mới hoặc đổi

| API | Quyền | Việc |
|---|---|---|
| `POST /settlement-runs/{id}/decision-evidence` | `SETTLEMENT:APPROVE` | Tải tệp cho lượt quyết định sắp tới |
| `DELETE /settlement-runs/{id}/decision-evidence/{evidenceId}` | `SETTLEMENT:APPROVE` | Xóa tệp đang chờ |
| `GET /settlement-runs/{id}/decision-evidence/{evidenceId}/download` | `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | Tải tệp của lượt quyết định |
| `GET /settlement-runs/{id}/comparisons` | `SETTLEMENT:READ` | So sánh hai phiên bản |
| `GET /settlement-tasks` | `STATEMENT:CONFIRM`, `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE` | Việc chờ theo vai trò |
| `POST /settlement-runs/{id}/reject` | `SETTLEMENT:APPROVE` | Nay cần ít nhất 1 tệp đã tải |
| `POST /operator-statements/{id}/dispute` | `STATEMENT:CONFIRM` | Nay cần ít nhất 1 tệp đã tải |

Phản hồi sao kê có thêm `confirmDeadlineAt` và `autoConfirmed`; lịch sử duyệt có `evidenceFiles`.

### 3.2.2. Cấu hình

Hai biến môi trường mới: `STATEMENT_AUTO_CONFIRM_DAYS` (5) và `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL` (chu kỳ quét, ISO-8601). Hai biến giới hạn tệp đã có: `EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`.

### 3.2.3. Thay đổi sau kiểm tra vòng 1

- Tự xác nhận từng sao kê trong giao dịch riêng (`OperatorStatementServiceImpl.autoConfirmOverdueStatements`). Trả lời cùng lúc thì bên ghi sau nhận 409 `CONCURRENT_UPDATE` (`ErrorCode`, `GlobalExceptionHandler`).
- `EvidenceFileStore` lưu `ContentType` bằng chữ thường, khớp CHECK ở V26.
- Danh sách email demo ở `frontend/src/features/auth/lib/demoStaffEmails.ts` dùng `sgtvt.org-admin`, `sgtvt.regulator-approver` thay cho `sxd.*`.
- Hạn xác nhận là `CalculatedAt` của kỳ cộng 5 ngày theo lịch (Q13).
- Nhà vận hành không đọc được tệp của người duyệt (Q14). Duyệt gắn mọi tệp chờ của người duyệt (Q15). Tệp chờ không có quyết định được giữ lại, thiết kế chưa làm (Q17).
- Chưa sửa (ghi ở `REVIEW.md`): F5 đến F13 (mức Minor, xem `.vibe/UNI-73/SPECS.md` mục 6).

## 3.3. Kiểm thử

Số liệu và kịch bản lấy từ `.vibe/UNI-73/TEST.md`. Chạy ngày 04/11/2026.

| Nhóm | Kết quả |
|---|---|
| Kiểm thử đơn vị (không cần CSDL): `StatementDeadlineCalculatorTest` (7), `SettlementVersionComparatorTest` (5), `EvidenceValidatorTest` (22), `SettlementApprovalCalculatorTest` (17) | 51 ca đạt |
| Kiểm thử kịch bản trên PostgreSQL: `IamSeedScenarioTest` (9), `ClearingSchemaScenarioTest` (74), `OperatorStatementScenarioTest` (41), `SettlementApprovalScenarioTest` (32), `SettlementRunScenarioTest` (35) | 191 ca đạt |

Lần chạy đầu phát hiện một lỗi thật: người lập kỳ tải tệp quyết định nhận mã 403 thay vì 422 `MAKER_CANNOT_APPROVE`. Nguyên nhân là quyền của endpoint tải tệp hẹp hơn quyền của `approve` và `reject`. Đã sửa cho cùng quyền với hai endpoint đó. Các lỗi khác của lần chạy đầu thuộc môi trường chạy test (file migration cũ trong thư mục build, dữ liệu demo trong cơ sở dữ liệu dùng chung, phiên đăng nhập hết hạn khi tua đồng hồ trong test) và được xử lý trong cách chạy test.

Chưa có ca riêng cho trigger khóa tệp đã gắn vào lượt duyệt và cho việc kế toán và hệ thống ghi cùng lúc (trả 409 `CONCURRENT_UPDATE`).

### Bổ sung 05/11/2026: quyền đọc kỳ

`GET /settlement-runs` và `GET /settlement-runs/{id}` đổi từ `SETTLEMENT:RUN` sang `SETTLEMENT:READ` (SPECS §7, B23–B28). Người lập, người duyệt, kiểm toán, `FINANCE_VIEWER` thấy kỳ đầy đủ. Kế toán nhà vận hành thấy đầu kỳ (không có tổng tiền, mã băm đầu vào, người lập, ghi chú; các trường này không có trong JSON), sao kê và dòng của đơn vị mình; danh sách chỉ gồm kỳ có sao kê của đơn vị mình, kỳ khác trả 404.

| Hành vi | Ca | Kết quả |
|---|---|---|
| B27: người duyệt, kế toán vẫn 403 khi tạo, tính kỳ | T11 | Đạt |
| B23, B24: người duyệt, kiểm toán, `FINANCE_VIEWER` đọc đầy đủ | T35 | Đạt |
| B25, Q18: kế toán Transerco chỉ thấy đầu kỳ, một sao kê, hai dòng | T36 | Đạt |
| B25, Q19: danh sách và kỳ nháp của kế toán | T37 | Đạt |

Lần chạy (CSDL riêng `unipass_uni73`, `SEED_*_DEMO=false`): `SettlementRunScenarioTest` 38, `SettlementApprovalScenarioTest` 32, `OperatorStatementScenarioTest` 43, không lỗi.
