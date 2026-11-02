Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: `.vibe/UNI-31/SPECS.md`, `.vibe/UNI-31/PLAN.md`, `docs/database/06-ticket-sales.md` §4.4, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế vòng đời vé (TicketLifecycle)

## 2.1. Yêu cầu chức năng

- Kiểm vé thời gian của một tài khoản còn hạn hay không tại một thời điểm, chỉ kiểm hạn, không kiểm tuyến (UP-SALE-09).
- Chuyển vé từ `ISSUED` sang `ACTIVE` ở lần quẹt hợp lệ đầu tiên, đặt `ActivatedAt`, `ValidFrom`, `ValidTo`.
- Gọi lại khi vé đã `ACTIVE` không đổi gì (idempotent), vì module Đo có thể gọi nhiều lần cho mỗi lần quẹt.
- Không trừ ví ở bất kỳ nhánh nào (vé thời gian không gắn với sổ cái).

## 2.2. Giao diện

Không có endpoint HTTP. Interface `vn.unipass.service.TicketLifecycle`, cung cấp bởi Tuấn Anh, dùng bởi Bảo:

| Hàm | Vào | Ra | Ghi chú |
|---|---|---|---|
| `isUsable` | `transitAccountId`, thời điểm quẹt | `boolean` | Chỉ đọc, không ghi gì ngoài việc tự sửa `EXPIRED` khi phát hiện quá hạn |
| `activateOnFirstTap` | `transitAccountId`, thời điểm quẹt | `TicketActivationResult` (mã vé, trạng thái, `ValidFrom`, `ValidTo`) | Ném lỗi khi tài khoản không có vé `ISSUED`/`ACTIVE` nào |

Không có người đăng nhập khi gọi, giống `RideWalletService` của UNI-27; module Đo gọi thẳng bean Spring, không qua HTTP.

## 2.3. Dữ liệu

Dùng lại `tblPassengerTicket` (`Status`, `ActivatedAt`, `ValidFrom`, `ValidTo`) và `tblTicketProduct.ValidityDays`, cả hai đã có từ UNI-23/UNI-30. Không thêm bảng, không thêm cột, không migration. Thêm một phương thức dẫn xuất (`findByTransitAccountIdAndStatusIn`) trên `PassengerTicketRepository`, và hai mã lỗi mới `PASSENGER_TICKET_NOT_USABLE` và `CONCURRENT_UPDATE_CONFLICT` (mã sau thêm ở vòng sửa review, xem 2.5).

## 2.4. Thứ tự xử lý

| Bước | Việc |
|---|---|
| 1 | Đọc các vé `ISSUED`/`ACTIVE` của tài khoản |
| 2 | Chọn một vé: `ACTIVE` **còn hạn tại thời điểm quẹt** có `ValidTo` xa nhất; nếu không có `ACTIVE` nào còn hạn, `ISSUED` mới mua nhất; nếu cả hai tập đều rỗng nhưng có một `ACTIVE` đã quá hạn, vẫn chọn hàng đó để bước 4 tự ghi `EXPIRED` |
| 3 | Không có vé nào: `isUsable` trả `false`; `activateOnFirstTap` ném lỗi |
| 4 | Vé `ACTIVE` đã quá `ValidTo`: tự ghi `EXPIRED` ngay lúc đó |
| 5 | `isUsable`: trả kết quả theo trạng thái hiện tại (sau bước 4) |
| 6 | `activateOnFirstTap`: đã `ACTIVE` thì trả nguyên, không ghi; đang `ISSUED` thì đặt `ActivatedAt`/`ValidFrom`/`ValidTo`/`ACTIVE` rồi lưu |

## 2.5. Quyết định thiết kế

