# Plan: UNI-67 — Xác nhận sao kê và tệp bằng chứng

Trạng thái: `DRAFT`
Framework: Spring Boot 3.4 (`server/`)
Quy ước: `.cursor/rules/unipass-spring-boot.mdc`, `unipass-clean-code`, `unipass-api-docs`, `unipass-unit-test`

## 1. Nguồn và căn cứ

- Spec: `.vibe/UNI-67/SPECS.md` (`APPROVED`, Q1–Q5 duyệt)
- Yêu cầu: UP-CLR-13, 14, 19, 20, 29, UP-IAM-11
- Thiết kế CSDL: `docs/database/08-revenue-clearing.md` §4.10, §4.14, §5, §7, §8; `docs/database/01-iam-rbac.md` §4.4; `V20__clearing_approval.sql`
- Không thêm migration mới. Toàn bộ bảng, cột, khóa ngoại, ràng buộc CHECK và trigger đã có ở V20.

## 2. Thiết kế hàm và lớp nghiệp vụ

### 2.1 Interface lưu trữ tệp: `EvidenceStorage`

- `String store(String key, InputStream inputStream, long sizeBytes, String contentType)`
  - Input: khóa lưu trữ tương đối (VD: `evidence/<statementId>/<uuid>_<filename>`), luồng dữ liệu, dung lượng, loại tệp.
  - Output: `StorageKey` đã ghi.
  - Error: `AppException(ErrorCode.UNCATEGORIZED_EXCEPTION)` khi lỗi I/O.
- `Resource loadAsResource(String key)`
  - Input: `StorageKey`.
  - Output: `org.springframework.core.io.Resource` để truyền vào response tải xuống.
  - Error: `AppException(ErrorCode.EVIDENCE_NOT_FOUND)` khi không tìm thấy tệp trên đĩa.
- `void delete(String key)`
  - Input: `StorageKey`.
  - Xóa tệp trên đĩa nếu tồn tại.
- `boolean exists(String key)`
  - Kiểm tra tệp tồn tại.

### 2.2 Triển khai lưu trữ trên Supabase Storage: `SupabaseEvidenceStorage`

- Giao tiếp với Supabase Storage REST API qua Java `HttpClient` hoặc `RestClient` (không thêm thư viện phụ thuộc mới).
- Sử dụng biến môi trường `SUPABASE_URL`, `SUPABASE_KEY` (hoặc `SUPABASE_SERVICE_ROLE_KEY`), `SUPABASE_STORAGE_BUCKET` (mặc định `evidence`).
- Phương thức `store`: gọi API `POST /storage/v1/object/{bucket}/{key}` tải lên nội dung nhị phân với header Content-Type.
- Phương thức `loadAsResource`: gọi API `GET /storage/v1/object/authenticated/{bucket}/{key}` tải về `ByteArrayResource`.
- Phương thức `delete`: gọi API `DELETE /storage/v1/object/{bucket}/{key}`.
- Phương thức `exists`: gọi API `GET /storage/v1/object/info/{bucket}/{key}`.
- Bản `InMemoryEvidenceStorage` trong test runner cho kiểm thử độc lập không phụ thuộc mạng.

### 2.3 Bộ kiểm tra tệp: `EvidenceValidator`

- Lớp tiện ích thuần không I/O (`service/calculator/EvidenceValidator.java` hoặc `validator/`):
  - `validateContentType(String contentType, String fileName)`: chỉ cho phép `application/pdf`, `image/png`, `image/jpeg`. Khác ném `EVIDENCE_FILE_TYPE_UNSUPPORTED`.
  - `validateSize(long sizeBytes, long maxSizeBytes)`: `sizeBytes > 0` và `<= maxSizeBytes` (mặc định 5 MB). Vi phạm ném `EVIDENCE_FILE_EMPTY` hoặc `EVIDENCE_FILE_SIZE_EXCEEDED`.
  - `validateCount(long currentCount, int maxFiles)`: `currentCount < maxFiles` (mặc định 5). Đã đủ 5 mà tải thêm ném `EVIDENCE_FILE_COUNT_EXCEEDED`.
  - `String sha256(byte[] content)`: tính mã SHA-256 dạng hex 64 ký tự bằng `MessageDigest.getInstance("SHA-256")`.

### 2.4 Service sao kê: `OperatorStatementService`

- `StatementDetailResponse getStatement(UUID operatorStatementId)`
  - Kiểm tra quyền `SETTLEMENT:READ`. Nếu người gọi có vai trò với phạm vi `OWN_ORGANIZATION` (`OPERATOR_ACCOUNTANT`), kiểm tra `statement.getOrganizationId().equals(currentUserService.currentOrganizationId())`. Nếu khác ném `AppException(ErrorCode.UNAUTHORIZED)`.
  - Đọc thông tin sao kê, sản lượng tuyến (\(a_i\), \(b_i\), tiền phân bổ), danh sách tệp bằng chứng.
