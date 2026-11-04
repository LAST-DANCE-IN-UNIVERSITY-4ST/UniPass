# Spec: UNI-31 — Vòng đời vé (TicketLifecycle)

Status: `APPROVED` (approve 1 ngày 02/11/2026; Q1 đến Q5 theo đề xuất)
Database: `docs/database/06-ticket-sales.md` §3, §4.4 (dòng 169-205), `docs/database/04-fare-product-catalog.md` §4.1 (`ValidityDays`, `RequiresScopeRoute`, `CoverageScope`), `docs/database/00-danh-gia-va-pham-vi.md`
SRS: `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-09. Giao diện: `docs/specs/architecture/03-giao-dien-module.md` dòng 34 (`TicketLifecycle`, cung cấp Tuấn Anh, dùng Bảo). Luồng mẫu: `docs/report/nghiep-vu-thu-va-do.md` dòng 106, 114, 155
Phụ thuộc: UNI-30 (đã có `tblPassengerTicket`, phát vé ở `ISSUED`, để trống `ActivatedAt`/`ValidFrom`/`ValidTo`; `SPECS.md` §1.8, §2 của UNI-30 ghi rõ việc này "không thuộc task này", để lại cho UNI-31). Việc "T8" mà ticket nhắc ("`RideQuery` trả thêm phương thức của chuyến...") là việc của Bảo dùng sau, không chặn mã của task này.
P0: có. `tblPassengerTicket` thuộc phần bán vé của Tuấn Anh (`00-danh-gia-va-pham-vi.md` §3). Không thêm bảng, không thêm cột — mọi cột cần (`Status`, `ActivatedAt`, `ValidFrom`, `ValidTo`) đã có từ UNI-30/V08.

Đây là **lần đầu triển khai** giao diện `TicketLifecycle` (03-giao-dien-module.md dòng 34 mới có mô tả nghiệp vụ, chưa có chữ ký hàm). Tuấn Anh là bên cung cấp, Bảo là bên dùng. Theo quy tắc liên module (`docs/report/00-phan-cong.md` "Quy tắc giữa hai người"), chữ ký hàm chốt ở task này phải được ghi vào `03-giao-dien-module.md` trong cùng PR và báo cho Bảo trước khi Bảo viết mã gọi nó.

## 1. Behavior

1.1 **Vé vào task này đang ở `ISSUED`, chưa kích hoạt.** Ba sản phẩm bán ra (vé ngày, tuần, tháng đa phương thức) đều `ActivationPolicy = ON_FIRST_USE`; UNI-30 phát vé ở `Status = ISSUED`, `ActivatedAt`/`ValidFrom`/`ValidTo` trống (UNI-30 §1.8; V18). Việc chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu là UP-SALE-09, nằm ở task này (UNI-30 §2 "task khác").

1.2 **Kích hoạt lần quẹt đầu (UP-SALE-09, 06 §4.4 bước 1).** Khi lần quẹt hợp lệ đầu xảy ra: `ActivatedAt = thời điểm quẹt`, `ValidFrom = ActivatedAt`, `ValidTo = ValidFrom + ValidityDays` (lấy từ `tblTicketProduct.ValidityDays` của vé — 1 ngày/tuần, 30 ngày/tháng theo V18), tính theo lịch ngày, không cộng ngày lễ (06 §4.4: "tính theo lịch ngày, không cộng ngày lễ"). `Status` đổi `ISSUED` → `ACTIVE` (06 §4.4 bước 2).

1.3 **Hàm kiểm vé còn hạn cho Bảo, chỉ kiểm hạn.** Ticket: "Hàm kiểm vé còn hạn cho Bảo (tap-in chỉ kiểm hạn)" — khớp `docs/report/nghiep-vu-thu-va-do.md` dòng 114 ("Quẹt lên: Đo (hỏi Thu về vé). Chỉ kiểm tra vé còn hạn, đúng tuyến, chưa khóa"): hàm này của Thu chỉ trả lời phần "còn hạn"; "đúng tuyến" không áp dụng vì ba sản phẩm seed đều `MULTIMODAL`, `RequiresScopeRoute = false` (04 §4.1; V18) — không có tuyến để kiểm. "Chưa khóa" (ví dụ `CANCELLED`) cũng nằm trong định nghĩa "còn hạn" của hàm này (xem Q3).

1.4 **Vé hết hạn bị từ chối, ví không bị trừ.** Ticket "Xong khi": vé hết hạn (`now` qua `ValidTo`) bị hàm kiểm từ chối; vé thời gian không gọi `RideWalletService`/`WalletService` ở bất kỳ nhánh nào của task này — khớp quy tắc khóa trong `CLAUDE.md`: "Period ticket: tap-in checks expiry only... does not debit the wallet" và 06 §6.2 phần "vé thời gian: tap-in chỉ kiểm tra hạn".

1.5 **Đầu vào của Bảo lúc quẹt không có `PassengerTicketId`.** `FareMediumService.findByQr` (UNI-28, mà Bảo đã dùng cho buýt điện tử) chỉ trả `fareMediumId`, `transitAccountId`, `mediumType` (`FareMediumLookup.java`) — không có `passengerTicketId`. Hàm `TicketLifecycle` nhận `transitAccountId` (và thời điểm quẹt), tự tìm vé thời gian đang dùng được của tài khoản đó, không nhận `passengerTicketId` làm tham số (xem Q1, Q2 cách chọn khi có nhiều vé).

1.6 **Không có người đăng nhập khi gọi.** Giống `RideWalletService` ("Called by the tap logic, so it checks no logged-in user and has no HTTP endpoint" — `RideWalletService.java`), hàm `TicketLifecycle` không có controller riêng, không có `@PreAuthorize`; việc ghi `CreatedBy`/`UpdatedBy` khi đổi trạng thái vé dùng `UserAccount.SYSTEM_ACCOUNT_ID`, giống tiền lệ `AuthServiceImpl.java:278` (xem Q4).

## 2. Out of scope

- Job định kỳ quét vé `ACTIVE` quá `ValidTo` để tự đổi `EXPIRED` và "đẩy phân bổ" (06 §4.4 bước 2, chữ "job"): xem Q2 — mặc định task này không viết job, hàm kiểm so `now` với `ValidTo` trực tiếp mỗi lần gọi.
- Đẩy `AllocationStatus`/`AllocationWindowStart`/`AllocationWindowEnd` khi vé hết hạn: thuộc task phân bổ DTi riêng (Q2 của `06-ticket-sales.md` §4.4 vẫn mở, Q14 của `08-revenue-clearing.md` cũng vậy). Task này không đổi `AllocationStatus`.
- "Đúng tuyến", "chưa khóa" theo nghĩa rộng (ví dụ khóa vì gian lận): không có cột hay quy tắc nào khác `Status` cho việc này trong P0; `CANCELLED`/`REFUNDED` đã nằm trong `Status`, coi như đủ cho "chưa khóa" (xem Q3).
- Tạo `RideService`/tap-in thật của Bảo: không thuộc module Thu, không code ở đây. Task này chỉ viết bên cung cấp (`TicketLifecycle` interface + impl) và test gọi trực tiếp, không có mã Bảo nào gọi nó trong task này.
- Vé lượt (`PRODUCT_GROUP` khác `TIME_PASS`), vé bổ sung: không có `ActivationPolicy = ON_FIRST_USE`, không thuộc UP-SALE-09.

## 3. Data

| Bảng | Đọc/Ghi | Ghi chú |
|---|---|---|
| `tblPassengerTicket` | Đọc (tìm vé theo `TransitAccountId`), Ghi (`Status`, `ActivatedAt`, `ValidFrom`, `ValidTo`) | Không thêm cột. Entity đã có |
| `tblTicketProduct` | Đọc (`ValidityDays`) | Qua `TicketProductRepository` đã có |
| `tblSystemLog` | Thêm | Qua `SystemLogService`, giống các service khác |

Không có migration mới.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `03-giao-dien-module.md:34` (chỉ có mô tả, chưa có chữ ký); `EntitlementService.java` (tham số thuần, trả `boolean`); `RideWalletService.java` (tham số/trả về là record, không có người đăng nhập); `docs/report/nghiep-vu-thu-va-do.md:106,114` (hai việc riêng: kiểm hạn, và kích hoạt) | **CRITICAL (chữ ký giao diện mới, Bảo sẽ phải viết mã khớp đúng chữ ký này).** Ticket tách rõ hai việc ("ISSUED chuyển ACTIVE..." và "Hàm kiểm vé còn hạn... tap-in chỉ kiểm hạn"), và dòng 114 của `nghiep-vu-thu-va-do.md` cũng tách "Chỉ kiểm tra vé còn hạn" riêng khỏi việc kích hoạt. Đề xuất interface `vn.unipass.service.TicketLifecycle` với **hai hàm**: (1) `boolean isUsable(UUID transitAccountId, OffsetDateTime at)` — chỉ đọc, không ghi, dùng cho Bảo lúc quẹt lên để quyết định cho qua hay từ chối. (2) `TicketActivationResult activateOnFirstTap(UUID transitAccountId, OffsetDateTime at)` — đổi `ISSUED` → `ACTIVE` nếu vé đang `ISSUED` (không làm gì nếu đã `ACTIVE`, trả lại trạng thái hiện tại), trả về `Status`, `ValidFrom`, `ValidTo`. Bảo gọi (1) để quyết định cho qua, gọi (2) sau khi đã cho qua để ghi nhận kích hoạt. Cách khác: một hàm duy nhất vừa kiểm vừa kích hoạt trong một lần gọi (rủi ro: hàm "chỉ kiểm hạn" theo ticket lại có tác dụng phụ ghi dữ liệu). Đề xuất: hai hàm như trên. Chọn (a) hai hàm như đề xuất, hay (b) một hàm gộp — và nếu (b), tên và chữ ký thế nào? | (a) theo đề xuất: hai hàm `isUsable` và `activateOnFirstTap` như trên (02/11/2026) |
| Q2 | `06-ticket-sales.md` §4.4 bước 2 ("hết `ValidTo` → **job** đổi `EXPIRED`..."); `08-revenue-clearing.md` Q14 (cửa sổ phân bổ theo tháng, chưa chốt xong); `06-ticket-sales.md` §4.4 `AllocationWindowStart/End` có `[Q2]` riêng (chưa chốt) | **CRITICAL (phạm vi, có thể vượt S–M của task).** Tài liệu nói "job" đổi `EXPIRED` và "đẩy phân bổ" khi vé hết hạn, nhưng việc đẩy phân bổ (`AllocationStatus`, cửa sổ tháng) còn đang mở ở cả hai nơi khác (`06` `[Q2]`, `08` Q14) — không phải phạm vi task bán vé. Ba lựa chọn: **(a)** Không viết job nào. `isUsable` tự so `at` với `ValidTo` mỗi lần gọi (không cần `Status = EXPIRED` mới từ chối được); `Status` trên vé có thể vẫn ghi `ACTIVE` dù đã quá hạn, chờ việc khác (job thật, hoặc lần quẹt tiếp theo) cập nhật `Status`. **(b)** Như (a), nhưng khi `isUsable`/`activateOnFirstTap` phát hiện vé `ACTIVE` đã quá `ValidTo`, tự ghi `Status = EXPIRED` ngay lúc đó (không cần job riêng, không đụng `AllocationStatus`). **(c)** Viết thêm một `@Scheduled` job quét toàn bộ vé quá hạn, đổi `EXPIRED`, kể cả phần đẩy phân bổ. Đề xuất: **(b)** — việc kiểm luôn đúng dù chưa chạy job nào, dữ liệu `Status` cũng không bị lệch lâu, mà không đụng tới `AllocationStatus`/cửa sổ tháng còn đang mở ở chỗ khác. Chấp nhận (b), hay chọn (a)/(c)? | (b) theo đề xuất: không viết job riêng, tự ghi `EXPIRED` khi phát hiện lúc gọi, không đụng `AllocationStatus` (02/11/2026) |
| Q3 | 04 §4.1 (ba sản phẩm seed `MULTIMODAL`, `RequiresScopeRoute = false`); `PassengerTicketStatus` (`ISSUED`, `ACTIVE`, `EXHAUSTED`, `EXPIRED`, `CANCELLED`, `REFUNDED`); ticket chỉ nói "hết hạn thì `EXPIRED`", không nói các trạng thái khác | **Major (định nghĩa "còn hạn").** `isUsable` coi vé nào là "còn hạn"? Đề xuất: `ISSUED` (chưa quẹt lần nào, luôn còn hạn, chưa có `ValidTo` để so) hoặc `ACTIVE` với `at` không sau `ValidTo` → `true`. `EXPIRED`, `CANCELLED`, `REFUNDED`, `EXHAUSTED` → `false`. Không tìm thấy vé thời gian nào (`ISSUED`/`ACTIVE`) của tài khoản đó → `false` (không phải lỗi, chỉ là "không có vé dùng được", không `AppException`). Đồng ý cách định nghĩa này không? | Theo đề xuất (02/11/2026) |
| Q4 | Không có đối tượng gọi đã đăng nhập (06 §4.4 do Bảo gọi lúc quẹt); `AuthServiceImpl.java:278` (`UserAccount.SYSTEM_ACCOUNT_ID` khi hệ thống tự ghi); `RideWalletService.java` (tiền lệ "no logged-in user") | **Major (ai được ghi là `CreatedBy`/`UpdatedBy`).** `activateOnFirstTap` ghi lại `tblPassengerTicket` nhưng không có người dùng đăng nhập ở ngữ cảnh gọi (giống `RideWalletService`). Đề xuất dùng `UserAccount.SYSTEM_ACCOUNT_ID` cho `UpdatedBy` (giữ nguyên `CreatedBy` cũ của vé, không đổi). Đồng ý? | Theo đề xuất (02/11/2026) |
| Q5 | `entity/PassengerTicket.java` (không có cột lọc theo sản phẩm "còn hiệu lực mua" khác `Status`); giả định một tài khoản chỉ có một vé thời gian `ISSUED`/`ACTIVE` tại một thời điểm, nhưng tài liệu không khóa ràng buộc này (không có `UX` nào trên `(TransitAccountId, Status)`) | **Major (chọn vé khi một tài khoản có nhiều hàng `ISSUED`/`ACTIVE`).** Nếu khách mua vé mới trong khi vé cũ còn `ISSUED` hay `ACTIVE` (ví dụ mua vé tháng mới trước khi vé tháng cũ hết hạn), tài khoản có hơn một hàng `ISSUED`/`ACTIVE`. Hàm chọn vé nào? Đề xuất: ưu tiên hàng `ACTIVE` có `ValidTo` xa nhất (hạn dài nhất) trong các hàng còn hạn; nếu không có `ACTIVE` nào còn hạn, chọn hàng `ISSUED` có `PurchasedAt` gần nhất (mới mua nhất). Đây chỉ là quy tắc chọn cho task này, không phải quy tắc nghiệp vụ đã có trong tài liệu — đồng ý đề xuất, hay có quy tắc khác? | Theo đề xuất (02/11/2026) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có thư viện mới; dùng Spring Data JPA, `PassengerTicketRepository`, `TicketProductRepository` sẵn có) | | | | |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (bước 4, 02/11/2026: T1 đến T14 và U1 đến U13 đạt; cả bộ 548/548, 0 lỗi). `auto-review` vòng 1 tìm hai Major (F1, F2) trước khi đạt kết luận này — đã sửa, xem mục "Sửa theo review" dưới. `auto-review-round2` cho 3/3, hai ghi chú Minor (G1 tài liệu, G2 thiếu ca đồng thời cho `activateOnFirstTap`) — đã sửa cả hai (T14, xem dưới)

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| 1.1, 1.2, UP-SALE-09 | `TicketLifecycleServiceImpl.activateOnFirstTap`, `TicketLifecycleCalculator.computeValidTo` | T1, T2, T3, U5, U6, U7 | Có mã | Khớp |
| 1.3, Q3 | `TicketLifecycleServiceImpl.isUsable`, `TicketLifecycleCalculator.isUsable` | T4, T5, T6, U1, U2, U3, U4 | Có mã | Khớp |
| 1.4 ("ví không bị trừ") | `TicketLifecycleServiceImpl` không tiêm `WalletService`/`RideWalletService` | T11 | Có mã (không có import/tiêm ví nào) | Khớp |
| 1.5 (vào không có `PassengerTicketId`), Q1 | `TicketLifecycle.isUsable/activateOnFirstTap(transitAccountId, at)` | T1-T10 | Có mã | Khớp |
| 1.6, Q4 | `UserAccount.SYSTEM_ACCOUNT_ID` cho `UpdatedBy` khi ghi | — (đọc mã) | Có mã | Khớp |
| Q1 (idempotent, hai hàm) | `activateOnFirstTap` nhánh `ACTIVE` trả nguyên, không ghi | T7 | Có mã | Khớp |
| Q2 b (tự ghi `EXPIRED`, không job) | `TicketLifecycleServiceImpl.expireIfPastDue` | T9 | Có mã | Khớp |
| Q5 (chọn vé khi nhiều hàng, "còn hạn" — sửa theo F1) | `TicketLifecycleCalculator.pick(candidates, at)`, `TicketLifecycleServiceImpl.pickTicket` | T10, T12, U8, U9, U10, U12, U13 | Có mã | Khớp |
| Mapper (bắt buộc, UNI-62) | `TicketLifecycleMapper.toActivationResult` | U11 | Có mã | Khớp |
| D1 (chữ ký liên module) | `docs/specs/architecture/03-giao-dien-module.md` dòng `TicketLifecycle` | — (đọc tài liệu) | Có mã | Khớp |
| Đồng thời, không lộ lỗi hạ tầng (sửa theo F2) | `TicketLifecycleServiceImpl.withRetry` (bắt `ObjectOptimisticLockingFailureException`, thử lại tối đa 3 lần bằng `TransactionTemplate`, hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)`) | T13 | Chưa có (phát hiện ở review) | Khớp |

