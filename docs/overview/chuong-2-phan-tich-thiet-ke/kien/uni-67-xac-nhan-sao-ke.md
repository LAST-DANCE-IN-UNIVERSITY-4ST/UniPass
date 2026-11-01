Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: `.vibe/UNI-67/SPECS.md`, `.vibe/UNI-67/PLAN.md`, `docs/database/08-revenue-clearing.md` §4.10, §4.12, §6, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-13, 14, 19, 20, 29, `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-11

# Chương 2 — Phân tích và thiết kế xác nhận sao kê và tệp bằng chứng

## 2.1. Yêu cầu chức năng

| Ca sử dụng | Tác nhân | Yêu cầu nghiệp vụ |
|---|---|---|
| Tra cứu danh sách sao kê theo kỳ | Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`), Cán bộ bù trừ (`CLEARING_OPERATOR`) | UP-CLR-19, UP-CLR-20, UP-IAM-11: Lọc theo tổ chức đối với nhà vận hành, xem tất cả đối với FMC; hỗ trợ tra cứu phiên bản cũ qua tham số `version`. |
| Xem chi tiết sao kê kèm phân rã tuyến | Kế toán nhà vận hành, Cán bộ bù trừ | UP-CLR-19, UP-IAM-11: Hiển thị sản lượng theo tuyến (lượt đi, cự ly m/km, số tiền phân bổ); kiểm tra quyền sở hữu tổ chức. |
| Xác nhận sao kê (`confirm`) | Kế toán nhà vận hành | UP-CLR-13, UP-IAM-11: Chuyển sao kê sang `CONFIRMED`, ghi nhận thông tin người duyệt và ghi chú. |
| Từ chối/tranh chấp sao kê (`dispute`) | Kế toán nhà vận hành | UP-CLR-13, UP-CLR-14: Bắt buộc cung cấp lý do tranh chấp; chuyển sao kê sang `DISPUTED`; kỳ đứng ở `CALCULATED`. |
| Tính lại kỳ bù trừ (`recalculate`) | Người tạo kỳ (`CLEARING_OPERATOR`, maker) | UP-CLR-14, UP-CLR-20: Tăng `RunVersion`, chuyển bản ghi cũ sang `SUPERSEDED`, sinh bản ghi mới ở `DRAFT`. |
| Tải lên tệp chứng từ bằng chứng | Kế toán nhà vận hành | UP-CLR-29: Kiểm tra định dạng (PDF/PNG/JPG), kích thước (<= 5 MB), số lượng (<= 5 tệp/sao kê), tính SHA-256; chỉ tải khi sao kê còn `DRAFT`. |
| Tải xuống tệp bằng chứng | Kế toán nhà vận hành cùng tổ chức, Cán bộ bù trừ | UP-CLR-29, UP-IAM-11: Trả về file stream nhị phân; chặn kế toán tổ chức khác (403 `UNAUTHORIZED`). |
| Xóa tệp bằng chứng | Kế toán nhà vận hành | UP-CLR-29: Chỉ cho phép xóa khi sao kê ở trạng thái `DRAFT`; sau khi đã gửi xác nhận/từ chối thì khóa vĩnh viễn (409 Conflict). |

## 2.2. Xác định yêu cầu

### 2.2.1. Quy tắc nghiệp vụ

