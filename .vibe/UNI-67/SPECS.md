# Spec: UNI-67 — Xác nhận sao kê và tệp bằng chứng

Status: `APPROVED` (01/11/2026, `approve 1`)
Database: `docs/database/08-revenue-clearing.md` §4.10, §4.14, §5, §7, §8; `docs/database/01-iam-rbac.md` §4.4; `docs/database/02-organization-network.md`
P0: có. `tblOperatorStatement`, `tblStatementEvidence`, `tblSettlementRun`, `tblSettlementLine`, `tblPassAllocation`, `tblPassAllocationLine` đều thuộc danh sách P0 (`docs/database/00-danh-gia-va-pham-vi.md` §3 dòng 47, 51).

## 1. Behavior

Chỉ ghi câu có nguồn trích dẫn từ tài liệu đặc tả hoặc quy định dự án.

### 1.1 Xem sao kê theo phạm vi tổ chức và sản lượng theo tuyến

| # | Hành vi | Nguồn |
|---|---|---|
| B1 | Người có quyền `SETTLEMENT:READ` được xem danh sách sao kê và chi tiết sao kê. Nếu người dùng có vai trò với phạm vi `OWN_ORGANIZATION` (như `OPERATOR_ACCOUNTANT`), họ chỉ được xem sao kê của tổ chức mình (`currentOrganizationId() == statement.organizationId`). Nếu xem sao kê của tổ chức khác thì bị từ chối, HTTP 403 `UNAUTHORIZED` | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-11; docs/database/01-iam-rbac.md §4.4 dòng 385; docs/specs/kien/00-module-chia.md §1 |
| B2 | Kế toán Metro không xem được sao kê của Transerco (bị từ chối HTTP 403) | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-11 ("Kế toán tổ chức A xác nhận/xem sao kê của tổ chức B: Bị từ chối"); Task ("Kế toán Metro không xem được sao kê Transerco") |
| B3 | Người dùng có quyền `SETTLEMENT:READ` với phạm vi toàn hệ thống (`CLEARING_OPERATOR`, `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER`, `AUDITOR`) xem được sao kê của mọi tổ chức | docs/database/01-iam-rbac.md §4.4; docs/specs/kien/srs-08-bu-tru.md §1.1 |
| B4 | Màn hình/chi tiết sao kê phải hiện theo từng tuyến: số lượt lên (\(a_i\), tổng `BoardingsCount`) và tổng cự ly (\(b_i\), tổng `TotalDistanceM` quy đổi ra km) của các dòng phân bổ mà kỳ nhận, cạnh số tiền phân bổ của tuyến đó. Dữ liệu lưu trong CSDL là mét, khi trả ra màn hình/API quy đổi sang km | docs/specs/kien/srs-08-bu-tru.md UP-CLR-19, Q18; docs/database/08-revenue-clearing.md §4.10, dòng 372 |
| B5 | Mở sao kê của bài 500.000đ demo: buýt Transerco gồm 20 lượt, 50 km, số tiền 209.924đ; metro Metro gồm 10 lượt, 40 km, số tiền 290.076đ | docs/specs/kien/srs-08-bu-tru.md UP-CLR-19 kiểm tra dòng 156; docs/specs/kien/00-module-chia.md §7; docs/database/08-revenue-clearing.md §7; Task |
| B6 | Danh sách sao kê của kỳ hỗ trợ lọc theo version (`?version=`). Mặc định trả các sao kê của `RunVersion` hiện tại của kỳ | docs/specs/kien/srs-08-bu-tru.md UP-CLR-20 |
| B7 | Người xem sao kê xem được các version cũ của tổ chức mình | docs/specs/kien/srs-08-bu-tru.md UP-CLR-20 ("Người xem sao kê xem được các version cũ của tổ chức mình") |

### 1.2 Xác nhận hoặc từ chối sao kê kèm lý do

