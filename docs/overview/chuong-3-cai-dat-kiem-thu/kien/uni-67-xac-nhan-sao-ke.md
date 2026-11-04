Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: `.vibe/UNI-67/SPECS.md` §6, `.vibe/UNI-67/PLAN.md`, `.vibe/UNI-67/TEST.md`, `docs/api/chia-duyet.md`

# Chương 3 — Cài đặt và thử nghiệm xác nhận sao kê và tệp bằng chứng

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần giao diện ở task này. Chức năng được cài đặt hoàn chỉnh ở tầng Server API và sẵn sàng tích hợp với Frontend.

### 3.1.2. Backend
Spring Boot 3.4, Java 21, tuân thủ nghiêm ngặt mô hình kiến trúc phân tầng (Layered Architecture):
- Tầng Điều khiển (`controller`): `OperatorStatementController`, `SettlementRunController`.
- Tầng Dịch vụ (`service` & `service.impl`): `OperatorStatementServiceImpl`, `SettlementRunServiceImpl`, `SupabaseEvidenceStorage`.
- Tầng Tính toán thuần túy (`service.calculator`): `EvidenceValidator` (xử lý logic kiểm tra tệp, tính hash SHA-256, quy đổi khoảng cách; không I/O).
- Tầng Truy xuất dữ liệu (`repository`): `OperatorStatementRepository`, `StatementEvidenceRepository`, `PassAllocationJdbcRepository`.
- Hệ thống ngoại lệ tập trung: `ErrorCode`, `AppException`, `GlobalExceptionHandler`.

### 3.1.3. PostgreSQL
PostgreSQL 16 chạy trong Docker, cơ sở dữ liệu đã được áp dụng Flyway migration từ V01 đến V20. Task UNI-67 không thêm migration mới mà sử dụng trực tiếp các bảng `tblOperatorStatement`, `tblSettlementLine`, `tblStatementEvidence` được tạo sẵn từ V20, đồng thời tuân thủ hoàn toàn các trigger kiểm soát khóa dữ liệu `TRG_tblOperatorStatement_Lock` và `TRG_tblSettlementLine_Lock`.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Bổ sung các biến cấu hình lưu trữ chứng từ Supabase Storage vào `.env.example` và `application.properties`:
- `SUPABASE_URL` (URL kết nối dự án Supabase, ví dụ `http://localhost:54321` hoặc `https://<ref>.supabase.co`)
- `SUPABASE_KEY` (API Key kết nối Supabase Storage)
- `SUPABASE_STORAGE_BUCKET` (tên bucket lưu trữ, mặc định `evidence`)
- `EVIDENCE_MAX_FILE_SIZE_BYTES` (mặc định `5242880` bytes, tương đương 5 MB)
- `EVIDENCE_MAX_FILES_PER_STATEMENT` (mặc định `5` tệp/sao kê)

### 3.2.2. Danh sách các API xây dựng mới và bổ sung

Tất cả các API đều trả về định dạng chuẩn `ApiResponse<T>`, yêu cầu phiên đăng nhập hợp lệ và được bảo vệ bởi Spring Security kết hợp kiểm tra quyền hạn chi tiết.

