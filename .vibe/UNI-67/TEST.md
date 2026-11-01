# Test: UNI-67 — Xác nhận sao kê và tệp bằng chứng

Trạng thái: `PASSED` (42/42 tests: 25 scenario tests + 17 unit tests passed)

## 1. Scenario test cases (`OperatorStatementScenarioTest.java`)

| Id | Spec section | Kind | Input | Expected | Result |
|---|---|---|---|---|---|
| T1 | B1, B6 | function | `GET /settlement-runs/{id}/statements` với session kế toán Transerco | Chỉ trả về sao kê Transerco của version hiện tại | PASS |
| T2 | B1, B2 | function | `GET /operator-statements/{transercoStatementId}` với session kế toán Metro | Bị từ chối HTTP 403 `UNAUTHORIZED` | PASS |
| T3 | B1 | function | `GET /operator-statements/{metroStatementId}` với session kế toán Metro | Trả về 200 OK với thông tin sao kê Metro | PASS |
| T4 | B3 | function | `GET /settlement-runs/{id}/statements` với session cán bộ FMC (`CLEARING_OPERATOR`) | Trả về đủ cả sao kê Transerco và Metro | PASS |
| T5 | B4, B5 | function | `GET /operator-statements/{transercoStatementId}` của bài 500.000đ demo | Route item: DEMO-BUS-01, 20 lượt, 50.000 m (50.0 km), 209.924 VND | PASS |
| T6 | B4, B5 | function | `GET /operator-statements/{metroStatementId}` của bài 500.000đ demo | Route item: DEMO-METRO-01, 10 lượt, 40.000 m (40.0 km), 290.076 VND | PASS |
| T7 | B21, B28 | function | `POST /operator-statements/{transercoStatementId}/evidence` kế toán Transerco tải tệp PDF 100 KB khi sao kê DRAFT | 201 Created, lưu DB, trả `StatementEvidenceResponse` | PASS |
| T8 | B23 | function | `POST /operator-statements/{transercoStatementId}/evidence` tệp PDF 6 MB | Bị từ chối HTTP 400 Bad Request (`EVIDENCE_FILE_SIZE_EXCEEDED`) | PASS |
| T9 | B22 | function | `POST /operator-statements/{transercoStatementId}/evidence` tệp `.docx` | Bị từ chối HTTP 400 Bad Request (`EVIDENCE_FILE_TYPE_UNSUPPORTED`) | PASS |
| T10 | B24 | function | Tải lên tệp bằng chứng thứ 6 cho sao kê đã có 5 tệp | Bị từ chối HTTP 400 Bad Request (`EVIDENCE_FILE_COUNT_EXCEEDED`) | PASS |
| T11 | B23 | function | Tải lên tệp rỗng 0 byte | Bị từ chối HTTP 400 Bad Request (`EVIDENCE_FILE_EMPTY`) | PASS |
| T12 | B29 | function | `DELETE /operator-statements/{transercoStatementId}/evidence/{id}` khi sao kê DRAFT | 204 No Content, tệp bị xóa khỏi DB và disk | PASS |
| T13 | B12, B13 | function | `POST /operator-statements/{transercoStatementId}/dispute` kèm comment "Số lượt không khớp hệ thống nội bộ" | 200 OK, sao kê sang `DISPUTED`, kỳ vẫn ở `CALCULATED` | PASS |
| T14 | B12 | function | `POST /operator-statements/{transercoStatementId}/dispute` với comment rỗng | Bị từ chối HTTP 400 Bad Request (`STATEMENT_DISPUTE_REASON_REQUIRED`) | PASS |
| T15 | B30 | function | `DELETE /operator-statements/{transercoStatementId}/evidence/{id}` sau khi sao kê đã `DISPUTED` | Bị từ chối HTTP 409 Conflict (`EVIDENCE_LOCKED_AFTER_DISPUTE`) | PASS |
| T16 | B28 | function | `POST /operator-statements/{transercoStatementId}/evidence` sau khi sao kê đã `DISPUTED` | Bị từ chối HTTP 409 Conflict (`STATEMENT_NOT_DRAFT`) | PASS |
| T17 | B32 | function | `GET /operator-statements/{transercoStatementId}/evidence/{id}/download` với session kế toán Metro | Bị từ chối HTTP 403 `UNAUTHORIZED` | PASS |
| T18 | B32 | function | `GET /operator-statements/{transercoStatementId}/evidence/{id}/download` với session kế toán Transerco | 200 OK, tải đúng nội dung file stream | PASS |
| T19 | B17, B18 | function | `POST /settlement-runs/{id}/recalculations` bởi người tạo kỳ khi kỳ có sao kê DISPUTED | 200 OK, `RunVersion` tăng lên 2, sao kê V1 sang `SUPERSEDED`, tạo sao kê V2 ở `DRAFT` | PASS |
| T20 | B6, B7, B20 | function | `GET /settlement-runs/{id}/statements?version=1` với session kế toán Transerco | Trả về sao kê V1 còn nguyên số tiền 209.924, trạng thái `SUPERSEDED`, lý do từ chối | PASS |
| T21 | B15 | function | `POST /settlement-runs/{id}/recalculations` gọi bởi user khác (không phải người tạo) | Bị từ chối HTTP 403 `SETTLEMENT_RUN_NOT_MAKER` | PASS |
| T22 | B11 | function | `POST /operator-statements/{v2TransercoStatementId}/confirm` bởi kế toán Transerco | 200 OK, sao kê V2 sang `CONFIRMED` | PASS |
| T23 | B11 | function | `POST /operator-statements/{v2MetroStatementId}/confirm` bởi kế toán Metro | 200 OK, sao kê V2 sang `CONFIRMED` | PASS |
| T24 | B10 | function | Gọi confirm hoặc dispute trên sao kê đã `CONFIRMED` hoặc `SUPERSEDED` | Bị từ chối HTTP 409 Conflict (`STATEMENT_NOT_DRAFT`) | PASS |
| T25 | B27 | function | Tải lên tệp và kiểm tra giá trị `Sha256` trong CSDL | Cột `Sha256` lưu đúng chuỗi hex 64 ký tự của nội dung file | PASS |