| # | Hành vi | Nguồn |
|---|---|---|
| B8 | Quyền `STATEMENT:CONFIRM` thuộc vai trò `OPERATOR_ACCOUNTANT`, với phạm vi `OWN_ORGANIZATION`: kế toán nhà vận hành chỉ được xác nhận hoặc từ chối sao kê của tổ chức mình | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-11; docs/database/01-iam-rbac.md §4.4; docs/specs/kien/srs-08-bu-tru.md UP-CLR-13 |
| B9 | Kế toán tổ chức A xác nhận hoặc từ chối sao kê của tổ chức B bị từ chối, HTTP 403 | docs/specs/kien/srs-01-dang-nhap.md UP-IAM-11 kiểm tra dòng 104 |
| B10 | Thao tác xác nhận hoặc từ chối chỉ được thực hiện khi kỳ quyết toán đang ở trạng thái `CALCULATED` và sao kê đang ở trạng thái `DRAFT` thuộc `RunVersion` hiện tại của kỳ | docs/specs/kien/srs-08-bu-tru.md §3.3; docs/database/08-revenue-clearing.md §4.10; V20 trigger `TRG_tblOperatorStatement_Lock` |
| B11 | Khi kế toán xác nhận (`CONFIRMED`): sao kê chuyển trạng thái `CONFIRMED`, ghi nhận `ConfirmedBy = currentUserId`, `ConfirmedAt = now`, `ConfirmComment` (tùy chọn) | docs/database/08-revenue-clearing.md §4.10; docs/specs/kien/srs-08-bu-tru.md UP-CLR-13 |
| B12 | Khi kế toán từ chối (`DISPUTED`): bắt buộc phải ghi lý do (`ConfirmComment` không được rỗng, tối đa 500 ký tự). Sao kê chuyển trạng thái `DISPUTED`, ghi nhận `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-13; docs/database/08-revenue-clearing.md §4.10; V11/V20 ràng buộc `CK_tblOperatorStatement_DisputeReason` |
| B13 | Khi có ít nhất một sao kê bị từ chối (`DISPUTED`), kỳ quyết toán vẫn đứng ở trạng thái `CALCULATED`, không thể trình duyệt (`PENDING_APPROVAL`), cho đến khi người lập tính lại | docs/specs/kien/srs-08-bu-tru.md UP-CLR-14, Q98; docs/specs/kien/00-module-chia.md §1 |
| B14 | Kỳ chỉ được trình duyệt (`CALCULATED → PENDING_APPROVAL`) khi mọi sao kê của `RunVersion` hiện tại đã `CONFIRMED`. Trình duyệt khi còn sao kê chưa xác nhận hoặc có sao kê `DISPUTED` thì bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-14, kiểm tra dòng 151, 152 |

### 1.3 Tính lại kỳ quyết toán

| # | Hành vi | Nguồn |
|---|---|---|
| B15 | Thao tác tính lại kỳ chỉ do người tạo kỳ (`run.getCreatedBy() == caller`) thực hiện với quyền `SETTLEMENT:RUN` (`CLEARING_OPERATOR`) | docs/specs/kien/srs-08-bu-tru.md §3.3; docs/database/08-revenue-clearing.md §4.8 |
| B16 | Tính lại được phép khi kỳ đang ở trạng thái `CALCULATED` (đặc biệt khi có sao kê `DISPUTED`) hoặc `REJECTED` (khi bị cấp duyệt từ chối theo Q84) | docs/specs/kien/srs-08-bu-tru.md §3.3 máy trạng thái dòng 126, 132; UP-CLR-14, UP-CLR-22 |
| B17 | Khi tính lại trong một giao dịch: `RunVersion` của kỳ tăng thêm 1 (`RunVersion + 1`); mọi sao kê của version cũ chuyển sang `SUPERSEDED`; các dòng kỳ của version cũ giữ nguyên không sửa, không xóa; tệp bằng chứng của version cũ giữ nguyên | docs/specs/kien/srs-08-bu-tru.md UP-CLR-14, UP-CLR-20; docs/database/08-revenue-clearing.md §4.8, §4.10, §4.14; V20 trigger `TRG_tblSettlementRun_Lock`, `TRG_tblOperatorStatement_Lock`, `TRG_tblSettlementLine_Lock` |
| B18 | Hệ thống tạo bộ sao kê mới ở trạng thái `DRAFT` với `RunVersion` mới, số sao kê `<RunNo>-<OrganizationCode>-V<RunVersion mới>` (ví dụ `CLR-20261001-001-TRANSERCO-V2`), và các dòng kỳ mới cho version mới | docs/specs/kien/srs-08-bu-tru.md UP-CLR-14, UP-CLR-20, UP-CLR-23; docs/database/08-revenue-clearing.md §4.10 |
| B19 | Cập nhật lại các tổng của kỳ, tính lại `InputDataHash` theo tập phân bổ và chuyến mới, cập nhật `CalculatedAt`, kỳ ở trạng thái `CALCULATED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-21, §3.3; docs/database/08-revenue-clearing.md §4.8 |
| B20 | Sao kê và dòng kỳ của version cũ giữ nguyên số tiền, sản lượng, người xác nhận/từ chối, thời điểm và lý do. Không sửa, không xóa. Sửa số tiền của sao kê `SUPERSEDED` bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-20, kiểm tra dòng 157, 158; V20 trigger `TRG_tblOperatorStatement_Lock` |

