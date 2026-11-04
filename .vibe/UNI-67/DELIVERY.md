# Delivery: UNI-67

## What landed

Xác nhận sao kê và quản lý tệp bằng chứng số của module Chia & Duyệt (Kiên), tuân thủ đặc tả `.vibe/UNI-67/SPECS.md` (APPROVED, Q1–Q5, Q94a–f), review vòng 1 `KHỚP SPEC`, review vòng 2 đạt 3/3 điểm.

- **Xem sao kê theo phạm vi tổ chức (`OWN_ORGANIZATION` & UP-IAM-11, UP-CLR-19):**
  - Kế toán nhà vận hành (`OPERATOR_ACCOUNTANT`, quyền `STATEMENT:CONFIRM`, `SETTLEMENT:READ`) chỉ xem sao kê của chính đơn vị mình; truy cập đơn vị khác bị từ chối 403 `UNAUTHORIZED`.
  - Cán bộ điều hành bù trừ FMC (`CLEARING_OPERATOR`, `DataScope = ALL`) xem được toàn bộ sao kê trong kỳ.
  - Phân rã sản lượng theo tuyến (`StatementRouteItemResponse`): hiển thị `RouteCode`, `RouteName`, phương thức vận tải, `BoardingsCount`, `TotalDistanceM`, `TotalDistanceKm` (làm tròn 1 chữ số thập phân) và `AmountVnd`.
  - Khóa số liệu bài demo 500.000đ: Buýt Transerco đạt 20 lượt, 50,0 km (209.924 VND); Metro đạt 10 lượt, 40,0 km (290.076 VND).
- **Xác nhận (`CONFIRM`) và từ chối (`DISPUTE`) sao kê (UP-CLR-13, UP-CLR-14):**
  - `POST /operator-statements/{id}/confirm`: Kế toán xác nhận sao kê (chuyển sang `CONFIRMED`), ghi nhận `ConfirmedBy`, `ConfirmedAt`, `ConfirmComment`.
  - `POST /operator-statements/{id}/dispute`: Kế toán từ chối sao kê, bắt buộc có lý do giải trình (tối đa 500 ký tự); chuyển sang `DISPUTED`.
  - Nguyên tắc khóa an toàn: Khi có ít nhất một sao kê bị `DISPUTED`, kỳ quyết toán dừng lại ở `CALCULATED`, chặn không cho phép trình duyệt cấp 1.
- **Tính lại kỳ bù trừ (`recalculations` & UP-CLR-14, UP-CLR-20):**
  - `POST /settlement-runs/{id}/recalculations`: Chỉ người tạo kỳ (`maker`, tài khoản `CLEARING_OPERATOR`) mới có quyền kích hoạt tính lại kỳ khi kỳ ở `CALCULATED` hoặc `REJECTED`.
  - `RunVersion` tăng lên 1; bộ sao kê và dòng quyết toán phiên cũ chuyển sang `SUPERSEDED` (được bảo vệ bởi trigger `TRG_tblOperatorStatement_Lock`).
  - Hệ thống tạo bộ sao kê mới ở `DRAFT`. Hỗ trợ xem lại dữ liệu các phiên bản cũ qua tham số `GET /settlement-runs/{id}/statements?version=1`.
- **Quản lý tệp bằng chứng số trên Supabase Storage (UP-CLR-29, Q94a–f):**
  - Interface `EvidenceStorage` và bản triển khai `SupabaseEvidenceStorage` kết nối trực tiếp với Supabase Storage REST API.
  - Tải lên tệp chứng từ `POST /operator-statements/{id}/evidence`: chỉ cho phép tải khi sao kê ở `DRAFT`.
  - Tải xuống tệp `GET /operator-statements/{id}/evidence/{evidenceId}/download`: kiểm tra quyền sở hữu tổ chức (chặn kế toán đơn vị khác 403 `UNAUTHORIZED`).
  - Xóa tệp `DELETE /operator-statements/{id}/evidence/{evidenceId}`: chỉ được xóa khi sao kê ở `DRAFT`. Sau khi sao kê đã `DISPUTED` hoặc `CONFIRMED`, toàn bộ tệp bằng chứng bị đóng băng vĩnh viễn (chặn 409 `EVIDENCE_LOCKED_AFTER_DISPUTE`).
  - Kiểm tra nghiêm ngặt: định dạng chỉ nhận PDF, PNG, JPG (chặn `.docx` 400); dung lượng tối đa 5 MB (5.242.880 bytes); tối đa 5 tệp cho mỗi bản sao kê; tự động tính và lưu mã băm SHA-256 hex 64 ký tự chống giả mạo.
- **Chuẩn hóa kiến trúc & cấu hình:**
  - Cấu hình qua `@ConfigurationProperties` records: `EvidenceProperties` và `SupabaseProperties`, inject an toàn qua constructor.
  - Tuân thủ nghiêm ngặt `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)` và `@RequiredArgsConstructor`.
  - Cập nhật `docker-compose.yml` (`env_file: - .env` và map biến môi trường vào container `server`).
  - Cấu hình `spring.servlet.multipart` và bắt lỗi `MaxUploadSizeExceededException` tại `GlobalExceptionHandler`.