## 2. Unit behaviors (`EvidenceValidatorTest.java`)

| Id | Spec section | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| U1 | B22 | ContentType `application/pdf` | `validateContentType` | Không ném lỗi | Hợp lệ | Chặn nhầm tệp PDF chuẩn | PASS |
| U2 | B22 | ContentType `image/png` | `validateContentType` | Không ném lỗi | Hợp lệ | Chặn nhầm tệp PNG chuẩn | PASS |
| U3 | B22 | ContentType `image/jpeg` | `validateContentType` | Không ném lỗi | Hợp lệ | Chặn nhầm tệp JPEG/JPG | PASS |
| U4 | B22 | ContentType `application/vnd.openxmlformats-officedocument.wordprocessingml.document` (docx) | `validateContentType` | Ném `EVIDENCE_FILE_TYPE_UNSUPPORTED` | Ngoại lệ `AppException` 400 | Cho phép tệp docx vào DB | PASS |
| U5 | B22 | ContentType `text/plain` | `validateContentType` | Ném `EVIDENCE_FILE_TYPE_UNSUPPORTED` | Ngoại lệ `AppException` 400 | Cho phép tệp text | PASS |
| U6 | B23 | Dung lượng 5.242.880 bytes (đúng 5 MB) | `validateSize(size, 5242880)` | Không ném lỗi | Hợp lệ | Chặn sai tệp ở mốc cận biên 5 MB | PASS |
| U7 | B23 | Dung lượng 5.242.881 bytes (vượt 1 byte) | `validateSize(size, 5242880)` | Ném `EVIDENCE_FILE_SIZE_EXCEEDED` | Ngoại lệ `AppException` 400 | Cho phép tệp vượt giới hạn 5 MB | PASS |
| U8 | B23 | Dung lượng 6.291.456 bytes (6 MB) | `validateSize(size, 5242880)` | Ném `EVIDENCE_FILE_SIZE_EXCEEDED` | Ngoại lệ `AppException` 400 | Cho phép tệp 6 MB | PASS |
| U9 | B23 | Dung lượng 0 bytes | `validateSize(0, 5242880)` | Ném `EVIDENCE_FILE_EMPTY` | Ngoại lệ `AppException` 400 | Cho phép tệp rỗng | PASS |
| U10 | B24 | Số tệp hiện tại là 4, max 5 | `validateCount(4, 5)` | Không ném lỗi | Hợp lệ | Chặn nhầm tệp thứ 5 | PASS |
| U11 | B24 | Số tệp hiện tại là 5, max 5 | `validateCount(5, 5)` | Ném `EVIDENCE_FILE_COUNT_EXCEEDED` | Ngoại lệ `AppException` 400 | Cho phép tải lên tệp thứ 6 | PASS |
| U12 | B27 | Mảng byte nội dung chuỗi `"UniPass"` | `sha256(bytes)` | Trả về hash hex chính xác | Bằng hash SHA-256 chuẩn | Sai thuật toán tính SHA-256 | PASS |
| U13 | B12 | Chuỗi lý do từ chối rỗng hoặc toàn khoảng trắng | Kiểm tra validator | Vi phạm ràng buộc | Bị từ chối | Cho phép từ chối không có lý do | PASS |
| U14 | B12 | Chuỗi lý do từ chối 501 ký tự | Kiểm tra validator | Vi phạm `@Size(max = 500)` | Bị từ chối | Cho phép lý do vượt quá 500 ký tự | PASS |
| U15 | B4, B5 | Cự ly 50.000 mét | Chuyển đổi mét sang km | Trả về 50.0 km | Giá trị 50.0 | Sai công thức quy đổi mét sang km | PASS |
| U16 | B4, B5 | Cự ly 40.000 mét | Chuyển đổi mét sang km | Trả về 40.0 km | Giá trị 40.0 | Sai công thức quy đổi mét sang km | PASS |
| U17 | B18 | `RunNo` `CLR-20261001-001`, tổ chức `TRANSERCO`, version 2 | `SettlementNumbers.statementNo(...)` | `CLR-20261001-001-TRANSERCO-V2` | Đúng mẫu srs-08 | Sai mẫu số sao kê cho version mới | PASS |