### 1.4 Quản lý tệp bằng chứng đính kèm

| # | Hành vi | Nguồn |
|---|---|---|
| B21 | Khi từ chối sao kê, kế toán nhà vận hành có thể đính kèm tệp làm bằng chứng. Đính kèm là tùy chọn, không bắt buộc | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94d; docs/database/08-revenue-clearing.md §4.14 |
| B22 | Chỉ chấp nhận các loại tệp: PDF (`application/pdf`), PNG (`image/png`), JPG/JPEG (`image/jpeg`). Tệp `.docx` hoặc các loại khác bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29; docs/database/08-revenue-clearing.md §4.14; V20 `CK_tblStatementEvidence_ContentType`; Task |
| B23 | Dung lượng tối đa mỗi tệp là 5 MB (5.242.880 bytes). Tệp 0 byte hoặc tệp > 5 MB (ví dụ tệp 6 MB) bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29; docs/database/08-revenue-clearing.md §4.14; V20 `CK_tblStatementEvidence_Size`; Task |
| B24 | Tối đa 5 tệp bằng chứng cho một sao kê. Tải lên tệp thứ 6 bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29; docs/database/08-revenue-clearing.md §4.14 mục 1; Task |
| B25 | Các giới hạn dung lượng và số tệp đọc từ biến môi trường `.env` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94c; docs/database/08-revenue-clearing.md §4.14 |
| B26 | Tệp thật lưu trên kho đối tượng Supabase Storage, cấu hình URL, API Key và bucket qua `.env`, đi qua interface lưu trữ `EvidenceStorage` (cập nhật 01/11/2026 theo yêu cầu người dùng) | docs/specs/kien/srs-08-bu-tru.md Q94b; docs/database/08-revenue-clearing.md §4.14 luật 5 |
| B27 | Hệ thống tính mã băm SHA-256 của tệp và lưu vào cột `Sha256` của `tblStatementEvidence` để chống sửa đổi | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29; docs/database/08-revenue-clearing.md §4.14 |
| B28 | Chỉ kế toán của tổ chức sở hữu sao kê mới được tải lên tệp bằng chứng, và chỉ tải lên được khi sao kê đang ở trạng thái `DRAFT` (trước khi gửi quyết định từ chối) | docs/database/08-revenue-clearing.md §4.14 luật 2; docs/specs/kien/srs-08-bu-tru.md UP-CLR-29 |
| B29 | Trong lúc sao kê còn `DRAFT`, kế toán được phép xóa tệp bằng chứng đã tải lên | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29 |
| B30 | Sau khi sao kê đã chuyển `DISPUTED` (hoặc `CONFIRMED`, `SUPERSEDED`): không xóa, không thay tệp. Yêu cầu xóa hoặc thay tệp bị từ chối | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, kiểm tra dòng 165; docs/database/08-revenue-clearing.md §4.14 luật 3 |
| B31 | Tệp bằng chứng gắn theo version của sao kê và giữ nguyên khi sao kê chuyển `SUPERSEDED` | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29; docs/database/08-revenue-clearing.md §4.14 luật 3 |
| B32 | Người có quyền `SETTLEMENT:READ` đúng phạm vi tổ chức được xem danh sách và tải xuống tệp bằng chứng. Kế toán Metro tải tệp của sao kê Transerco bị từ chối, HTTP 403 | docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, kiểm tra dòng 166; docs/database/08-revenue-clearing.md §4.14 luật 4; Task |

