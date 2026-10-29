# Plan: UNI-29 — Khóa chống gửi trùng (idempotency)

Status: `APPROVED` (auto-advance từ approve 1, 29/10/2026)
Spec: `.vibe/UNI-29/SPECS.md` (APPROVED 29/10/2026, Q1 đến Q10 có Answer)
Framework: Spring Boot 3.4, Java 21, PostgreSQL 16 (`unipass-spring-boot`, `unipass-backend`). Không migration (V12 đã có bảng và hai chỉ mục), không thư viện mới: băm bằng `MessageDigest` của JDK, JSON bằng `ObjectMapper` có sẵn, SQL bằng `JdbcTemplate` có sẵn.
Số cố định: task này **không** tính giá, cước hay phân bổ, nên không có ca cố định (8.595, hold/release, 216.585 + 83.415). Các số tiền trong test là đầu vào: vé tháng phổ thông 500.000 đồng (`docs/specs/architecture/02-cong-nghe-va-demo.md` §3). Số cố định của task: khóa client tối đa 70 ký tự (Q10 a), khóa lưu tối đa 120 (V12), giữ 7 ngày (Q6).

## 1. Files

| # | File (dưới `server/src/main/java/vn/unipass/`) | Làm gì | Spec |
|---|---|---|---|
| F1 | `enums/IdempotencyScope.java`, `enums/IdempotencyStatus.java` (mới) | Loại khóa `TICKET_ORDER`, `PAYMENT`; trạng thái `IN_PROGRESS`, `COMPLETED`, `FAILED` đúng CHECK của V12 | 1.1, 1.8, Q2 |
| F2 | `service/calculator/IdempotencyKeys.java` (mới) | Hàm thuần: ghép khóa lưu `<LOẠI>:<UserAccountId hoặc SYSTEM>:<khóa client>`; kiểm khóa client (không rỗng, ≤ 70 ký tự); SHA-256 dạng hex của dấu vân tay lệnh; `expiresAt = createdAt + 7 ngày`; `isExpired` (quá `ExpiresAt` là hết hạn) | 1.4, 1.7, Q2, Q6, Q7, Q9, Q10 |
| F3 | `domain/idempotency/IdempotencyRequest.java`, `domain/idempotency/IdempotentResult.java` (mới, record) | Vào: loại, người gọi (rỗng cho hệ thống), khóa client, dấu vân tay, mã phản hồi khi thành công. Ra: nội dung, mã phản hồi, cờ `replayed` | 1.2, Q8 |
| F4 | `repository/IdempotencyKeyJdbcRepository.java` (mới) | `tryLock(key)`: `pg_try_advisory_xact_lock(hashtextextended(key, 0))`; `find(key)`; `replaceWithInProgress(...)` (xóa dòng cũ cùng khóa rồi thêm dòng `IN_PROGRESS`); `complete(key, code, bodyJson)`. Chạy trong transaction của người gọi | 1.3, 1.6, Q3, Q5, Q6 |
| F5 | `service/IdempotencyService.java`, `service/impl/IdempotencyServiceImpl.java` (mới) | `execute(request, responseType, action)`: giao diện Java dùng chung cho tạo đơn và thanh toán, không HTTP (mục 2) | 1.1 đến 1.5, 1.7, 1.8, Q1 đến Q9 |
| F6 | `exception/ErrorCode.java` (sửa) | Thêm `IDEMPOTENCY_KEY_INVALID` (400). Dùng lại `IDEMPOTENCY_CONFLICT` (409) cho cả "khác nội dung" và "đang xử lý" (Q3) | Q2 (3), Q3 |
| F7 | `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/tuan-anh/uni-29-khoa-chong-gui-trung.md` (mới, 3 file) và `docs/overview/00-muc-luc.md` | Trang overview, viết sau khi test đạt (bước 4) | `unipass-overview-docs` |

Không đụng: migration, `tblTicketOrder`, `WalletService` (UNI-26 vẫn chống trùng bằng `providerTxnId`), `RideWalletService` (UNI-27), `LedgerService`, controller, `SecurityConfig`, `docker-compose.yml`, `.env`, `.env.example`. Không có endpoint nên không có phần API docs.

## 2. Thiết kế

**`execute`** (`@Transactional`, tham gia transaction của người gọi nếu có; Q5):
1. Ghép khóa lưu bằng `IdempotencyKeys.storedKey` (khóa client rỗng, toàn khoảng trắng hoặc quá 70 ký tự → `IDEMPOTENCY_KEY_INVALID` 400; khóa lưu của `TICKET_ORDER` với UUID dài đúng 120, vừa cột). Băm dấu vân tay thành `RequestHash`.
2. `tryLock(khóa lưu)` bằng khóa tư vấn của PostgreSQL gắn với transaction (D1). Không lấy được → ghi cảnh báo, `IDEMPOTENCY_CONFLICT` (409) ngay, không chờ (Q3).
3. `find`. Có dòng chưa hết hạn: `RequestHash` khác → `IDEMPOTENCY_CONFLICT`; `COMPLETED` → trả `ResponseCode` và `ResponseBody` đã lưu với `replayed = true`, **không chạy lại** `action`; `IN_PROGRESS` → `IDEMPOTENCY_CONFLICT` (không đến được khi mọi lệnh đi qua dịch vụ này, giữ để an toàn); `FAILED` → coi như chưa có (D2). Dòng đã quá `ExpiresAt` coi như không có (Q6).
4. Chưa có: `replaceWithInProgress` (`CreatedAt` = giờ của `Clock`, `ExpiresAt` = +7 ngày, `UserAccountId` = người gọi hoặc rỗng), chạy `action`, `complete` bằng `ResponseCode` và JSON của kết quả, trả `replayed = false`.
5. `action` ném lỗi (ví dụ `INSUFFICIENT_BALANCE`) → transaction hoàn tác, dòng khóa và mọi thứ `action` đã ghi biến mất. Gửi lại cùng khóa chạy lại từ đầu (Q4 b). Nhật ký `tblSystemLog` ghi bằng transaction riêng nên vẫn còn.