## 3. Supabase Storage Unit Tests (`SupabaseEvidenceStorageTest.java`)

| Id | Spec section | Given | When | Then | Oracle | Catches | Result |
|---|---|---|---|---|---|---|---|
| S1 | B26 | Tệp nhị phân hợp lệ | Gọi `store(key, ...)` | Gửi `POST` đến `/storage/v1/object/evidence/{key}` kèm header `apikey`, `Authorization`, `Content-Type`, `x-upsert: true` | HTTP 200/201, trả về key | Sai URL hoặc thiếu header xác thực Supabase | PASS |
| S2 | B26 | Supabase Storage trả về lỗi HTTP 500 | Gọi `store(key, ...)` | Ném `AppException(UNCATEGORIZED_EXCEPTION)` | Ngoại lệ 500 | Bỏ qua lỗi phản hồi từ Supabase | PASS |
| S3 | B26 | Khóa tệp hợp lệ trên Supabase | Gọi `loadAsResource(key)` | Gửi `GET` đến endpoint authenticated và trả về `ByteArrayResource` | HTTP 200, nội dung và filename chính xác | Lỗi tải tệp hoặc sai định dạng Resource | PASS |
| S4 | B26 | Khóa tệp không tồn tại trên Supabase (404) | Gọi `loadAsResource(key)` | Ném `AppException(EVIDENCE_NOT_FOUND)` | Ngoại lệ 404 | Trả về null thay vì ném lỗi | PASS |
| S5 | B26 | Khóa tệp cần xóa | Gọi `delete(key)` | Gửi `DELETE` đến Supabase Storage endpoint kèm header | HTTP 200/204 | Sai phương thức hoặc endpoint xóa | PASS |
| S6 | B26 | Kiểm tra tồn tại tệp | Gọi `exists(key)` | Trả về `true` khi 200, `false` khi 404 | Boolean | Sai kết quả kiểm tra sự tồn tại | PASS |
| S7 | B26 | Gặp lỗi I/O kết nối mạng khi tải tệp lên Supabase | Gọi `store(key, ...)` | Ném `AppException(UNCATEGORIZED_EXCEPTION)` | Ngoại lệ I/O | Nuốt lỗi kết nối Supabase Storage | PASS |

## 4. Kết quả chạy kiểm thử

- **Thời gian chạy:** 2026-11-01 03:00:11
- **Lệnh chạy:** `mvnw.cmd test -Dtest="EvidenceValidatorTest,SupabaseEvidenceStorageTest,OperatorStatementScenarioTest"`
- **Kết quả:**
  - `vn.unipass.service.calculator.EvidenceValidatorTest`: 17/17 tests passed (0 failures, 0 errors, 0 skipped).
  - `vn.unipass.service.impl.SupabaseEvidenceStorageTest`: 7/7 tests passed (0 failures, 0 errors, 0 skipped).
  - `vn.unipass.clearing.OperatorStatementScenarioTest`: 25/25 tests passed (0 failures, 0 errors, 0 skipped).
  - **Tổng cộng: 49/49 tests passed (100% PASS)**.