### 1.5 API endpoints

| # | Endpoint | Method | Quyền / Phạm vi | Mô tả |
|---|---|---|---|---|
| B33 | `/settlement-runs/{settlementRunId}/statements` | GET | `SETTLEMENT:READ` | Danh sách sao kê của kỳ theo `?version=` (mặc định version hiện tại). Lọc theo tổ chức nếu người gọi có phạm vi `OWN_ORGANIZATION` |
| B34 | `/operator-statements/{operatorStatementId}` | GET | `SETTLEMENT:READ` (đúng phạm vi) | Chi tiết sao kê: thông tin chung, sản lượng theo tuyến (\(a_i\), \(b_i\), tiền), danh sách tệp bằng chứng |
| B35 | `/operator-statements/{operatorStatementId}/confirm` | POST | `STATEMENT:CONFIRM` (`OWN_ORGANIZATION`) | Xác nhận sao kê (khi sao kê `DRAFT`, kỳ `CALCULATED`) |
| B36 | `/operator-statements/{operatorStatementId}/dispute` | POST | `STATEMENT:CONFIRM` (`OWN_ORGANIZATION`) | Từ chối sao kê kèm lý do `confirmComment` (bắt buộc) |
| B37 | `/settlement-runs/{settlementRunId}/recalculations` | POST | `SETTLEMENT:RUN` (chỉ người tạo kỳ) | Tính lại kỳ: tăng `RunVersion`, bộ cũ `SUPERSEDED`, tạo bộ mới `DRAFT` |
| B38 | `/operator-statements/{operatorStatementId}/evidence` | POST | `STATEMENT:CONFIRM` (`OWN_ORGANIZATION`) | Tải lên tệp bằng chứng (multipart/form-data), chỉ khi sao kê `DRAFT` |
| B39 | `/operator-statements/{operatorStatementId}/evidence/{evidenceId}/download` | GET | `SETTLEMENT:READ` (đúng phạm vi) | Tải xuống tệp bằng chứng |
| B40 | `/operator-statements/{operatorStatementId}/evidence/{evidenceId}` | DELETE | `STATEMENT:CONFIRM` (`OWN_ORGANIZATION`) | Xóa tệp bằng chứng, chỉ khi sao kê `DRAFT` |

## 2. Out of scope

- Trình duyệt và phê duyệt 2 cấp của Trung tâm QL&ĐH, Sở Xây dựng, Sở Tài chính (`PENDING_APPROVAL → LEVEL_1_APPROVED → APPROVED`): nhiệm vụ của task phê duyệt kế tiếp.
- Màn hình giao diện (frontend): task này chỉ làm phần backend Spring Boot.
- Lưu trữ trên Amazon S3 / Google Cloud Storage: P0 dùng Supabase Storage qua interface `EvidenceStorage` theo yêu cầu người dùng (Q94b).
- Khấu trừ, tiền mặt, trợ giá (UP-CLR-18, Q11): tiếp tục giữ 0 ở P0.
- Sửa số tiền đã chốt của hai bài demo 300.000đ (216.585 + 83.415) và 500.000đ (209.924 + 290.076).

## 3. Data

Các bảng và cột đọc/ghi (tất cả đều đã có sẵn trong migration V11, V17, V20, không thêm migration mới):

- `tblOperatorStatement`:
  - Đọc/Ghi: `OperatorStatementId`, `SettlementRunId`, `RunVersion`, `OrganizationId`, `StatementNo`, `GrossRevenueVnd`, `SubsidyRevenueVnd`, `CashCollectedVnd`, `DeductionVnd`, `NetPayableVnd`, `Status`, `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`, `CreatedAt`, `CreatedBy`, `UpdatedAt`, `UpdatedBy`, `RowVersion`.