- `StatementDetailResponse confirmStatement(UUID operatorStatementId, ConfirmStatementRequest request)`
  - Quyền `STATEMENT:CONFIRM`, phạm vi `OWN_ORGANIZATION`.
  - Kiểm tra kỳ đang `CALCULATED`, sao kê đang `DRAFT` ở `RunVersion` hiện tại của kỳ.
  - Cập nhật `Status = CONFIRMED`, `ConfirmedBy = caller`, `ConfirmedAt = now`, `ConfirmComment`.
- `StatementDetailResponse disputeStatement(UUID operatorStatementId, DisputeStatementRequest request)`
  - Quyền `STATEMENT:CONFIRM`, phạm vi `OWN_ORGANIZATION`.
  - `ConfirmComment` bắt buộc, tối đa 500 ký tự.
  - Cập nhật `Status = DISPUTED`, `ConfirmedBy = caller`, `ConfirmedAt = now`, `ConfirmComment`.
  - Kỳ vẫn giữ `CALCULATED` (Q98).
- `StatementEvidenceResponse uploadEvidence(UUID operatorStatementId, MultipartFile file)`
  - Quyền `STATEMENT:CONFIRM`, phạm vi `OWN_ORGANIZATION`.
  - Sao kê phải ở `DRAFT` (B28, Q94f).
  - Kiểm tra loại tệp, dung lượng, số tệp đã có qua `EvidenceValidator`.
  - Lưu vào `EvidenceStorage`, ghi bản ghi vào `tblStatementEvidence`.
- `DownloadedEvidence downloadEvidence(UUID operatorStatementId, Long evidenceId)`
  - Quyền `SETTLEMENT:READ`, kiểm tra phạm vi `OWN_ORGANIZATION`. Kế toán Metro tải của Transerco ném `UNAUTHORIZED`.
  - Đọc bản ghi `StatementEvidence`, nạp `Resource` từ `EvidenceStorage`.
- `void deleteEvidence(UUID operatorStatementId, Long evidenceId)`
  - Quyền `STATEMENT:CONFIRM`, phạm vi `OWN_ORGANIZATION`.
  - Chỉ cho phép xóa khi sao kê đang `DRAFT`. Nếu sao kê đã `DISPUTED`, `CONFIRMED`, `SUPERSEDED` ném `STATEMENT_ALREADY_DECIDED`.
  - Xóa bản ghi trong DB và xóa tệp trong storage.

### 2.5 Mở rộng `SettlementRunService`

- `SettlementRunDetailResponse recalculateRun(UUID settlementRunId)`
  - Quyền `SETTLEMENT:RUN`, chỉ người tạo kỳ (`run.getCreatedBy().equals(caller)`).
  - Kỳ phải ở `CALCULATED` hoặc `REJECTED`.
  - Trong một giao dịch:
    - Tăng `RunVersion`: `V_new = V_old + 1`.
    - Chuyển toàn bộ sao kê của `V_old` sang `SUPERSEDED` (trigger V20 cho phép).
    - Giữ nguyên các dòng kỳ và tệp bằng chứng của `V_old`.
    - Đọc lại phân bổ từ `passAllocation.windowsForRun(...)` và cước từ `rideQuery.singleRideFares(...)`.
    - Tính toán lại qua `SettlementCalculator.calculate(...)`.
    - Ghi bộ sao kê mới cho `V_new` ở trạng thái `DRAFT`, số sao kê `<RunNo>-<OrgCode>-V<V_new>`.
    - Ghi các dòng kỳ mới cho `V_new`.
    - Cập nhật tổng kỳ, `InputDataHash`, `CalculatedAt`, trạng thái kỳ `CALCULATED`.
    - `passAllocation.markIncluded(...)`.
- `List<OperatorStatementResponse> listStatements(UUID settlementRunId, Short version)`
  - Quyền `SETTLEMENT:READ`.
  - Nếu `version == null`, lấy `run.getRunVersion()`.
  - Lấy danh sách sao kê của version đó. Nếu người gọi có phạm vi `OWN_ORGANIZATION`, chỉ trả về sao kê của tổ chức mình.

## 3. Danh sách file thay đổi và thêm mới

### 3.1 Production code (`server/src/main/`)