| Quy tắc | Nguồn |
|---|---|
| Quyền `STATEMENT:CONFIRM` thuộc `OPERATOR_ACCOUNTANT` với phạm vi `OWN_ORGANIZATION`: kế toán tổ chức này không được xem, tải chứng từ hoặc xác nhận/từ chối sao kê của tổ chức khác | UP-IAM-11, srs-01 §3.3 |
| Cán bộ điều hành bù trừ FMC (`CLEARING_OPERATOR`) và cơ quan quản lý (`DataScope = ALL`) xem được toàn bộ sao kê của mọi tổ chức trong kỳ | 01 §4.2, 08 §4.10, B3 |
| Chi tiết sao kê gồm danh sách các tuyến (`StatementRouteItemResponse`): `RouteCode`, `RouteName`, `ModeId`, `ModeName`, `BoardingsCount`, `TotalDistanceM`, `TotalDistanceKm` (làm tròn 1 chữ số thập phân), `AmountVnd` | srs-08 UP-CLR-19, 08 §4.10 dòng 372, B4, B5 |
| Bài toán số liệu demo 500.000đ: Buýt Transerco đạt 20 lượt, 50.000 m (50,0 km), 209.924 VND; Metro đạt 10 lượt, 40.000 m (40,0 km), 290.076 VND | Locked figures, Task UNI-67, B4, B5 |
| Xác nhận sao kê chuyển trạng thái sang `CONFIRMED`, chỉ thực hiện khi sao kê và kỳ đều ở phiên bản hiện tại và sao kê đang `DRAFT` | UP-CLR-13, B10, B11 |
| Từ chối sao kê chuyển trạng thái sang `DISPUTED`, bắt buộc có lý do từ chối (tối đa 500 ký tự); nếu để trống thì trả về HTTP 400 Bad Request (`STATEMENT_DISPUTE_REASON_REQUIRED`) | UP-CLR-13, B12 |
| Kỳ bù trừ có ít nhất một sao kê bị `DISPUTED` thì kỳ phải dừng ở `CALCULATED`, không cho phép trình duyệt cấp 1 | UP-CLR-13, UP-CLR-14, B13 |
| Tính lại kỳ: Chỉ người tạo kỳ (`maker`, tài khoản `CLEARING_OPERATOR`) mới được kích hoạt, gọi bởi người khác bị từ chối 403 `SETTLEMENT_RUN_NOT_MAKER`. Kỳ phải ở `CALCULATED` hoặc `REJECTED` | UP-CLR-14, B15, B16 |
| Khi tính lại, `RunVersion` tăng 1; sao kê và dòng quyết toán phiên cũ chuyển sang `SUPERSEDED`; hệ thống sinh bộ sao kê mới ở `DRAFT` | UP-CLR-14, UP-CLR-20, B17, B18 |
| Tệp bằng chứng chỉ chấp nhận `application/pdf`, `image/png`, `image/jpeg` (từ chối tệp `.docx`, `.txt` với 400 `EVIDENCE_FILE_TYPE_UNSUPPORTED`) | UP-CLR-29, B22, V20 trigger |
| Dung lượng tệp tối đa 5.242.880 bytes (5 MB), tệp vượt quá bị từ chối với 400 `EVIDENCE_FILE_SIZE_EXCEEDED`; tệp 0 byte bị từ chối 400 `EVIDENCE_FILE_EMPTY` | UP-CLR-29, B23, V20 trigger |
| Số lượng tệp bằng chứng tối đa là 5 tệp cho mỗi bản sao kê, tệp thứ 6 bị từ chối với 400 `EVIDENCE_FILE_COUNT_EXCEEDED` | UP-CLR-29, B24 |
| Lưu mã băm SHA-256 hex 64 ký tự của nội dung tệp vào cột `Sha256` trong `tblStatementEvidence` | UP-CLR-29, B27 |
| Tệp bằng chứng chỉ được xóa khi sao kê ở trạng thái `DRAFT`; khi sao kê đã `CONFIRMED` hoặc `DISPUTED`, lệnh xóa bị từ chối 409 `EVIDENCE_LOCKED_AFTER_DISPUTE` | UP-CLR-29, B29, B30 |

### 2.2.2. Yêu cầu hệ thống

- Toàn bộ các thao tác nghiệp vụ xác nhận, từ chối, tải/xóa tệp và tính lại đều được bọc trong giao dịch cơ sở dữ liệu `@Transactional`.
- Cơ chế lưu trữ trừu tượng thông qua interface `EvidenceStorage` và bản triển khai `SupabaseEvidenceStorage` giúp việc lưu trữ tệp trên Supabase Storage REST API độc lập với logic nghiệp vụ, đồng thời cho phép dọn sạch tệp đối tượng trên cloud khi xóa chứng từ.
- Kiểm soát phân quyền khai báo tường minh qua `@PreAuthorize` kết hợp bộ lọc logic tầng dịch vụ dựa trên `CurrentUserService.currentOrganizationId()` và trạng thái `IsSettlementParty` của tổ chức.

## 2.3. Phân tích

### 2.3.1. Phân tích tĩnh

```mermaid
erDiagram
  tblSettlementRun ||--o{ tblOperatorStatement : "quản lý các phiên bản sao kê"
  tblOperatorStatement ||--o{ tblStatementEvidence : "đính kèm tệp chứng từ"
  tblOperatorStatement ||--o{ tblSettlementLine : "tập hợp các dòng phân bổ"
  tblOrganization ||--o{ tblOperatorStatement : "đơn vị thụ hưởng sao kê"

  tblOperatorStatement {
    uuid OperatorStatementId PK
    uuid SettlementRunId FK
    smallint RunVersion
    int OrganizationId FK
    varchar StatementNo
    bigint GrossRevenueVnd
    bigint NetPayableVnd
    varchar Status
    uuid ConfirmedBy
    timestamptz ConfirmedAt
    text ConfirmComment
  }

  tblStatementEvidence {
    uuid StatementEvidenceId PK
    uuid OperatorStatementId FK
    smallint RunVersion
    varchar FileName
    varchar ContentType
    bigint SizeBytes
    varchar Sha256
    varchar StoragePath
    uuid UploadedBy
    timestamptz UploadedAt
  }
```

### 2.3.2. Phân tích động