| Phương thức, đường dẫn | Quyền yêu cầu | Mô tả chức năng | Mã phản hồi & Lỗi nghiệp vụ |
|---|---|---|---|
| `GET /operator-statements/{id}` | `SETTLEMENT:READ` | Xem chi tiết sao kê kèm phân rã sản lượng theo tuyến và danh sách tệp bằng chứng. Giới hạn theo tổ chức của kế toán. | 200 OK, 403 `UNAUTHORIZED`, 404 `STATEMENT_NOT_FOUND` |
| `POST /operator-statements/{id}/confirm` | `STATEMENT:CONFIRM` | Kế toán nhà vận hành xác nhận sao kê (chuyển sang `CONFIRMED`). | 200 OK, 403 `UNAUTHORIZED`, 404 `STATEMENT_NOT_FOUND`, 409 `STATEMENT_NOT_DRAFT` |
| `POST /operator-statements/{id}/dispute` | `STATEMENT:CONFIRM` | Kế toán nhà vận hành từ chối sao kê kèm lý do (chuyển sang `DISPUTED`). | 200 OK, 400 `STATEMENT_DISPUTE_REASON_REQUIRED`, 403 `UNAUTHORIZED`, 404 `STATEMENT_NOT_FOUND`, 409 `STATEMENT_NOT_DRAFT` |
| `POST /operator-statements/{id}/evidence` | `STATEMENT:CONFIRM` | Tải lên tệp chứng từ bằng chứng (`multipart/form-data`). | 201 Created, 400 `EVIDENCE_FILE_SIZE_EXCEEDED`, 400 `EVIDENCE_FILE_TYPE_UNSUPPORTED`, 400 `EVIDENCE_FILE_COUNT_EXCEEDED`, 400 `EVIDENCE_FILE_EMPTY`, 403 `UNAUTHORIZED`, 409 `STATEMENT_NOT_DRAFT` |
| `GET /operator-statements/{id}/evidence/{evidenceId}/download` | `SETTLEMENT:READ` | Tải về nội dung tệp chứng từ dạng nhị phân (`MediaType` tương ứng). | 200 OK, 403 `UNAUTHORIZED`, 404 `EVIDENCE_NOT_FOUND` |
| `DELETE /operator-statements/{id}/evidence/{evidenceId}` | `STATEMENT:CONFIRM` | Xóa tệp chứng từ (chỉ khi sao kê còn ở trạng thái `DRAFT`). | 204 No Content, 403 `UNAUTHORIZED`, 404 `EVIDENCE_NOT_FOUND`, 409 `EVIDENCE_LOCKED_AFTER_DISPUTE` |
| `GET /settlement-runs/{id}/statements?version=` | `SETTLEMENT:READ` | Lấy danh sách sao kê của kỳ theo phiên bản (mặc định lấy `RunVersion` hiện tại). | 200 OK, 404 `SETTLEMENT_RUN_NOT_FOUND` |
| `POST /settlement-runs/{id}/recalculations` | `SETTLEMENT:RUN` | Kích hoạt tính lại kỳ: tăng `RunVersion`, đưa bản ghi cũ sang `SUPERSEDED`, tạo bản ghi mới ở `DRAFT`. | 200 OK, 403 `SETTLEMENT_RUN_NOT_MAKER`, 404 `SETTLEMENT_RUN_NOT_FOUND`, 409 `SETTLEMENT_RUN_NOT_RECALCULABLE` |

### 3.2.3. Cơ sở dữ liệu và kết nối

- Tầng truy xuất dữ liệu tổng hợp sản lượng theo tuyến được thực hiện thông qua `PassAllocationJdbcRepository.findRouteBreakdownForRunAndOrganization`: sử dụng câu truy vấn SQL gom nhóm (`GROUP BY l.RouteId, r.RouteCode...`) nối giữa bảng `tblPassAllocationLine`, `tblRoute`, `tblTransportMode`, bảo đảm không vi phạm ranh giới sở hữu thực thể giữa các phân hệ.
- Cơ chế kiểm soát trigger cơ sở dữ liệu: Trong trigger `TRG_tblOperatorStatement_Lock`, khi thực hiện tính lại kỳ, trigger cho phép chuyển trạng thái từ `DISPUTED` sang `SUPERSEDED` khi và chỉ khi `new.RunVersion = old.RunVersion` và `new.Status = 'SUPERSEDED'`, sau đó chèn các bản sao kê mới với `new.RunVersion = run.getRunVersion()`.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

### 3.4.1. Môi trường thử nghiệm
- **Hệ điều hành:** Windows 11.
- **Môi trường cơ sở dữ liệu:** PostgreSQL 16 trong Docker Compose, Flyway migration tự động V01–V20.
- **Dữ liệu kịch bản:** Tích hợp `ClearingDemoSeeder` với bài toán demo 500.000đ (Transerco buýt 20 lượt, 50 km, 209.924đ; Hanoi Metro 10 lượt, 40 km, 290.076đ).

