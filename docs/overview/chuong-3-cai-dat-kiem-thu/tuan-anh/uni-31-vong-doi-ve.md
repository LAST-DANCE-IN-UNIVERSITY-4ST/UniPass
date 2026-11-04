Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-31
Nguồn tham chiếu: `.vibe/UNI-31/SPECS.md` §6, `.vibe/UNI-31/PLAN.md`, `.vibe/UNI-31/TEST.md`

# Chương 3 — Cài đặt và thử nghiệm vòng đời vé (TicketLifecycle)

## 3.1. Kiến trúc

### 3.1.1. Website

Spec không nêu phần này. Task này chỉ có backend, không có endpoint HTTP.

### 3.1.2. Backend

Spring Boot 3.4, Java 21. Interface `TicketLifecycle` (`service/`), triển khai `TicketLifecycleServiceImpl` giữ luồng và giao dịch. Quy tắc thuần nằm ở `service.calculator.TicketLifecycleCalculator` (còn hạn, cộng `ValidityDays`, chọn vé khi có nhiều hàng).

### 3.1.3. PostgreSQL

PostgreSQL 16. Không migration mới; dùng lại `tblPassengerTicket`, `tblTicketProduct` từ V08/V06.

## 3.2. Cài đặt phía server

### 3.2.1. Khởi tạo

Thêm một interface (`TicketLifecycle`), một impl (`TicketLifecycleServiceImpl`), một calculator (`TicketLifecycleCalculator`), một DTO (`TicketActivationResult`, kiểu `record`), một mapper (`TicketLifecycleMapper`), hai mã lỗi mới (`PASSENGER_TICKET_NOT_USABLE`, `CONCURRENT_UPDATE_CONFLICT` — mã sau thêm ở vòng sửa review F2). Thêm một phương thức dẫn xuất (`findByTransitAccountIdAndStatusIn`) vào `PassengerTicketRepository` đã có.

### 3.2.2. Các API

Không có endpoint. `scripts/unipass.sh docs`: `export=ok`, `check=ok`, `docs/api/` không đổi.

### 3.2.3. Cơ sở dữ liệu và kết nối