| Hạng mục | Bước 3 | Bước 4 |
|---|---|---|
| A. Trace spec | Mọi câu 1.1 đến 1.6 và Q1 đến Q5 có mã; mọi nhánh của mã (candidate rỗng, đã `ACTIVE`, không `ISSUED`/`ACTIVE`, quá hạn) khớp một câu spec hoặc một Answer | Đạt | Đạt, xem TEST.md |
| B. Nghiệp vụ đã chốt | Không tính cước, không đổi `AllocationStatus`; chỉ đổi `Status`/`ActivatedAt`/`ValidFrom`/`ValidTo` của `tblPassengerTicket` | Đạt | Đạt, xem TEST.md |
| C. Tiền | Không có số tiền nào trong task này | Không áp dụng | Không áp dụng |
| D. Kiến trúc | `service` (interface) → `service.impl` → `repository`; quy tắc thuần (`isUsable`, `computeValidTo`, `pick`) ở `service.calculator`, không Spring, không I/O; `service.impl` không gọi `WalletService`/`RideWalletService` | Đạt | Đạt, xem TEST.md |
| E. Giao dịch và đồng thời | Mỗi lần gọi chạy trong một giao dịch riêng qua `TransactionTemplate`, thử lại tối đa 3 lần khi `tblPassengerTicket.RowVersion` (`@Version`) báo xung đột, hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)` — không để lộ `ObjectOptimisticLockingFailureException` ra ngoài (sửa F2 sau review) | Đạt (ban đầu chỉ có `@Transactional` đơn, F2 phát hiện thiếu bắt lỗi đồng thời) | Đạt, xem T13 ở TEST.md |
| F. Bảo mật | Không có người đăng nhập khi gọi (giống `RideWalletService`), không `@PreAuthorize`, không controller; `UpdatedBy = UserAccount.SYSTEM_ACCOUNT_ID` khi hệ thống tự ghi (Q4) | Đạt | Đạt, xem TEST.md |
| G. Dữ liệu | Không migration; một phương thức dẫn xuất mới trên `PassengerTicketRepository`; hai mã lỗi mới: `PASSENGER_TICKET_NOT_USABLE` (từ `PLAN.md` bước 2), `CONCURRENT_UPDATE_CONFLICT` (thêm sau review, F2) | Đạt | Đạt, xem TEST.md |
| H. Lỗi và log | `AppException(PASSENGER_TICKET_NOT_USABLE)` khi không có vé dùng được hay vé không `ISSUED`/`ACTIVE`; `AppException(CONCURRENT_UPDATE_CONFLICT)` khi hết số lần thử lại (F2); `@Slf4j` ở mọi hàm; `tblSystemLog` cho kích hoạt, tự hết hạn và xung đột đồng thời | Đạt | Đạt, xem TEST.md |
| I. Test | `TEST.md` T1-T11, U1-U11; chưa chạy (bước 4) | Chưa chạy | Đạt hết, T1-T14 và U1-U13 "Đạt" (T12/T13, U12/U13 thêm sau review F1/F2; T14 thêm sau round 2 G2); cả bộ 548/548, 0 lỗi |

### Sửa theo review (round 1, `auto-review`)

`REVIEW.md` round 1 kết luận `KHÔNG KHỚP` vì hai Major, không có câu hỏi CRITICAL nào (Q1-Q5 đã chốt từ trước, hai phát hiện là mã chưa cài đúng chứ không phải thiếu quyết định nghiệp vụ). Đã tự sửa:

- **F1** (`TicketLifecycleCalculator.pick` không lọc "còn hạn" theo Q5): thêm tham số `at`, chỉ lấy `ACTIVE` còn hạn tại `at` trước khi so `ValidTo`; rơi xuống `ISSUED` khi không có `ACTIVE` nào còn hạn; nếu cả hai đều không có, vẫn trả `ACTIVE` quá hạn (nếu có) để nơi gọi tự ghi `EXPIRED` (giữ đúng Q2 b). Thêm khóa phụ `PassengerTicketId` cho `Comparator` (sửa luôn F3, Minor). Thêm T12, U12, U13.
- **F2** (`ObjectOptimisticLockingFailureException` không bắt, lộ ra ngoài vì giao diện không qua controller): viết lại `isUsable`/`activateOnFirstTap` chạy qua `TransactionTemplate` riêng từng lần gọi, bắt lỗi khóa lạc quan, đọc lại và thử lại tối đa 3 lần; hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)`. Thêm T13 (năm luồng đồng thời, dùng `inParallel` đã có sẵn trong `WalletScenarioSupport`).

