# Delivery: UNI-31 — Vòng đời vé (TicketLifecycle)

## Tóm tắt

Triển khai giao diện liên module `TicketLifecycle` (UP-SALE-09): bên cung cấp là Tuấn Anh (module Thu), bên dùng là Bảo (module Đo). Lần đầu có mã cho giao diện này — trước đó UNI-30 đã phát vé thời gian ở `ISSUED` nhưng để trống việc kích hoạt, và chính UNI-30 ghi rõ "việc này thuộc task khác".

Hai hàm, không có HTTP endpoint (gọi bean-to-bean trong tiến trình, giống `RideWalletService` của UNI-27):

- `isUsable(transitAccountId, at)`: vé thời gian của tài khoản còn dùng được tại `at` không. `ISSUED` luôn còn hạn; `ACTIVE` còn hạn nếu chưa qua `ValidTo`; các trạng thái khác hoặc không có vé nào → `false` (không phải lỗi).
- `activateOnFirstTap(transitAccountId, at)`: chuyển `ISSUED` sang `ACTIVE` ở lần quẹt hợp lệ đầu, đặt `ActivatedAt`/`ValidFrom`/`ValidTo = ValidFrom + ValidityDays` của sản phẩm (1/7/30 ngày). Gọi lại khi đã `ACTIVE` không đổi gì (idempotent).

Cả hai hàm tự phát hiện và ghi `EXPIRED` cho vé `ACTIVE` đã quá hạn ngay lúc gọi — không viết job định kỳ (quyết định SPECS Q2). Không đụng `AllocationStatus` (thuộc task phân bổ DTi riêng). Không có mã nào gọi `WalletService`/`RideWalletService` — vé thời gian không bao giờ trừ ví.

**Sửa sau review (trước khi `KHỚP SPEC`):** `auto-review` vòng 1 tìm hai Major: (F1) hàm chọn vé không lọc "còn hạn" theo đúng Q5 đã chốt, khiến một vé `ACTIVE` đã hết hạn chưa được dọn có thể chặn nhầm một vé `ISSUED` còn dùng được; (F2) lỗi khóa lạc quan đồng thời (`ObjectOptimisticLockingFailureException`) có thể lộ ra ngoài vì giao diện không qua controller. Đã sửa cả hai: hàm chọn vé nhận thêm thời điểm quẹt để lọc đúng "còn hạn"; hai hàm chạy qua `TransactionTemplate` riêng từng lần gọi, tự thử lại tối đa 3 lần khi xung đột, hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)`. `auto-review-round2` cho 3/3, hai ghi chú Minor cũng đã sửa (thêm một ca test đồng thời còn thiếu, sửa một câu ghi chú tài liệu).

## Kết quả review (bước 4)

- `REVIEW.md` (round 1): ban đầu `KHÔNG KHỚP` (2 Major F1, F2) — đã sửa, chạy lại.
- `REVIEW-2.md` (round 2): **3/3**, 2 Minor không chặn — đã sửa cả hai.
- `SPECS.md` §6: kết luận cuối **`KHỚP SPEC`**.

## Kết quả test (bước 4)

- `TicketLifecycleCalculatorTest`: 15/15 (U1-U13, U4 có 4 biến thể).
- `TicketLifecycleMapperTest`: 1/1 (U11).
- `TicketLifecycleScenarioTest`: 13/13 (T1-T10, T12-T14).
- Cả bộ `scripts/unipass.sh test`: **548/548, 0 lỗi, 0 thất bại**.
- `scripts/unipass.sh docs`: `export=ok`, `check=ok`, không đổi `docs/api/` (không có endpoint).

## File đã stage

Mã sản xuất:
- `server/src/main/java/vn/unipass/service/TicketLifecycle.java` (mới)
- `server/src/main/java/vn/unipass/service/impl/TicketLifecycleServiceImpl.java` (mới)
- `server/src/main/java/vn/unipass/service/calculator/TicketLifecycleCalculator.java` (mới)
- `server/src/main/java/vn/unipass/dto/response/ticket/TicketActivationResult.java` (mới)
- `server/src/main/java/vn/unipass/mapper/TicketLifecycleMapper.java` (mới)
- `server/src/main/java/vn/unipass/repository/PassengerTicketRepository.java` (thêm một phương thức dẫn xuất)
- `server/src/main/java/vn/unipass/exception/ErrorCode.java` (thêm `PASSENGER_TICKET_NOT_USABLE`, `CONCURRENT_UPDATE_CONFLICT`)

Tài liệu liên module:
- `docs/specs/architecture/03-giao-dien-module.md` (chữ ký hai hàm đã chốt cho dòng `TicketLifecycle`)

Test (bước 4, mới):
- `server/src/test/java/vn/unipass/service/calculator/TicketLifecycleCalculatorTest.java`
- `server/src/test/java/vn/unipass/mapper/TicketLifecycleMapperTest.java`
- `server/src/test/java/vn/unipass/wallet/TicketLifecycleScenarioTest.java`

Docs:
- `docs/overview/chuong-1-co-so/tuan-anh/uni-31-vong-doi-ve.md`
- `docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-31-vong-doi-ve.md`
- `docs/overview/chuong-3-cai-dat-kiem-thu/tuan-anh/uni-31-vong-doi-ve.md`
- `docs/overview/00-muc-luc.md` (thêm dòng UNI-31)

Nhật ký task (toàn bộ thư mục):
- `.vibe/UNI-31/` (`SESSION.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `REVIEW.md`, `REVIEW-2.md`, `DELIVERY.md`)

Không stage: `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (không thuộc task này), `.cursor/agent-gate.json` (file trạng thái, không commit).

## Commit message đề xuất

```
UNI-31: thêm giao diện TicketLifecycle — kiểm hạn và kích hoạt vé thời gian ở lần quẹt đầu
```

## Chạy và deploy

Không có migration, không bảng mới, không thư viện mới, không endpoint mới, không đổi biến môi trường. Chưa có mã phía Bảo gọi thật interface này (module Đo chưa nối) — khi Bảo xây `RideService`/tap-in, đọc chữ ký đã chốt ở `docs/specs/architecture/03-giao-dien-module.md` dòng `TicketLifecycle`. Chạy lại bình thường:

```
scripts/unipass.sh test
scripts/unipass.sh docs
```

Không cần bước deploy riêng ngoài build lại backend như thường lệ.

## Biến môi trường

Không có biến môi trường mới hoặc thay đổi.

## Thay đổi thiết kế cần báo team

Không có. Task không đổi, không xóa, không đổi tên và không di chuyển bảng hay cột nào — dùng lại đúng các cột đã có từ UNI-30 (`Status`, `ActivatedAt`, `ValidFrom`, `ValidTo` trên `tblPassengerTicket`; `ValidityDays` trên `tblTicketProduct`). Chữ ký giao diện `TicketLifecycle` là **lần đầu chốt** (trước đó chỉ có mô tả nghiệp vụ, chưa có mã) — đã ghi vào `docs/specs/architecture/03-giao-dien-module.md` theo đúng quy tắc liên module; Bảo cần đọc dòng này trước khi viết mã gọi thật.