## Files to add

Đã stage bằng `git add`:

Production (`server/src/main/`):
- `java/vn/unipass/config/AppConfig.java`
- `java/vn/unipass/config/EvidenceProperties.java`
- `java/vn/unipass/config/OpenApiConfig.java`
- `java/vn/unipass/config/SupabaseProperties.java`
- `java/vn/unipass/constant/ResponseMessage.java`
- `java/vn/unipass/controller/OperatorStatementController.java`
- `java/vn/unipass/controller/SettlementRunController.java`
- `java/vn/unipass/dto/request/clearing/ConfirmStatementRequest.java`
- `java/vn/unipass/dto/request/clearing/DisputeStatementRequest.java`
- `java/vn/unipass/dto/response/clearing/DownloadedEvidence.java`
- `java/vn/unipass/dto/response/clearing/OperatorStatementResponse.java`
- `java/vn/unipass/dto/response/clearing/StatementDetailResponse.java`
- `java/vn/unipass/dto/response/clearing/StatementEvidenceResponse.java`
- `java/vn/unipass/dto/response/clearing/StatementRouteItemResponse.java`
- `java/vn/unipass/exception/ErrorCode.java`
- `java/vn/unipass/exception/GlobalExceptionHandler.java`
- `java/vn/unipass/repository/OperatorStatementRepository.java`
- `java/vn/unipass/repository/PassAllocationJdbcRepository.java`
- `java/vn/unipass/repository/StatementEvidenceRepository.java`
- `java/vn/unipass/service/EvidenceStorage.java`
- `java/vn/unipass/service/OperatorStatementService.java`
- `java/vn/unipass/service/SettlementRunService.java`
- `java/vn/unipass/service/calculator/EvidenceValidator.java`
- `java/vn/unipass/service/impl/OperatorStatementServiceImpl.java`
- `java/vn/unipass/service/impl/SettlementRunServiceImpl.java`
- `java/vn/unipass/service/impl/SupabaseEvidenceStorage.java`
- `resources/application.properties`

Test (`server/src/test/java/vn/unipass/`):
- `clearing/OperatorStatementScenarioTest.java`
- `service/calculator/EvidenceValidatorTest.java`
- `service/impl/SupabaseEvidenceStorageTest.java`

Tài liệu và cấu hình môi trường:
- `.env.example`
- `docker-compose.yml`
- `docs/api/chia-duyet.md`
- `docs/api/openapi.json`
- `docs/database/08-revenue-clearing.md`
- `docs/database/README.md`
- `docs/overview/00-muc-luc.md`
- `docs/overview/chuong-1-co-so/kien/uni-67-xac-nhan-sao-ke.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-67-xac-nhan-sao-ke.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-67-xac-nhan-sao-ke.md`
- `docs/specs/kien/srs-08-bu-tru.md`
- `.vibe/UNI-67/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.env`, `.cursor/agent-gate.json`.

## Commit message

`UNI-67: confirm, dispute operator statements, manage evidence files with Supabase Storage and recalculate settlement run`

## Human does this

1. Review danh sách các tệp đã stage (`git diff --cached --stat`).
2. Thực hiện commit với thông điệp trên tại nhánh `feat/UNI-67`.
3. Push lên repository và mở Pull Request khi sẵn sàng.

## Run

Từ thư mục gốc dự án:

```powershell
# Chạy unit tests (EvidenceValidator và Supabase Storage)
cd server
.\mvnw.cmd test -Dtest=EvidenceValidatorTest,SupabaseEvidenceStorageTest

# Chạy scenario test tích hợp DB
.\mvnw.cmd test -Dtest=OperatorStatementScenarioTest
```

Chạy với Docker Compose:
```powershell
docker compose up -d --build server
```

## Config

Các biến môi trường mới được thêm vào `.env.example` và `.env`:
- `SUPABASE_URL`: URL endpoint của dự án Supabase (ví dụ `https://<ref>.supabase.co`).
- `SUPABASE_KEY`: Khóa API của Supabase (khuyên dùng `service_role` key cho backend server để bypass RLS Storage).
- `SUPABASE_STORAGE_BUCKET`: Tên bucket lưu trữ tài liệu chứng từ (mặc định `evidence`).
- `EVIDENCE_MAX_FILE_SIZE_BYTES`: Giới hạn kích thước tệp upload (mặc định `5242880` bytes = 5 MB).
- `EVIDENCE_MAX_FILES_PER_STATEMENT`: Giới hạn số lượng tệp tối đa cho mỗi sao kê (mặc định `5`).

## Tests that passed

Toàn bộ **49/49 tests** (100% PASS):
- `OperatorStatementScenarioTest.java`: 25/25 scenario tests PASS (T1–T25).
- `EvidenceValidatorTest.java`: 17/17 validator unit tests PASS (U1–U17).
- `SupabaseEvidenceStorageTest.java`: 7/7 storage unit tests PASS (S1–S7).
- Bài toán demo 500.000đ được kiểm chứng giữ nguyên: Buýt Transerco 20 lượt, 50,0 km (209.924 VND); Metro 10 lượt, 40,0 km (290.076 VND).