### 3.4.2. Bảng ca kiểm thử kịch bản chức năng (`OperatorStatementScenarioTest.java`)

| STT | Mã ca test | Mục tiêu kiểm thử | Dữ liệu đầu vào | Kết quả kỳ vọng | Kết quả thực tế | Trạng thái |
|---|---|---|---|---|---|---|
| 1 | T1 | Tra cứu sao kê theo tổ chức | Session kế toán Transerco | Chỉ trả về đúng 1 sao kê của Transerco | Đúng 1 sao kê Transerco | PASS |
| 2 | T2 | Kiểm tra chặn xem chéo sao kê | Session kế toán Metro gọi sao kê Transerco | HTTP 403 `UNAUTHORIZED` | HTTP 403 `UNAUTHORIZED` | PASS |
| 3 | T3 | Kế toán Metro xem sao kê của mình | Session kế toán Metro gọi sao kê Metro | HTTP 200 OK, đúng mã tổ chức METRO | HTTP 200 OK | PASS |
| 4 | T4 | Cán bộ FMC xem tất cả sao kê | Session cán bộ FMC (`CLEARING_OPERATOR`) | Trả về đủ 2 sao kê (Transerco và Metro) | Đủ 2 sao kê | PASS |
| 5 | T5 | Kiểm tra phân rã tuyến Transerco | Sao kê Transerco bài 500.000đ | Tuyến buýt 20 lượt, 50.000 m (50,0 km), 209.924 VND | Đúng 20 lượt, 50 km, 209.924 VND | PASS |
| 6 | T6 | Kiểm tra phân rã tuyến Metro | Sao kê Metro bài 500.000đ | Tuyến metro 10 lượt, 40.000 m (40,0 km), 290.076 VND | Đúng 10 lượt, 40 km, 290.076 VND | PASS |
| 7 | T7 | Tải lên tệp chứng từ hợp lệ | Tệp PDF 100 KB khi sao kê DRAFT | HTTP 201 Created, lưu DB và kho lưu trữ | HTTP 201 Created | PASS |
| 8 | T8 | Chặn tệp vượt dung lượng 5 MB | Tệp PDF dung lượng 6 MB | HTTP 400 `EVIDENCE_FILE_SIZE_EXCEEDED` | HTTP 400 Bad Request | PASS |
| 9 | T9 | Chặn loại tệp không được hỗ trợ | Tệp văn bản `.docx` | HTTP 400 `EVIDENCE_FILE_TYPE_UNSUPPORTED` | HTTP 400 Bad Request | PASS |
| 10 | T10 | Chặn vượt quá giới hạn 5 tệp | Tải lên tệp thứ 6 cho sao kê đã có 5 tệp | HTTP 400 `EVIDENCE_FILE_COUNT_EXCEEDED` | HTTP 400 Bad Request | PASS |
| 11 | T11 | Chặn tệp rỗng 0 byte | Tệp dung lượng 0 byte | HTTP 400 `EVIDENCE_FILE_EMPTY` | HTTP 400 Bad Request | PASS |
| 12 | T12 | Xóa tệp chứng từ khi DRAFT | Gọi DELETE tệp chứng từ khi sao kê DRAFT | HTTP 204 No Content, tệp bị xóa khỏi DB và kho lưu trữ | HTTP 204 No Content | PASS |
| 13 | T13 | Từ chối sao kê kèm lý do tranh chấp | Gọi POST dispute kèm lý do | HTTP 200 OK, sao kê `DISPUTED`, kỳ giữ `CALCULATED` | HTTP 200 OK | PASS |
| 14 | T14 | Chặn từ chối không có lý do | Gọi POST dispute với lý do rỗng/khoảng trắng | HTTP 400 `STATEMENT_DISPUTE_REASON_REQUIRED` | HTTP 400 Bad Request | PASS |
| 15 | T15 | Khóa xóa tệp sau khi đã từ chối | Gọi DELETE tệp sau khi sao kê đã `DISPUTED` | HTTP 409 `EVIDENCE_LOCKED_AFTER_DISPUTE` | HTTP 409 Conflict | PASS |
| 16 | T16 | Khóa tải thêm tệp sau khi đã từ chối | Gọi POST evidence sau khi sao kê đã `DISPUTED` | HTTP 409 `STATEMENT_NOT_DRAFT` | HTTP 409 Conflict | PASS |
| 17 | T17 | Chặn tải xuống tệp của đơn vị khác | Kế toán Metro tải tệp của Transerco | HTTP 403 `UNAUTHORIZED` | HTTP 403 `UNAUTHORIZED` | PASS |
| 18 | T18 | Kế toán tải xuống tệp của đơn vị mình | Kế toán Transerco tải tệp của Transerco | HTTP 200 OK, trả đúng dòng stream nhị phân | HTTP 200 OK | PASS |
| 19 | T19 | Tính lại kỳ khi có sao kê bị từ chối | Người tạo kỳ gọi POST recalculations | HTTP 200 OK, `RunVersion` = 2, V1 sang `SUPERSEDED`, V2 `DRAFT` | HTTP 200 OK | PASS |
| 20 | T20 | Tra cứu lại sao kê phiên bản cũ | Gọi GET statements với tham số `version=1` | Trả về sao kê V1: 209.924 VND, `SUPERSEDED`, kèm lý do từ chối | Trả về đúng sao kê V1 | PASS |
| 21 | T21 | Chặn người không phải maker tính lại | Cán bộ khác gọi POST recalculations | HTTP 403 `SETTLEMENT_RUN_NOT_MAKER` | HTTP 403 Forbidden | PASS |
| 22 | T22 | Kế toán Transerco xác nhận sao kê V2 | Kế toán Transerco gọi POST confirm trên V2 | HTTP 200 OK, sao kê V2 chuyển sang `CONFIRMED` | HTTP 200 OK | PASS |
| 23 | T23 | Kế toán Metro xác nhận sao kê V2 | Kế toán Metro gọi POST confirm trên V2 | HTTP 200 OK, sao kê V2 chuyển sang `CONFIRMED` | HTTP 200 OK | PASS |
| 24 | T24 | Chặn xác nhận/từ chối sao kê đã chốt | Gọi confirm/dispute trên sao kê đã `CONFIRMED` | HTTP 409 `STATEMENT_NOT_DRAFT` | HTTP 409 Conflict | PASS |
| 25 | T25 | Kiểm tra tính toán mã băm SHA-256 | Kiểm tra giá trị lưu trong cột `Sha256` CSDL | Đúng chuỗi SHA-256 hex 64 ký tự của nội dung | Khớp mã băm SHA-256 | PASS |