- Cấu hình & Môi trường:
  - `config/EvidenceProperties.java` (mới, record cấu hình giới hạn tệp từ .env)
  - `config/SupabaseProperties.java` (mới, record cấu hình kết nối Supabase Storage từ .env)
  - `config/AppConfig.java` (bổ sung đăng ký Properties và bean HttpClient)
  - `resources/application.properties` (thêm cấu hình `unipass.supabase.*` và `unipass.evidence.*` không có fallback)
  - `.env.example` (thêm `SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET`, `EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`)
- Constant, Enums & Exception:
  - `constant/ResponseMessage.java` (thêm thông điệp xác nhận, từ chối, tải bằng chứng)
  - `exception/ErrorCode.java` (thêm các mã lỗi cho sao kê và tệp bằng chứng)
- DTO (`dto/`):
  - `request/clearing/ConfirmStatementRequest.java` (mới)
  - `request/clearing/DisputeStatementRequest.java` (mới)
  - `response/clearing/StatementDetailResponse.java` (mới)
  - `response/clearing/StatementRouteItemResponse.java` (mới)
  - `response/clearing/StatementEvidenceResponse.java` (mới)
  - `response/clearing/DownloadedEvidence.java` (mới)
  - `dto/response/clearing/OperatorStatementResponse.java` (bổ sung trường xác nhận `confirmedBy`, `confirmedAt`, `confirmComment`)
- Entity & Repository:
  - `repository/OperatorStatementRepository.java` (thêm hàm tìm theo runId, orgId, runVersion)
  - `repository/StatementEvidenceRepository.java` (thêm hàm tìm theo statementId, đếm số tệp)
  - `repository/PassAllocationJdbcRepository.java` (thêm hàm đọc sản lượng theo tuyến cho sao kê)
- Service:
  - `service/EvidenceStorage.java` (mới)
  - `service/OperatorStatementService.java` (mới)
  - `service/SettlementRunService.java` (thêm `recalculateRun`, `listStatements`)
  - `service/calculator/EvidenceValidator.java` (mới)
  - `service/impl/SupabaseEvidenceStorage.java` (mới, lưu trữ Supabase Storage chuẩn convention @FieldDefaults, @RequiredArgsConstructor)
  - `service/impl/OperatorStatementServiceImpl.java` (mới, chuẩn convention @FieldDefaults makeFinal, @RequiredArgsConstructor, tiêm EvidenceProperties)
  - `service/impl/SettlementRunServiceImpl.java` (triển khai `recalculateRun`, `listStatements`)
- Controller & OpenAPI:
  - `controller/OperatorStatementController.java` (mới, tag `OperatorStatement`)
  - `controller/SettlementRunController.java` (thêm endpoint `recalculations` và `statements`)
  - `config/OpenApiConfig.java` (bổ sung tag `OperatorStatement` vào nhóm `3-chia-duyet`)

### 3.2 Test code (`server/src/test/`)

- Kịch bản (`clearing/`):
  - `clearing/OperatorStatementScenarioTest.java` (mới, kiểm thử trọn vẹn T1–T25)
- Unit test (`service/calculator/`):
  - `service/calculator/EvidenceValidatorTest.java` (mới, kiểm thử U1–U17)

### 3.3 Tài liệu (`docs/`)

- `docs/overview/chuong-1-co-so/kien/uni-67-xac-nhan-sao-ke.md` (tạo ở bước 4)
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-67-xac-nhan-sao-ke.md` (tạo ở bước 4)
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-67-xac-nhan-sao-ke.md` (tạo ở bước 4)
- `docs/overview/00-muc-luc.md` (cập nhật ở bước 4)
- `docs/api/chia-duyet.md` và `docs/api/openapi.json` (xuất lại ở bước 4)

## 4. API docs (OpenAPI / Swagger)

Theo quy định `unipass-api-docs`, toàn bộ chú thích OpenAPI viết bằng tiếng Anh.

### 4.1 Nhóm `3-chia-duyet`

1. `POST /settlement-runs/{settlementRunId}/recalculations`
   - Tag: `SettlementRun`
   - Summary: "Recalculate a settlement run"
   - Description: "Needs the SETTLEMENT:RUN permission, maker only. Allowed when run is CALCULATED or REJECTED. Supersedes current version statements, increments RunVersion, writes new DRAFT statements and lines, updates totals and input data hash. Source: srs-08 UP-CLR-14, 20; 08 §4.8, §4.10."
   - Status: 200 OK. Errors: 403 (SETTLEMENT_RUN_NOT_MAKER), 404 (SETTLEMENT_RUN_NOT_FOUND), 409 (SETTLEMENT_RUN_NOT_RECALCULABLE).