```mermaid
sequenceDiagram
  actor Acc as Kế toán Transerco
  participant C as OperatorStatementController
  participant S as OperatorStatementServiceImpl
  participant V as EvidenceValidator
  participant St as SupabaseEvidenceStorage
  participant DB as PostgreSQL (V20)

  Note over Acc,DB: Quy trình tải tệp chứng từ khi sao kê DRAFT
  Acc->>C: POST /operator-statements/{id}/evidence (file PDF 100KB)
  C->>S: uploadEvidence(id, file)
  S->>DB: findStatement(id), checkOrganizationWriteAccess
  S->>V: validateContentType, validateSize, validateCount
  S->>V: sha256(bytes)
  S->>St: store(id, fileName, bytes)
  St-->>S: storageRelativePath
  S->>DB: insert tblStatementEvidence
  S-->>C: StatementEvidenceResponse (201 Created)

  Note over Acc,DB: Quy trình từ chối sao kê kèm lý do tranh chấp
  Acc->>C: POST /operator-statements/{id}/dispute {"comment": "Lệch sản lượng"}
  C->>S: disputeStatement(id, request)
  S->>DB: update tblOperatorStatement SET Status='DISPUTED', ConfirmComment=...
  S-->>C: StatementDetailResponse (200 OK)
```

## 2.4. Thiết kế

### 2.4.1. Xây dựng mô hình lớp thiết kế (Design Class Diagram)

- **Controllers:**
  - `OperatorStatementController`: Quản lý các endpoint tra cứu chi tiết sao kê (`GET /{id}`), xác nhận (`POST /{id}/confirm`), từ chối (`POST /{id}/dispute`), tải lên/tải xuống/xóa tệp chứng từ (`POST|GET|DELETE /{id}/evidence/...`).
  - `SettlementRunController`: Bổ sung endpoint tra cứu danh sách sao kê theo phiên bản (`GET /{id}/statements?version=`) và endpoint kích hoạt tính lại kỳ (`POST /{id}/recalculations`).
- **Services:**
  - `OperatorStatementService` & `OperatorStatementServiceImpl`: Thực thi toàn bộ quy trình nghiệp vụ đối soát sao kê, kiểm soát RBAC theo tổ chức và quản lý vòng đời tệp chứng từ.
  - `SettlementRunService` & `SettlementRunServiceImpl`: Bổ sung phương thức `recalculateRun` và `listStatements`.
  - `EvidenceStorage` & `SupabaseEvidenceStorage`: Xử lý lưu trữ, tải xuống và xóa tệp chứng từ trên kho đối tượng Supabase Storage qua REST API (trong kiểm thử scenario sử dụng test bean `InMemoryEvidenceStorage` không chạm ổ đĩa).
- **Calculator:**
  - `EvidenceValidator`: Lớp tính toán thuần túy (no I/O) thực hiện kiểm tra MIME type, kiểm tra dung lượng, giới hạn số lượng tệp, tính băm SHA-256 và quy đổi cự ly từ mét sang km.
- **DTOs:**
  - Request: `ConfirmStatementRequest`, `DisputeStatementRequest`.
  - Response: `StatementDetailResponse`, `StatementRouteItemResponse`, `StatementEvidenceResponse`, `DownloadedEvidence`, `OperatorStatementResponse`.

### 2.4.2. Xây dựng lược đồ cơ sở dữ liệu

- Sử dụng các bảng đã được di trú bởi Flyway migration `V20__clearing_approval.sql`:
  - `tblOperatorStatement`: Khóa chính `OperatorStatementId` (UUID), các trường theo dõi xác nhận `ConfirmedBy` (UUID), `ConfirmedAt` (timestamptz), `ConfirmComment` (text). Ràng buộc trigger `TRG_tblOperatorStatement_Lock` bảo vệ trạng thái sao kê.
  - `tblStatementEvidence`: Khóa chính `StatementEvidenceId` (UUID), khóa ngoại `OperatorStatementId` tham chiếu tới sao kê. Ràng buộc kiểm tra `CK_tblStatementEvidence_Size` (`SizeBytes <= 5242880`) và `CK_tblStatementEvidence_ContentType` (`in ('application/pdf', 'image/png', 'image/jpeg')`).
  - `tblSettlementLine`: Lưu các dòng quyết toán tương ứng của từng tổ chức, ràng buộc trigger `TRG_tblSettlementLine_Lock`.

Kết đoạn: Thiết kế của UNI-67 kết hợp chặt chẽ giữa mô hình bảo mật dữ liệu theo phạm vi tổ chức (RBAC data scope), kiểm soát tính toàn vẹn chứng từ số và cơ chế chuyển đổi trạng thái giao dịch an toàn, đáp ứng trọn vẹn yêu cầu vận hành của mạng lưới giao thông công cộng liên thông.