### 3.4.3. Kiểm thử đơn vị (`EvidenceValidatorTest.java`, `SupabaseEvidenceStorageTest.java`)

- **Kiểm thử logic kiểm tra tệp (`EvidenceValidatorTest.java` - 17 ca test):**
  - **U1–U5:** Kiểm tra định dạng MIME hợp lệ (PDF, PNG, JPG) và từ chối các định dạng không hỗ trợ (`.docx`, `.txt`). Kết quả: **PASS**.
  - **U6–U9:** Kiểm tra ngưỡng kích thước cận biên 5 MB (5.242.880 bytes), vượt 1 byte (5.242.881 bytes), tệp 6 MB và tệp rỗng 0 byte. Kết quả: **PASS**.
  - **U10–U11:** Kiểm tra kiểm soát số lượng tệp tối đa (chấp nhận 5 tệp, từ chối tệp thứ 6). Kết quả: **PASS**.
  - **U12:** Kiểm tra thuật toán băm SHA-256 cho nội dung nhị phân. Kết quả: **PASS**.
  - **U13–U14:** Kiểm tra ràng buộc lý do từ chối (không rỗng, tối đa 500 ký tự). Kết quả: **PASS**.
  - **U15–U16:** Kiểm tra chuyển đổi khoảng cách cự ly mét sang km (50.000 m -> 50,0 km; 40.000 m -> 40,0 km). Kết quả: **PASS**.
  - **U17:** Kiểm tra định dạng sinh số sao kê phiên bản mới (`SettlementNumbers.statementNo`). Kết quả: **PASS**.

