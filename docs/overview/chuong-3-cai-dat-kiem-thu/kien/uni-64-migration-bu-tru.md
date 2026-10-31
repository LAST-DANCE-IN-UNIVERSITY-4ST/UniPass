Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: `.vibe/UNI-64/SPECS.md` §6, `.vibe/UNI-64/PLAN.md`, `.vibe/UNI-64/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm lược đồ bù trừ

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. UNI-64 không có màn hình.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. UNI-64 chỉ thêm tầng dưới cùng: sáu entity JPA và sáu repository Spring Data cho các bảng bù trừ của Kiên, cùng chín enum. Service, controller và API thuộc các task tính kỳ và duyệt kỳ sau.

### 3.1.3. PostgreSQL
PostgreSQL 16 chạy bằng `docker compose`. Flyway áp V01–V20. Luật khóa số nằm trong bốn trigger PL/pgSQL chạy theo từng dòng (`for each row`) trên `INSERT`, `UPDATE`, `DELETE`, nên áp dụng cho cả ứng dụng (`unipass_app`) lẫn câu SQL gõ trực tiếp. Trigger không xét `TRUNCATE` hay việc chủ bảng tắt trigger.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Không thêm thư viện. Không thêm biến môi trường: tài khoản `STC-003` dùng `SEED_STAFF_EMAIL_DOMAIN` và `SEED_STAFF_PASSWORD` có sẵn.

### 3.2.2. Các API
Spec không nêu phần này. UNI-64 không có endpoint.

### 3.2.3. Cơ sở dữ liệu và kết nối

Migration `V20__clearing_approval.sql` có tám phần: kỳ, sao kê, dòng kỳ, `tblApprovalPolicy` và seed, lượt duyệt, `tblStatementEvidence`, trigger, vai trò `FINANCE_APPROVER`.

Bốn trigger ("kỳ đã khóa" = `APPROVED`, `PAYOUT_IN_PROGRESS`, `CLOSED`; "version cũ" = `RunVersion` của dòng nhỏ hơn của kỳ):

| Trigger | Bảng, sự kiện | Chặn | Spec |
|---|---|---|---|
| `TRG_tblSettlementRun_Lock` | `tblSettlementRun`, `BEFORE UPDATE OR DELETE` | Mọi trạng thái: hạ `RunVersion`. Kỳ `PENDING_APPROVAL`, `LEVEL_1_APPROVED`: đổi cột ngoài `Status`, `Notes`, `UpdatedAt`, `UpdatedBy`, `RowVersion`. Kỳ đã khóa: đổi cột ngoài năm cột đó; `Status` khác `APPROVED → PAYOUT_IN_PROGRESS`, `PAYOUT_IN_PROGRESS → CLOSED`; xóa | B15, B29, B30 |
| `TRG_tblOperatorStatement_Lock` | `tblOperatorStatement`, `BEFORE INSERT OR UPDATE OR DELETE` | Chèn vào kỳ đang chờ duyệt, kỳ đã khóa hoặc khác version hiện tại (Q12, Q18). Xóa khi kỳ đang chờ duyệt (Q18). Đổi `SettlementRunId`, `RunVersion`. Version cũ (xét trước): xóa, đổi cột ngoài `Status` và cột audit, `Status` khác `SUPERSEDED`. Kỳ đã khóa: xóa, đổi cột ngoài `Status` và cột audit, `Status` khác `CONFIRMED → FINAL`, `FINAL → PAYOUT_SCHEDULED`, `PAYOUT_SCHEDULED → PAID` hoặc `PARTIALLY_PAID`. Còn lại: đổi cột ngoài `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment` và cột audit | B15, B16, B28, B29, B30, B33, Q15 |
| `TRG_tblSettlementLine_Lock` | `tblSettlementLine`, `BEFORE INSERT OR UPDATE OR DELETE` | Chèn vào kỳ đang chờ duyệt, kỳ đã khóa hoặc khác version hiện tại (Q12, Q18). Xóa ở mọi trạng thái (Q18, 08 §4.9). Đổi `SettlementRunId`, `RunVersion`. Sửa dòng của version cũ hoặc của kỳ đã khóa. Còn lại: đổi cột nào ngoài việc gán `OperatorStatementId` một lần khi đang trống. Lúc chèn và lúc gán: sao kê khác kỳ, version hoặc tổ chức của dòng (Q19) | B15, B16, B28, B29, B30, B33, B34 |
| `TRG_tblSettlementApproval_AppendOnly` | `tblSettlementApproval`, `BEFORE UPDATE OR DELETE` | Mọi lệnh sửa, xóa | B31 |

Trigger so dòng cũ và dòng mới dưới dạng `jsonb` sau khi bỏ các cột được phép đổi, nên một cột thêm sau này cũng tự bị khóa (PLAN §3). Trigger của sao kê và dòng kỳ đọc kỳ bằng `select … for share`; không thấy kỳ thì để khóa ngoại báo `23503` (Q17). Lỗi của trigger trả về `SQLSTATE P0001` kèm câu tiếng Anh nêu luật, ví dụ `settlement run … is approved; its figures cannot change`.

Trigger không chặn: xóa kỳ chưa khóa (kể cả kỳ đang chờ duyệt); chèn sao kê và dòng kỳ, xóa sao kê của version hiện tại khi kỳ ở `DRAFT`, `CALCULATED`, `REJECTED`, `VOID`; bước chuyển `Status` trước `APPROVED`. Các bước này do service của task tính kỳ và task duyệt kiểm.

Entity: cột `char(n)` (`InputDataHash`, `Sha256`, `Direction`) có `@JdbcTypeCode(SqlTypes.CHAR)` để Hibernate kiểm khớp lược đồ. `StaffSeeder` có 17 dòng; tài khoản đã có thì bỏ qua.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Windows 11, Git Bash, PostgreSQL 16 trong Docker, mỗi lớp test kịch bản tạo cơ sở dữ liệu mới rồi chạy Flyway V01–V20. Các ca SQL chạy trong một giao dịch rồi rollback.

**Ca kịch bản** (`ClearingSchemaScenarioTest`, `SchemaMigrationTest`, `IamSeedScenarioTest`):

| STT | Ca | Mục tiêu | Kết quả kỳ vọng | Trạng thái |
|---|---|---|---|---|
| T1 | Flyway trên DB trống | Áp đủ V01–V20 | Version 20 | Đạt |
| T2 | Khởi động với `ddl-auto=validate` | Sáu entity khớp lược đồ | Khởi động được | Đạt |
| T3 | Seed cấu hình duyệt | Ba dòng của 08 §4.11 | Đúng 3 dòng, tạo bởi `SYSTEM` | Đạt |
| T4, T5 | Vai trò và nhân viên | `FINANCE_APPROVER`, `STC-003` | 12 vai trò, 17 nhân viên | Đạt |
| T6–T8 | Trạng thái kỳ, kỳ `REGULAR` | `LEVEL_1_APPROVED` nhận, `FINALIZED` bị từ chối, kỳ `REGULAR` thứ hai cùng tháng bị từ chối | `23514`, `23505` | Đạt |
| T9–T12 | Sao kê | Một sao kê mỗi tổ chức mỗi version; `CONFIRMED`, `DISPUTED` thiếu thông tin bị từ chối; `StatementNo` 31 ký tự | Như spec | Đạt |
| T13–T16 | Lượt duyệt | Từ chối phải có lý do; một lượt `APPROVED` mỗi dòng cấu hình mỗi version; `StepNo` khớp cấu hình. T15 sửa fixture sau Q14, không sửa kỳ vọng | `23514`, `23505`, `23503` | Đạt |
| T17–T19 | Bằng chứng | Kích thước 0, tệp Word, trùng khóa lưu trữ bị từ chối | `23514`, `23505` | Đạt |
| T20–T28, T37 | Khóa sau duyệt | Sửa số, đi lùi, xóa, chèn thêm bị từ chối; đi tiếp được | Như spec | Đạt |
| T29–T33 | Khóa version cũ | Chỉ chuyển `SUPERSEDED`, giữ số và lý do; sửa, xóa, chèn sai version bị từ chối; version hiện tại vẫn gán được sao kê | Như spec | Đạt |
| T34 | Ghi và đọc lại entity | Enum và số tiền `long` đúng | Như spec | Đạt |
| T35 | Seeder chạy lần hai | Vẫn 17 nhân viên | 17 | Đạt |
| T36 | Index khóa ngoại | Có index mới, kể cả `IX_tblApprovalPolicy_CreatedBy`, `IX_tblApprovalPolicy_UpdatedBy`; index cũ đã thay | Như spec | Đạt |

Thêm sau review vòng 1 (Q13, Q14, Q16, Q17):

| STT | Ca | Mục tiêu | Kết quả kỳ vọng | Trạng thái |
|---|---|---|---|---|
| T38–T41 | Không đổi kỳ, version (Q13) | Chuyển dòng kỳ sang kỳ `APPROVED`; chuyển sao kê sang kỳ khác; hạ `RunVersion` của dòng kỳ; hạ `RunVersion` của kỳ 2 → 1 | Bị trigger từ chối | Đạt |
| T42–T45 | Số khóa khi ghi (Q14) | Kỳ `CALCULATED`: sửa số của sao kê `CONFIRMED`, sửa `AmountVnd` của dòng kỳ, gán lại `OperatorStatementId` đều bị từ chối; sao kê `DRAFT → CONFIRMED` kèm người, thời điểm được nhận | Từ chối; nhận ở T43 | Đạt |
| T46, T47 | Kỳ chờ duyệt (Q14) | Kỳ `LEVEL_1_APPROVED` sửa tổng bị từ chối; sang `APPROVED` kèm `Notes` được nhận | Từ chối; nhận | Đạt |
| T48 | Nhật ký duyệt (Q16) | Sửa `Decision`, `Comment`; xóa lượt duyệt | Bị trigger từ chối ("append-only") | Đạt |
| T49–T54 | Khóa sau duyệt, biên (Q2, Q2b, Q2c) | Kỳ `PAYOUT_IN_PROGRESS` sửa tổng; xóa kỳ `CLOSED`; `APPROVED → CLOSED`, `APPROVED → VOID`; sửa `ConfirmComment` của sao kê kỳ đã duyệt bị từ chối. `PAYOUT_SCHEDULED → PARTIALLY_PAID` được nhận | Từ chối; nhận ở T53 | Đạt |
| T55 | Ghi qua JPA (Q2) | `SettlementRunRepository.saveAndFlush`: kỳ `CALCULATED → APPROVED → PAYOUT_IN_PROGRESS`, đổi `UpdatedBy` | Nhận; `@UpdateTimestamp`, `@Version` không bị chặn; số giữ nguyên | Đạt |
| T56 | Kỳ không tồn tại (Q17) | Chèn dòng kỳ với `SettlementRunId` không có | `23503` | Đạt |

Thêm sau Q18 (REVIEW D1) và cho Q15:

| STT | Ca | Mục tiêu | Kết quả kỳ vọng | Trạng thái |
|---|---|---|---|---|
| T57–T59 | Kỳ chờ duyệt giữ nguyên bộ dòng (Q18) | Chèn sao kê vào kỳ `PENDING_APPROVAL`; chèn dòng kỳ vào kỳ `LEVEL_1_APPROVED`; xóa sao kê của kỳ `PENDING_APPROVAL` | Bị trigger từ chối | Đạt |
| T60 | Dòng kỳ không xóa (Q18, 08 §4.9) | Xóa dòng kỳ của kỳ `CALCULATED` | Bị trigger từ chối ("append-only") | Đạt |
| T61 | Version cũ trong kỳ đã duyệt (Q15) | Sao kê version 1 của kỳ version 2 đã `APPROVED` chuyển `SUPERSEDED` | Nhận, số giữ nguyên | Đạt |

Thêm sau review vòng 2 (Q19, Q20):

| STT | Ca | Mục tiêu | Kết quả kỳ vọng | Trạng thái |
|---|---|---|---|---|
| T62–T64 | Dòng kỳ vào đúng sao kê (Q19) | Gán dòng của kỳ đang mở vào sao kê đã duyệt của kỳ khác; dòng version 2 vào sao kê version 1 `SUPERSEDED`; dòng Transerco vào sao kê Metro | Bị trigger từ chối | Đạt |
| T65 | Ghi cùng lúc với duyệt (Q17, `for share`) | Kết nối A đổi kỳ sang `APPROVED` chưa commit; kết nối B chèn dòng kỳ với `lock_timeout = 500ms` | `55P03`: B phải chờ A | Đạt |
| T66, T67 | Ràng buộc `tblApprovalPolicy` (B11) | Dòng cấu hình trùng; `AppliesWhen = 'NEVER'` | `23505`, `23514` | Đạt |
| T68 | Bằng chứng giữ sao kê (B13) | Xóa sao kê còn bằng chứng | `23503` | Đạt |

**Kiểm thử đơn vị** (`ClearingEnumsTest`, U1–U9): mỗi enum có đúng các giá trị CHECK của spec. 9/9 đạt.

**Kết quả chạy** (31/10/2026, lần cuối): ba lớp kịch bản 107/107 đạt (`ClearingSchemaScenarioTest` 74, `SchemaMigrationTest` 24, `IamSeedScenarioTest` 9); unit 9/9 đạt; tổng bốn lớp 116/116; toàn bộ test của `server/` 511/511 đạt, 0 lỗi, 0 bỏ qua. Không số mong đợi nào bị sửa (TEST.md).

Mọi luật của spec đều có ca test riêng.

**Đối chiếu spec** (chép từ `.vibe/UNI-64/SPECS.md` §6):

| Spec | Mã | Ca test | Kết quả bước 4 |
|---|---|---|---|
| B1, B2 | V20 §1 | T1, T6–T8 | Đạt |
| B3–B6, B22 | V20 §2 | T9–T12 | Đạt |
| B7, B26 | V20 §3 | T31–T33, T36 | Đạt |
| B11, B12, B23 | V20 §4 | T3, T34, T36, T66, T67 | Đạt |
| B8–B10, B24 | V20 §5 | T13–T16 | Đạt |
| B13, B25 | V20 §6 | T17–T19, T68 | Đạt |
| B15 | V20 §7, ba trigger khóa | T20–T28, T49–T55 | Đạt |
| B16 | V20 §7 trigger sao kê, dòng kỳ | T29–T33, T61 | Đạt |
| B28 | V20 §7 trigger sao kê, dòng kỳ | T37 | Đạt |
| B29 | V20 §7 ba trigger khóa | T38–T41 | Đạt |
| B30 | V20 §7 ba trigger khóa | T33, T42–T47 | Đạt |
| B31 | V20 §7 `TRG_tblSettlementApproval_AppendOnly` | T48 | Đạt |
| B32 | V20 §4, §7 | T36, T56, T65 | Đạt |
| B33 | V20 §7 trigger sao kê, dòng kỳ | T57–T60 | Đạt |
| B34 | V20 §7 `unipass_settlement_line_check_statement` | T62–T64 | Đạt |
| B14 | V20 §8 | T4 | Đạt |
| B17 | `StaffSeeder` | T5, T35 | Đạt |
| B18–B21, B18a | 6 entity, 6 repository, 9 enum | T2, T34, U1–U9 | Đạt |
| B27 | `docs/database/08-revenue-clearing.md`, `srs-08` §3.1 | Đọc tài liệu | Đã ghi |

## 3.5. Các giao diện kết quả
Spec không nêu phần này. UNI-64 không có màn hình.

Kết đoạn: 68 ca kịch bản (T1–T68) và 9 ca đơn vị đều đạt, và toàn bộ 511 test server vẫn đạt trên lược đồ mới. Từ đây các task tính kỳ và duyệt kỳ có thể ghi vào sáu bảng mà không tự cài lại các luật khóa.