- `tblStatementEvidence`:
  - Đọc/Ghi: `StatementEvidenceId`, `OperatorStatementId`, `RunVersion`, `FileName`, `ContentType`, `SizeBytes`, `StorageKey`, `Sha256`, `UploadedBy`, `UploadedAt`, `CreatedAt`.
- `tblSettlementRun`:
  - Đọc/Ghi: `SettlementRunId`, `RunNo`, `RunVersion`, `Status`, `InputDataHash`, `TotalGrossRevenueVnd`, `TotalNetPayableVnd`, `CalculatedAt`, `UpdatedBy`, `UpdatedAt`.
- `tblSettlementLine`:
  - Đọc/Ghi: các dòng của version mới khi tính lại. Version cũ giữ nguyên.
- `tblPassAllocation`, `tblPassAllocationLine`:
  - Đọc: `PassAllocationId`, `RouteId`, `OrganizationId`, `ModeId`, `BoardingsCount`, `TotalDistanceM`, `AllocatedAmountVnd`.
- `tblOrganization`, `tblRoute`:
  - Đọc: mã và tên đơn vị, mã tuyến.
- `tblStaff`, `tblUserAccount`:
  - Đọc: xác thực người dùng, lấy `OrganizationId` của nhân viên.

## 4. Questions

| # | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | srs-08 UP-CLR-13, 08 §4.10 | API xác nhận và từ chối sao kê thiết kế thế nào? (A) Hai endpoint riêng biệt: `POST /operator-statements/{id}/confirm` (ghi nhận CONFIRMED, comment tùy chọn) và `POST /operator-statements/{id}/dispute` (ghi nhận DISPUTED, lý do bắt buộc). (B) Một endpoint `POST /operator-statements/{id}/confirmations` nhận body `{ "action": "CONFIRM" | "DISPUTE", "comment": "..." }`. Đề xuất: chọn A. | Duyệt đề xuất (A): Hai endpoint riêng biệt `POST /operator-statements/{id}/confirm` và `POST /operator-statements/{id}/dispute` |
| Q2 | srs-08 UP-CLR-14, 20; 08 §4.8 | API tính lại kỳ quyết toán (`RunVersion + 1`): (A) Endpoint riêng `POST /settlement-runs/{settlementRunId}/recalculations` (chỉ gọi được khi kỳ ở CALCULATED hoặc REJECTED, người gọi là người tạo kỳ). (B) Dùng lại endpoint `POST /settlement-runs/{settlementRunId}/calculations` (tự động phân biệt: nếu DRAFT thì tính lần đầu, nếu CALCULATED/REJECTED thì tính lại tăng version). Đề xuất: chọn A để rõ nghĩa nghiệp vụ và phân định lỗi rõ ràng. | Duyệt đề xuất (A): Endpoint riêng `POST /settlement-runs/{settlementRunId}/recalculations` |
| Q3 | srs-08 Q94b, c, 08 §4.14 | Tên các biến môi trường cho tệp bằng chứng trong `.env`: Yêu cầu người dùng (01/11/2026): lưu trên Supabase Storage. Cấu hình gồm `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET` (mặc định `evidence`), kèm `EVIDENCE_MAX_FILE_SIZE_BYTES` (`5242880` = 5 MB), `EVIDENCE_MAX_FILES_PER_STATEMENT` (`5`). | Người dùng yêu cầu lưu trữ Supabase Storage: `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET` (mặc định `evidence`), `EVIDENCE_MAX_FILE_SIZE_BYTES` (5242880), `EVIDENCE_MAX_FILES_PER_STATEMENT` (5) |
| Q4 | srs-08 UP-CLR-29, Task | Mã lỗi khi tệp bằng chứng vi phạm kiểm tra (tệp > 5 MB như tệp 6 MB, sai định dạng như .docx, vượt quá 5 tệp như tệp thứ 6): (A) Trả về HTTP 400 Bad Request kèm các mã lỗi tương ứng `EVIDENCE_FILE_SIZE_EXCEEDED`, `EVIDENCE_FILE_TYPE_UNSUPPORTED`, `EVIDENCE_FILE_COUNT_EXCEEDED`. (B) Trả về HTTP 422 Unprocessable Entity. Đề xuất: chọn A (HTTP 400 theo chuẩn REST cho kiểm tra tính hợp lệ của tệp tải lên). | Duyệt đề xuất (A): HTTP 400 Bad Request kèm các ErrorCode chi tiết |
| Q5 | srs-08 UP-CLR-19, Q18 | Cấu trúc dữ liệu sản lượng tuyến trên chi tiết sao kê: Trả về danh sách tuyến gồm `routeId`, `routeCode`, `modeId`, `boardingsCount` (số lượt lên, a_i), `totalDistanceM` (mét), `totalDistanceKm` (Double hoặc BigDecimal làm tròn 2 chữ số thập phân, ví dụ 50.0 km, 40.0 km), `amountVnd` (số tiền phân bổ). Duyệt cấu trúc này hay có điều chỉnh? | Duyệt đề xuất: Trả về `routeId`, `routeCode`, `modeId`, `boardingsCount`, `totalDistanceM`, `totalDistanceKm`, `amountVnd` |