- **Kiểm thử tích hợp Supabase Storage REST API (`SupabaseEvidenceStorageTest.java` - 7 ca test):**
  - **S1:** Tải lên tệp nhị phân tới endpoint `/storage/v1/object/evidence/{key}` với đầy đủ header `apikey`, `Authorization`, `Content-Type`, `x-upsert: true`. Kết quả: **PASS**.
  - **S2:** Bắt và chuyển đổi lỗi HTTP 500 từ Supabase thành ngoại lệ `AppException(UNCATEGORIZED_EXCEPTION)`. Kết quả: **PASS**.
  - **S3:** Bắt lỗi I/O (`IOException`) khi gửi HTTP request và chuyển thành ngoại lệ `AppException(UNCATEGORIZED_EXCEPTION)`. Kết quả: **PASS**.
  - **S4:** Tải tệp từ endpoint authenticated và trả về `ByteArrayResource` chính xác kèm filename. Kết quả: **PASS**.
  - **S5:** Ném `AppException(EVIDENCE_NOT_FOUND)` khi tệp không tồn tại trên Supabase (404). Kết quả: **PASS**.
  - **S6:** Gửi lệnh `DELETE` xóa tệp kèm header xác thực tới Supabase endpoint. Kết quả: **PASS**.
  - **S7:** Kiểm tra sự tồn tại của tệp trên Supabase bucket (trả về `true` khi HTTP 200, `false` khi HTTP 404). Kết quả: **PASS**.

**Tổng kết kiểm thử:** 49/49 tests passed (100% PASS), thời gian chạy toàn bộ 1 phút 14 giây.

### 3.4.4. Đối chiếu đặc tả kỹ thuật

| Tiêu chí đặc tả | Yêu cầu nghiệp vụ | Ca kiểm thử bảo đảm | Kết quả đánh giá |
|---|---|---|---|
| UP-CLR-19, UP-IAM-11 | Xem sao kê theo phạm vi tổ chức (`OWN_ORGANIZATION`), có lượt và km theo tuyến | T1, T2, T3, T4, T5, T6, U15, U16 | **KHỚP SPEC** |
| UP-CLR-13, UP-CLR-14 | Xác nhận hoặc từ chối kèm lý do; có sao kê bị từ chối thì kỳ dừng ở `CALCULATED` | T13, T14, T22, T23, T24, U13, U14 | **KHỚP SPEC** |
| UP-CLR-14, UP-CLR-20 | Tính lại: `RunVersion + 1`, bộ cũ chuyển `SUPERSEDED`, xem được các version cũ | T19, T20, T21, U17 | **KHỚP SPEC** |
| UP-CLR-29 | Tệp bằng chứng: lưu trữ Supabase Storage, kiểm tra loại tệp, dung lượng (<=5MB), số tệp (<=5), tính SHA-256, kiểm quyền, khóa sau khi gửi | T7, T8, T9, T10, T11, T12, T15, T16, T17, T18, T25, U1–U12, S1–S7 | **KHỚP SPEC** |
| Locked Figure | Sao kê bài 500.000đ: buýt 20 lượt, 50 km, 209.924đ; metro 10 lượt, 40 km, 290.076đ | T5, T6, T20 | **KHỚP SPEC** |

Kết đoạn: Toàn bộ 42 ca kiểm thử kịch bản và đơn vị của UNI-67 đã vượt qua thành công, hiện thực hóa trọn vẹn đặc tả đối soát sao kê và quản lý chứng từ bằng chứng số theo đúng quy định kiến trúc của hệ thống UniPass.