- Hai hàm riêng (`isUsable` đọc, `activateOnFirstTap` ghi) thay vì một hàm gộp, để hàm kiểm hạn không có tác dụng phụ ngoài ý muốn (SPECS Q1).
- Không viết job định kỳ quét vé hết hạn; `isUsable`/`activateOnFirstTap` tự so `ValidTo` và tự ghi `EXPIRED` ngay lúc gọi (SPECS Q2). Không đụng `AllocationStatus` — việc đó thuộc task phân bổ DTi riêng.
- `UpdatedBy` khi hệ thống tự ghi (không có người đăng nhập) dùng `UserAccount.SYSTEM_ACCOUNT_ID`, giống tiền lệ `AuthServiceImpl` (SPECS Q4).
- Khi một tài khoản có nhiều vé thời gian cùng lúc, ưu tiên vé `ACTIVE` còn hạn hơn vé `ISSUED` mới mua (SPECS Q5) — quy tắc chọn riêng của task này, tài liệu chưa có sẵn.
- Chuyển entity sang DTO qua `TicketLifecycleMapper` (MapStruct), đích là một `record` (`TicketActivationResult`) — lần đầu dùng cách này trong mã, đã xác nhận MapStruct sinh đúng ở bước 4.
- **Sửa theo `auto-review` vòng 1 (F1, Major):** `TicketLifecycleCalculator.pick` lúc đầu chỉ lấy `max(ValidTo)` trong mọi hàng `status == ACTIVE`, không kiểm hàng đó còn hạn tại thời điểm quẹt hay không, nên một vé `ACTIVE` đã quá `ValidTo` (chưa ai sửa `Status`) có thể chặn nhầm một vé `ISSUED` còn dùng được. Đã thêm tham số `at` vào `pick`: chỉ lấy hàng `ACTIVE` thỏa `!at.isAfter(validTo)` trước khi so `ValidTo` xa nhất; chỉ rơi xuống nhánh `ISSUED` khi tập đó rỗng; nếu cả hai tập đều rỗng mà còn một hàng `ACTIVE` đã quá hạn, vẫn trả hàng đó để nơi gọi tự ghi `EXPIRED` (giữ đúng Q2 b). Thêm khóa phụ `PassengerTicketId` cho `Comparator` để kết quả hòa không phụ thuộc thứ tự trả về của Postgres (sửa luôn F3, Minor). Xem `TEST.md` T12, U12, U13.
- **Sửa theo `auto-review` vòng 1 (F2, Major):** Giao diện `TicketLifecycle` không có controller (gọi bean-to-bean, giống `RideWalletService`), nên `GlobalExceptionHandler` (`@RestControllerAdvice`) không chạy khi hai lần quẹt gần nhau cùng ghi `EXPIRED` lên một dòng và xung đột `RowVersion` (`@Version` trên `BaseEntity`): lỗi hạ tầng `ObjectOptimisticLockingFailureException` sẽ bay thẳng ra module Đo, trái quy tắc "domain throws `AppException(ErrorCode)`, không throw `RuntimeException`". Đã viết lại `isUsable`/`activateOnFirstTap` chạy qua `TransactionTemplate` riêng từng lần gọi (`withRetry`): bắt `ObjectOptimisticLockingFailureException`, đọc lại và thử lại tối đa 3 lần (`MAX_ATTEMPTS`); hết số lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)` (mã lỗi mới, 409). Xem `TEST.md` T13 (năm luồng đồng thời).

## 2.6. Điểm cần xác nhận

- Chữ ký hai hàm đã ghi vào `docs/specs/architecture/03-giao-dien-module.md` để Bảo đọc đúng khi viết mã gọi; chưa có mã nào ở phía Bảo gọi thật (RideService/tap-in chưa xây).
- Quy tắc chọn vé khi có nhiều hàng (Q5) là quy tắc tự đề xuất của task này, không trích từ một nguồn nghiệp vụ đã chốt — nên xác nhận lại khi Bảo thật sự nối vào.
- Số lần thử lại khi xung đột khóa lạc quan (`MAX_ATTEMPTS = 3`, sửa theo F2) là một lựa chọn kỹ thuật của vòng review, không phải một số đã chốt sẵn trong spec — nếu tải đồng thời thật tăng cao, nên xác nhận lại số này.