Chạy lại: `TicketLifecycleCalculatorTest` 15/15, `TicketLifecycleMapperTest` 1/1, `TicketLifecycleScenarioTest` 12/12, cả bộ 547/547, 0 lỗi.

### Sửa theo review (round 2, `auto-review-round2`)

`REVIEW-2.md` cho điểm 3/3, không chặn `approve 4`, nhưng nêu hai ghi chú Minor, cả hai đã sửa:

- **G1** (tài liệu): `SPECS.md` ghi nhầm cả hai mã lỗi là "thêm sau review" — đã sửa, chỉ `CONCURRENT_UPDATE_CONFLICT` thêm sau review F2, `PASSENGER_TICKET_NOT_USABLE` có từ `PLAN.md` bước 2 (xem hàng G ở trên).
- **G2** (thiếu ca test): `withRetry` dùng chung cho cả hai hàm, nhưng chỉ `T13` kiểm đồng thời cho `isUsable`, chưa có ca cho `activateOnFirstTap`. Thêm `T14`: năm luồng đồng thời cùng kích hoạt một vé `ISSUED`, cả năm trả cùng kết quả, không lộ lỗi hạ tầng.

Chạy lại: `TicketLifecycleScenarioTest` 13/13, cả bộ 548/548, 0 lỗi.

### Rủi ro đã theo dõi ở bước 4 — không xảy ra

Mapper `TicketLifecycleMapper.toActivationResult` ánh xạ sang một `record` (`TicketActivationResult`), khác với các mapper trước (`WalletMapper`, `FareMapper`, `FareMediumMapper`, `TicketOrderMapper`) đều ánh xạ sang DTO kiểu Lombok `@Builder`. Lo ngại ở bước 3: lần đầu dùng constructor mapping của MapStruct vào một `record`. Kết quả bước 4: `TicketLifecycleMapperTest` (U11) chạy qua `Mappers.getMapper(...)` thật (không mock), 1/1 đạt — MapStruct 1.5.5 sinh đúng mã, không cần `@Mapping` nào thêm. Không cần sửa gì.