`isUsable` và `activateOnFirstTap` đều chạy qua `TransactionTemplate` riêng từng lần gọi; vé đã `ACTIVE` quá hạn được tự ghi `EXPIRED` ngay trong giao dịch đọc, không cần job riêng. Khóa lạc quan (`RowVersion` trên `BaseEntity`) chặn hai lần quẹt cùng lúc ghi đè nhau; sau `auto-review` vòng 1 (F2), khi `RowVersion` báo xung đột (`ObjectOptimisticLockingFailureException`), giao diện không có controller để dịch lỗi hạ tầng này, nên `withRetry` đọc lại và thử lại tối đa 3 lần (`MAX_ATTEMPTS`), hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)` — không có `RuntimeException` nào của Spring lộ ra module Đo.

## 3.3. Cài đặt phía client

Spec không nêu phần này.

## 3.4. Chạy thử nghiệm

**Môi trường:** Linux, JDK 21, PostgreSQL 16 chạy bằng Docker, database `unipass_wallet_test`. Module Đo chưa nối nên test gọi trực tiếp bean `TicketLifecycle`, như module Đo sẽ gọi lúc quẹt (không HTTP, không đăng nhập). Lệnh chạy: `scripts/unipass.sh test`. `auto-review` vòng 1 tìm hai Major (F1, F2 — xem chương 2, mục 2.5); sau khi sửa và thêm T12, T13, U12, U13, cả bộ 547 test. `auto-review-round2` cho 3/3, nêu thêm một ca còn thiếu (G2: chưa kiểm đồng thời cho `activateOnFirstTap`); thêm T14, cả bộ: 548 test, 0 lỗi.

| Nhóm | Ca | Nội dung chính | Kết quả |
|---|---|---|---|
| Kích hoạt | T1, T2, T3 | Vé ngày/tuần/tháng: `ValidTo = ActivatedAt + 1/7/30` ngày | Đạt |
| Còn hạn | T4, T5, T6 | Vé `ISSUED` luôn còn hạn; `ACTIVE` còn hạn trước `ValidTo`; quá hạn bị từ chối | Đạt |
| Idempotent | T7 | Gọi kích hoạt lần hai trên vé đã `ACTIVE` không đổi gì | Đạt |
| Không có vé | T8 | Tài khoản không có vé `ISSUED`/`ACTIVE`: `isUsable` false, kích hoạt ném lỗi | Đạt |
| Tự hết hạn | T9 | Vé `ACTIVE` quá `ValidTo`: `isUsable` false và tự ghi `EXPIRED`, không cần job | Đạt |
| Nhiều vé | T10 | Tài khoản có vé `ACTIVE` còn hạn và vé `ISSUED` mới hơn: chọn đúng vé `ACTIVE` | Đạt |
| Không chạm ví | T11 | `grep` xác nhận `TicketLifecycleServiceImpl` không có `WalletService`/`RideWalletService` | Đạt |
| `ACTIVE` quá hạn cạnh `ISSUED` còn dùng được (sửa F1) | T12 | Vé `ACTIVE` đã quá `ValidTo` (chưa bị dọn) đứng cạnh một vé `ISSUED` còn dùng được: không bị chặn bởi vé `ACTIVE` hết hạn, chọn và kích hoạt đúng vé `ISSUED` | Đạt |
| Đồng thời, không lộ lỗi hạ tầng (sửa F2) | T13 | Năm luồng đồng thời gọi `isUsable` trên cùng một vé `ACTIVE` đã quá `ValidTo`: cả năm trả `false`, không luồng nào ném lỗi hạ tầng (khóa lạc quan tự thử lại qua `withRetry`), vé cuối cùng là `EXPIRED` | Đạt |
| Đồng thời cho kích hoạt (round 2, G2) | T14 | Năm luồng đồng thời gọi `activateOnFirstTap` trên cùng một vé `ISSUED`: cả năm trả cùng `Status/ValidFrom/ValidTo`, không luồng nào ném lỗi hạ tầng, vé cuối cùng là `ACTIVE` | Đạt |

**Hàng kiểm thử đơn vị (16 test cho U1 đến U13 — Calculator 15 + Mapper 1, U4 có 4 biến thể tham số hóa):**

| Hàng | Nội dung | Kết quả |
|---|---|---|
| U1, U2, U3, U4 | Còn hạn: `ISSUED` luôn đúng; `ACTIVE` đúng hướng so sánh `ValidTo`; bốn trạng thái còn lại luôn sai | Đạt |
| U5, U6, U7 | Cộng `ValidityDays` 1, 7, 30 ngày, không cộng ngày lễ | Đạt |
| U8, U9, U10 | Chọn vé: ưu tiên `ACTIVE`; không có `ACTIVE` thì `ISSUED` mới nhất; rỗng không phải lỗi | Đạt |
| U11 | Mapper chép đúng bốn trường, không tính lại | Đạt |
| U12 (sửa F1) | `pick([ACTIVE đã quá ValidTo, ISSUED còn dùng được], at)`: chọn hàng `ISSUED`, không chọn nhầm vé `ACTIVE` đã hết hạn chỉ vì nó là `ACTIVE` | Đạt |
| U13 (sửa F1) | `pick([ACTIVE đã quá ValidTo], at)` khi không có hàng nào khác: vẫn trả hàng `ACTIVE` đó (không rỗng), để nơi gọi tự ghi `EXPIRED` | Đạt |

Chạy riêng từng lớp sau khi sửa: `TicketLifecycleCalculatorTest` 15/15, `TicketLifecycleMapperTest` 1/1, `TicketLifecycleScenarioTest` 13/13, cả bộ 548/548, 0 lỗi.

**Đối chiếu spec** (chép từ SPECS.md §6). Kết luận: `KHỚP SPEC` (sau khi sửa F1, F2 theo `auto-review` vòng 1, và G2 theo `auto-review-round2`; xem `.vibe/UNI-31/REVIEW.md`, `REVIEW-2.md`).