**Chống lộ dữ liệu** (Q9): khóa lưu luôn ghép từ người gọi đã đăng nhập, người khác không thể tạo đúng khóa lưu của người kia; hệ thống gọi dùng đoạn `SYSTEM`.

**Dấu vân tay** (Q7 a): người gọi nối các trường nghiệp vụ theo thứ tự cố định thành một chuỗi (ví dụ `"<transitAccountId>|<amountVnd>"`); dịch vụ chỉ băm chuỗi đó. Không băm nguyên văn body.

**Phản hồi lặp** (Q8): kết quả Java mang cờ `replayed`. Nội dung lưu bằng JSON (`ObjectMapper` của ứng dụng, lưu vào cột `jsonb`) và đọc lại theo `responseType`.

**Lệnh thanh toán để test** (Q1 a): `IdempotencyScenarioTest.PayCommand` (lớp trong thư mục test, không vào `src/main`): `pay(userId, transitAccountId, amountVnd, clientKey)` gọi `IdempotencyService.execute` với `PAYMENT`; `action` tạo một dòng `tblPayment` (`TICKET_PURCHASE`, `IN` = thu của hành khách, `SUCCEEDED`) rồi ghi dòng sổ `TICKET_PURCHASE` `DR` qua `LedgerService.post` với `LedgerSource.ofPayment`. Kết quả: `paymentId`, `ledgerEntryId`, `balanceVnd`.

## 3. Quyết định thiết kế đã chọn (không phải số tiền; bạn bác ở `approve 4` nếu không đồng ý)

| # | Quyết định | Vì sao | Nguồn |
|---|---|---|---|
| D1 | Chặn lần gửi đồng thời bằng khóa tư vấn gắn transaction, không dựa vào việc `INSERT` chờ khóa chính | Q3 muốn trả 409 ngay, Q5 muốn cùng một transaction. Nếu chỉ dùng `INSERT … ON CONFLICT`, lần gửi sau phải **chờ** lần đầu xong. Mã băm 64 bit có thể va chạm cực hiếm; khi đó lần gửi nhận 409 oan và thử lại được | Q3, Q5, 11 §4.3 |
| D2 | `FAILED` không bao giờ được ghi bởi dịch vụ này; nếu gặp dòng `FAILED` thì chạy lại | Q4 b + Q5: lỗi hoàn tác cả khóa nên không còn dòng để mang trạng thái `FAILED` | Q4, Q5 |
| D3 | Dòng quá hạn: xóa rồi thêm dòng mới trong lúc giữ khóa tư vấn, không `UPDATE` đè | Đơn giản và không đụng chỉ mục; không có job dọn | Q6, srs-11 §1.4 |
| D4 | `ExpiresAt` đúng bằng `CreatedAt` + 7 ngày; "quá `ExpiresAt`" nghĩa là giờ hiện tại **sau** `ExpiresAt` (đúng bằng thì vẫn còn hiệu lực) | Q6 ghi "quá"; ranh giới đúng bằng không ảnh hưởng nghiệp vụ nên chọn cách trên | Q6 |
| D5 | Khóa client không bị cắt khoảng trắng và không giới hạn bộ ký tự; chỉ yêu cầu không rỗng và ≤ 70 ký tự | Q2, Q10 chỉ nói độ dài. Khóa lưu có đoạn người gọi cố định 36 ký tự hoặc `SYSTEM` nên không gây nhập nhằng dù khóa client chứa `:` | Q2, Q10 |
| D6 | Mã phản hồi do người gọi truyền vào (`responseCode`, mặc định 200) và được lưu nguyên | 11 §4.3 lưu "HTTP/status nghiệp vụ đã trả"; phần HTTP của task bán vé quyết định 200 hay 201 | 11 §4.3, Q8 |

## 4. Test

| Việc | Giá trị |
|---|---|
| Scenario | `server/src/test/java/vn/unipass/wallet/IdempotencyScenarioTest.java` (mới, kế thừa `WalletScenarioSupport` để dùng ví, đồng hồ giả và cơ sở dữ liệu `unipass_wallet_test`): gọi `IdempotencyService` qua lệnh thanh toán của test, ca T1 đến T11 (T12 là review tĩnh). Không sửa `WalletScenarioSupport` |
| Unit | `server/src/test/java/vn/unipass/service/calculator/IdempotencyKeysTest.java` (mới, không Spring), hàng U1 đến U7 |
| Lệnh | `scripts/unipass.sh test IdempotencyScenarioTest,IdempotencyKeysTest` |
| Điều kiện chạy | `.env` và Postgres local (`node scripts/init-env.mjs`, `docker compose up -d postgres`). Bốn biến `FARE_MEDIUM_*` của UNI-28 cần có để ngữ cảnh ứng dụng khởi động |

## 5. API docs (`unipass-api-docs`)

Không có endpoint nào mới hoặc đổi. Không chạy `scripts/unipass.sh docs` để thêm tài liệu; `docs/api/` không đổi.

## 6. Overview (sau khi test đạt)

Ba file ở F7 và dòng mới trong `docs/overview/00-muc-luc.md`. Báo cáo luận văn (`docs/report/`) không cần sửa trong task này.

## 7. Thứ tự làm

F1 → F2 → F3 → F6 → F4 → F5 (bước 3). Test viết ở bước 4. Không làm bước nào ngoài danh sách trên.
