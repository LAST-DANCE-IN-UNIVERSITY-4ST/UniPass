Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: `.vibe/UNI-29/SPECS.md` §6, `.vibe/UNI-29/PLAN.md`, `.vibe/UNI-29/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm khóa chống gửi trùng

## 3.1. Kiến trúc

### 3.1.1. Website
Spec không nêu phần này. Task này không có màn hình và không có endpoint.

### 3.1.2. Backend
Spring Boot 3.4, Java 21. `IdempotencyServiceImpl` giữ luồng, `IdempotencyKeyJdbcRepository` đọc và ghi bảng. Quy tắc thuần ở `service.calculator.IdempotencyKeys` (ghép khóa, kiểm độ dài, SHA-256, hạn 7 ngày).

### 3.1.3. PostgreSQL
PostgreSQL 16. Không thêm migration; dùng bảng `tblIdempotencyKey` có sẵn ở V12.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo
Thêm hai enum (`IdempotencyScope`, `IdempotencyStatus`), hai record (`IdempotencyRequest`, `IdempotentResult`), `IdempotencyKeys`, repository, service cùng bản cài, và một mã lỗi mới `IDEMPOTENCY_KEY_INVALID` (400). `IDEMPOTENCY_CONFLICT` (409) có sẵn được dùng lại.

### 3.2.2. Các API
Không có endpoint. Hàm `IdempotencyService.execute` là giao diện Java cho các task bán vé. `docs/api/` không đổi (`scripts/unipass.sh docs` cho `check=ok`).

### 3.2.3. Cơ sở dữ liệu và kết nối
Khóa lưu, phần việc của người gọi và dòng sổ cùng nằm trong một transaction. Lần gửi đồng thời được chặn bằng khóa tư vấn của PostgreSQL (`pg_try_advisory_xact_lock`), nên lần hai nhận 409 ngay, không chờ.

## 3.3. Cài đặt phía client
Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker. Test kịch bản dùng database `unipass_wallet_test`. Vì chưa có lệnh thanh toán vé thật, test dùng một lệnh thanh toán chỉ có trong thư mục test: nó ghi một dòng `tblPayment` và một dòng sổ `TICKET_PURCHASE` `DR` qua `LedgerService`. Lệnh chạy: `scripts/unipass.sh test IdempotencyScenarioTest,IdempotencyKeysTest`.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Lần đầu | T1 | Một dòng khóa `COMPLETED`, mã phản hồi 200, `ExpiresAt` đúng 7 ngày sau, một dòng sổ trừ 500.000, số dư 100.000 | Đạt |
| Gửi lại | T2 | Cùng khóa, cùng nội dung: trả đúng kết quả lần đầu, vẫn một dòng sổ, số dư vẫn 100.000 | Đạt |
| Khác nội dung | T3 | Cùng khóa nhưng số tiền khác: 409, không đổi gì, sau đó lặp đúng nội dung đầu vẫn nhận bản lặp | Đạt |
| Lỗi rồi thử lại | T4 | Thiếu số dư: không còn dòng khóa, thanh toán hay dòng sổ; sau khi nạp tiền, cùng khóa chạy thành công một lần; lần ba là bản lặp | Đạt |
| Đồng thời | T5, T11 | Bốn lệnh cùng lúc chỉ trừ một lần, mỗi lệnh hoặc thành công hoặc 409; khi lần đầu còn chạy, lần hai nhận 409 ngay | Đạt |
| Người dùng và loại | T6, T7, T10 | Hai người dùng cùng mã chạy độc lập; loại đơn và loại thanh toán tách biệt; hệ thống gọi dùng đoạn `SYSTEM` | Đạt |
| Hết hạn | T8 | Trước 7 ngày vẫn là bản lặp; sau 7 ngày coi như mới, có hai dòng sổ, vẫn một dòng khóa | Đạt |
| Độ dài khóa | T9 | Rỗng, toàn khoảng trắng, 71 ký tự: 400, không chạy gì; 70 ký tự với loại dài nhất vừa đúng cột 120 | Đạt |
| Kiểm tĩnh | T12 | Không migration mới, bảng chỉ qua repository, không mã thử trong `src/main`, không controller đổi | Đạt |

**Hàng kiểm thử đơn vị (`IdempotencyKeysTest`, 13 test cho U1 đến U7):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1, U2 | Khóa lưu có ba đoạn; hệ thống gọi dùng `SYSTEM` | Đạt |
| U3 | Khóa của khách 1 và 70 ký tự đạt, tổng dài nhất đúng 120; rỗng, trắng, 71 bị từ chối | Đạt |
| U4 | SHA-256 của `abc` đúng vectơ chuẩn, ổn định, đổi một ký tự thì khác | Đạt |
| U5, U6 | Hạn là 7 ngày sau; đúng bằng `ExpiresAt` vẫn còn hạn, sau đó mới hết | Đạt |
| U7 | Dấu vân tay rỗng bị từ chối | Đạt |

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC`; quyết định thiết kế D1 đến D6 chờ người dùng xác nhận.

## 3.5. Các giao diện kết quả
Spec không nêu phần này.

Kết đoạn: 11 ca kịch bản và 7 hàng đơn vị của chức năng khóa chống gửi trùng đều đạt trên PostgreSQL thật, cùng 371 test của cả dự án. Gọi thanh toán hai lần cùng khóa chỉ trừ tiền một lần, và lệnh lỗi để lại không dấu vết nên gửi lại cùng khóa được. Lệnh tạo đơn và thanh toán vé thật chưa có; chúng sẽ dùng dịch vụ này ở task bán vé.