## 5. References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring Web Multipart | library / framework | https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart.html | conventions approved | Dùng sẵn trong Spring Boot |
| JDK MessageDigest SHA-256 | standard library | https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html | conventions approved | Dùng JDK 21 có sẵn |

## 6. Đối chiếu spec

Trạng thái: `KHỚP SPEC`

| Mục | Yêu cầu | Thực tế | Đánh giá |
|---|---|---|---|
| 1.1 | Xem sao kê theo phạm vi tổ chức và sản lượng tuyến (UP-CLR-19, UP-IAM-11) | `OperatorStatementController.getStatement`, `SettlementRunController.listStatements`, `PassAllocationJdbcRepository.findRouteBreakdownForRunAndOrganization`. Kế toán Metro bị chặn xem Transerco (403), FMC xem được cả 2. Bài 500k: buýt 20 lượt, 50 km, 209.924đ; metro 10 lượt, 40 km, 290.076đ. | KHỚP SPEC (T1, T2, T3, T4, T5, T6, U15, U16) |
| 1.2 | Xác nhận hoặc từ chối sao kê kèm lý do (UP-CLR-13, UP-CLR-14) | `confirmStatement` chuyển sang CONFIRMED; `disputeStatement` chuyển sang DISPUTED, bắt buộc có lý do tối đa 500 ký tự (comment rỗng bị từ chối 400). Khi có sao kê bị từ chối, kỳ dừng ở CALCULATED. | KHỚP SPEC (T13, T14, T22, T23, T24, U13, U14) |
| 1.3 | Tính lại kỳ quyết toán (UP-CLR-14, UP-CLR-20) | `SettlementRunServiceImpl.recalculateRun`, `POST /settlement-runs/{id}/recalculations`. Chỉ maker được tính lại (người khác 403). `RunVersion` tăng 1, bản ghi cũ sang `SUPERSEDED`, tạo bản ghi V2 ở `DRAFT`. Xem lại được V1 qua `version=1`. | KHỚP SPEC (T19, T20, T21, U17) |
| 1.4 | Quản lý tệp bằng chứng trên Supabase Storage, kiểm tra giới hạn (UP-CLR-29) | `SupabaseEvidenceStorage`, `EvidenceValidator`. Chặn tệp 6 MB (400), tệp `.docx` (400), tệp thứ 6 (400), tệp rỗng (400). Tính và lưu Sha256 hex 64 ký tự. Tải lên/xóa khi DRAFT; khóa xóa sau khi DISPUTED (409). Kế toán Metro không tải được tệp Transerco (403). | KHỚP SPEC (T7, T8, T9, T10, T11, T12, T15, T16, T17, T18, T25, U1–U17, S1–S7) |
| 1.5 | API endpoints và phân quyền (UP-IAM-11, UP-CLR-13, 14, 19, 20, 29) | Đầy đủ OpenAPI documentation, phân quyền `SETTLEMENT:READ`, `STATEMENT:CONFIRM`, `SETTLEMENT:RUN`, kiểm tra dữ liệu theo `OWN_ORGANIZATION`. | KHỚP SPEC (T1–T25) |