2. `GET /settlement-runs/{settlementRunId}/statements`
   - Tag: `SettlementRun`
   - Summary: "List statements of a settlement run"
   - Description: "Needs SETTLEMENT:READ. Returns statements of the requested version (defaults to current runVersion). Scoped by OWN_ORGANIZATION for operator accountants. Source: srs-08 UP-CLR-20, UP-IAM-11."
   - Status: 200 OK. Errors: 404 (SETTLEMENT_RUN_NOT_FOUND).
3. `GET /operator-statements/{operatorStatementId}`
   - Tag: `OperatorStatement`
   - Summary: "Read operator statement detail"
   - Description: "Needs SETTLEMENT:READ. Scoped by OWN_ORGANIZATION: operators can only view their own statements. Includes route breakdown (boardings, distance in km and metres, amount) and attached evidence files. Source: srs-08 UP-CLR-19, UP-IAM-11; 08 §4.10."
   - Status: 200 OK. Errors: 403 (UNAUTHORIZED), 404 (STATEMENT_NOT_FOUND).
4. `POST /operator-statements/{operatorStatementId}/confirm`
   - Tag: `OperatorStatement`
   - Summary: "Confirm an operator statement"
   - Description: "Needs STATEMENT:CONFIRM, OWN_ORGANIZATION. Statement must be DRAFT in the current run version of a CALCULATED run. Moves statement to CONFIRMED. Source: srs-08 UP-CLR-13, UP-IAM-11."
   - Status: 200 OK. Errors: 403 (UNAUTHORIZED), 404 (STATEMENT_NOT_FOUND), 409 (STATEMENT_NOT_DRAFT).
5. `POST /operator-statements/{operatorStatementId}/dispute`
   - Tag: `OperatorStatement`
   - Summary: "Dispute an operator statement"
   - Description: "Needs STATEMENT:CONFIRM, OWN_ORGANIZATION. Statement must be DRAFT in the current run version of a CALCULATED run. Requires a non-blank comment up to 500 characters. Moves statement to DISPUTED; run remains in CALCULATED. Source: srs-08 UP-CLR-13, 14, UP-IAM-11."
   - Status: 200 OK. Errors: 400 (STATEMENT_DISPUTE_REASON_REQUIRED), 403 (UNAUTHORIZED), 404 (STATEMENT_NOT_FOUND), 409 (STATEMENT_NOT_DRAFT).
6. `POST /operator-statements/{operatorStatementId}/evidence`
   - Tag: `OperatorStatement`
   - Summary: "Upload statement dispute evidence file"
   - Description: "Needs STATEMENT:CONFIRM, OWN_ORGANIZATION. Multipart form file. Statement must be DRAFT. File must be PDF, PNG, or JPEG, up to 5 MB, max 5 files per statement. Source: srs-08 UP-CLR-29, 08 §4.14."
   - Status: 201 Created. Errors: 400 (EVIDENCE_FILE_SIZE_EXCEEDED, EVIDENCE_FILE_TYPE_UNSUPPORTED, EVIDENCE_FILE_COUNT_EXCEEDED, EVIDENCE_FILE_EMPTY), 403 (UNAUTHORIZED), 404 (STATEMENT_NOT_FOUND), 409 (STATEMENT_NOT_DRAFT).
7. `GET /operator-statements/{operatorStatementId}/evidence/{evidenceId}/download`
   - Tag: `OperatorStatement`
   - Summary: "Download statement evidence file"
   - Description: "Needs SETTLEMENT:READ, OWN_ORGANIZATION scoped. Returns file stream with Content-Disposition. Source: srs-08 UP-CLR-29, 08 §4.14."
   - Status: 200 OK. Errors: 403 (UNAUTHORIZED), 404 (EVIDENCE_NOT_FOUND).
8. `DELETE /operator-statements/{operatorStatementId}/evidence/{evidenceId}`
   - Tag: `OperatorStatement`
   - Summary: "Delete statement evidence file"
   - Description: "Needs STATEMENT:CONFIRM, OWN_ORGANIZATION. Only allowed while statement is still DRAFT (before dispute). Source: srs-08 UP-CLR-29, 08 §4.14."
   - Status: 204 No Content. Errors: 403 (UNAUTHORIZED), 404 (EVIDENCE_NOT_FOUND), 409 (STATEMENT_ALREADY_DECIDED).

## 5. Lệnh kiểm thử

```bash
mvn test -Dtest="OperatorStatementScenarioTest,EvidenceValidatorTest"
```
hoặc trên Git Bash:
```bash
scripts/unipass.sh test 'OperatorStatementScenarioTest,EvidenceValidatorTest'
```
Chạy toàn bộ test suite sau khi xong:
```bash
scripts/unipass.sh test
```
Xuất tài liệu API sau khi mọi test pass:
```bash
scripts/unipass.sh docs
```

