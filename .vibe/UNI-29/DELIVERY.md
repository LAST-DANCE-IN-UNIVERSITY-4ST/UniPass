# Delivery: UNI-29

## What landed

Khóa chống gửi trùng (idempotency) cho lệnh tạo đơn và thanh toán (module Thu, Tuấn Anh). Spec: `.vibe/UNI-29/SPECS.md` (Q1 đến Q10 có Answer). Kết quả: 371/371 test đạt, 27 test của UNI-29.

- **Dịch vụ dùng chung (UP-PLT-01).** `IdempotencyService.execute(request, responseType, action)` chạy một lệnh một lần theo khóa. Hàm Java, không HTTP, để các task bán vé gọi cho lệnh tạo đơn và thanh toán.
- **Cùng khóa, cùng nội dung (UP-SALE-05).** Lần đầu: phần việc chạy trong cùng transaction với dòng khóa, kết quả lưu vào `tblIdempotencyKey` (`COMPLETED`, mã phản hồi, nội dung JSON). Lần sau: trả đúng kết quả đã lưu với `replayed = true`, không chạy lại. Gọi thanh toán hai lần cùng khóa chỉ có một dòng sổ `DR`.
- **Cùng khóa, khác nội dung, hoặc lần đầu còn chạy.** `IDEMPOTENCY_CONFLICT` (409) ngay, không chờ (Q3). Dùng khóa tư vấn của PostgreSQL gắn với transaction (D1).
- **Lần đầu lỗi (Q4 b, Q5).** Transaction hoàn tác, dòng khóa biến mất cùng các thay đổi khác; gửi lại cùng khóa chạy lại từ đầu. Ví dụ: thiếu số dư, nạp thêm, gửi lại cùng khóa thì thành công một lần.
- **Khóa lưu (Q2, Q9, Q10 a).** `<TICKET_ORDER|PAYMENT>:<mã người dùng hoặc SYSTEM>:<khóa của khách>`. Khóa của khách 1 đến 70 ký tự; sai thì `IDEMPOTENCY_KEY_INVALID` (400, mã lỗi mới). Dài nhất đúng 120, vừa cột. Hai người dùng cùng mã chạy độc lập, không lộ kết quả cho nhau.
- **Dấu vân tay (Q7 a).** Người gọi nối các trường nghiệp vụ theo thứ tự cố định; chỉ SHA-256 (64 hex) được lưu ở `RequestHash`.
- **Hết hạn (Q6).** Dòng giữ 7 ngày (`ExpiresAt`); quá hạn coi như không có và bị thay bằng dòng mới. Đúng bằng `ExpiresAt` vẫn còn hạn (D4). Chưa có job dọn.
- Không migration (bảng có sẵn từ V12), không thư viện mới, không endpoint. UNI-26 (`providerTxnId`) và UNI-27 (theo chuyến đi) giữ nguyên cách chống trùng cũ (Q1 a).

Quyết định thiết kế chờ nhóm biết (PLAN §3, đã xác nhận ở `approve 4`): D1 khóa tư vấn PostgreSQL; D2 không bao giờ ghi `FAILED`; D3 xóa rồi thêm dòng quá hạn; D4 ranh giới hạn; D5 không cắt khoảng trắng khóa của khách; D6 mã phản hồi do người gọi truyền vào.

Việc cần báo người làm task bán vé (Tuấn Anh): hai lệnh thật (tạo đơn, thanh toán) cần gọi `IdempotencyService.execute` với loại `TICKET_ORDER` hoặc `PAYMENT`, truyền `UserAccountId` của người đăng nhập, dấu vân tay là các trường nghiệp vụ, và phải để lỗi nghiệp vụ lan ra ngoài (không bắt `AppException` rồi vẫn commit), nếu không dòng khóa không được hoàn tác. Tên header HTTP chứa khóa của khách chưa được chốt (Q2 (4)): chốt ở task đó.

Chưa làm (đề xuất, SPECS §6): G1 job dọn dòng quá hạn; G2 chuyển nạp ví và giữ cước sang bảng này; G3 va chạm băm khóa tư vấn gây 409 oan cực hiếm; G4 `tblPayment.Direction` là `char(2)` nên không ghi được `OUT` (hoàn tiền), cần quyết khi làm task hoàn tiền.

## Files to add

Danh sách đầy đủ ở mục "Files staged".

## Files staged

Mã server (`server/src/main/java/vn/unipass/`):
- `exception/ErrorCode.java` (sửa: thêm `IDEMPOTENCY_KEY_INVALID`)
- `enums/{IdempotencyScope,IdempotencyStatus}.java`, `domain/idempotency/{IdempotencyRequest,IdempotentResult}.java`, `service/calculator/IdempotencyKeys.java` (mới)
- `repository/IdempotencyKeyJdbcRepository.java`, `service/IdempotencyService.java`, `service/impl/IdempotencyServiceImpl.java` (mới)

Test (`server/src/test/java/vn/unipass/`): `wallet/IdempotencyScenarioTest.java`, `service/calculator/IdempotencyKeysTest.java` (mới). `WalletScenarioSupport` không đổi.

Tài liệu: `docs/overview/00-muc-luc.md` và ba trang `uni-29-khoa-chong-gui-trung.md` (chương 1, 2, 3). `docs/api/` không đổi (task không có endpoint).

Nhật ký task: cả thư mục `.vibe/UNI-29/`.

Không stage: `.mcp.json`, `docs/report/diagrams/`, `docs/report/review-pr-41.md` (không thuộc task), `.cursor/agent-gate.json`. `.env` và `.env.example` không được đụng.

## Commit message

`UNI-29: run order and payment commands once per idempotency key and replay the first answer`

## Human does this

1. Xem lại các file đã stage (`git diff --cached --stat`).
2. Commit với message ở trên.
3. Báo người làm task bán vé các việc ở mục "What landed".
4. Hỏi người sở hữu bảng thanh toán về G4 (`Direction` là `char(2)`) trước khi làm task hoàn tiền.

## Run

- Test: `scripts/unipass.sh test` (cả bộ) hoặc `scripts/unipass.sh test IdempotencyScenarioTest,IdempotencyKeysTest`.
- API docs: `scripts/unipass.sh docs` (kết thúc bằng `check=ok`; không đổi).
- Không có migration mới. Không cần thay `.env`.

## Config

Không có biến môi trường mới. Các hằng số (khóa của khách tối đa 70 ký tự, khóa lưu tối đa 120, giữ 7 ngày) là quyết định của nhóm ghi trong `IdempotencyKeys`, không phải bí mật.

## Tests that passed

`scripts/unipass.sh test` ngày 29/10/2026: **371 test, 0 lỗi, 0 bỏ qua, BUILD SUCCESS**. 27 test của UNI-29: `IdempotencyScenarioTest` 14 (T1 đến T11, T9 gồm 4 lần chạy), `IdempotencyKeysTest` 13 (U1 đến U7). T12 là kiểm tĩnh bằng lệnh, ghi ở `TEST.md`. `scripts/unipass.sh docs`: `export=ok`, `check=ok`, `docs/api` không đổi.

## Thay đổi thiết kế cần báo team

Không có bảng hay cột nào bị bỏ, đổi tên hay chuyển. Task chỉ thêm mã đọc và ghi bảng `tblIdempotencyKey` (bảng của Tuấn Anh, có sẵn từ V12) và một mã lỗi mới. Phát hiện G4 (`tblPayment.Direction` là `char(2)` không chứa được `OUT`) chưa được sửa và chưa có quyết định; xem mục "What landed".
