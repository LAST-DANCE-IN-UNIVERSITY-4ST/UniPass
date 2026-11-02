# Session

- Jira: UNI-31
- Title: Vòng đời vé (TicketLifecycle)
- Session: 2026-11-02
- Status: done
- Updated: 2026-11-02

## Task

Người dùng giao ngày 02/11/2026 (UniBot), nguyên văn: "T9. Vòng đời vé (TicketLifecycle) (S–M, phụ thuộc T8). Việc: ở lần quẹt hợp lệ đầu, ISSUED chuyển ACTIVE, đặt ActivatedAt, ValidFrom, ValidTo = ValidFrom + ValidityDays. Hết hạn thì EXPIRED. Hàm kiểm vé còn hạn cho Bảo (tap-in chỉ kiểm hạn). Xong khi: quẹt lần đầu thì vé thành ACTIVE. Vé hết hạn bị từ chối. Ví không bị trừ. SRS: UP-SALE-09."

Nhánh `feat/UNI-31` tạo từ `develop` (sau khi UNI-62 merge qua PR #55).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-02 | 0 | opened | Tạo `.vibe/UNI-31/`, `agent-gate.json` `mode: auto`, `step: 1` |
| 2026-11-02 | 1 | awaiting approval | `SPECS.md` có 5 câu hỏi (Q1 đến Q5), toàn CRITICAL hoặc Major vì đây là giao diện module mới (`TicketLifecycle`) chưa có chữ ký. Chờ trả lời và `approve 1` |
| 2026-11-02 | 1 | answers | Người dùng: "làm theo hết đề xuất". Q1 (a, hai hàm `isUsable`/`activateOnFirstTap`), Q2 (b, không viết job, tự ghi `EXPIRED` lúc gọi), Q3, Q4, Q5 đều theo đề xuất |
| 2026-11-02 | 1 | approved | `approve 1` |
| 2026-11-02 | 2 | auto-advance | `agent-gate.json` → `step: 2`, `approvedThrough: 1` |
| 2026-11-02 | 2 | plan written | `PLAN.md` (M1-M2, MP1, C1, S1, R1-R2, D1) và `TEST.md` (T1-T11, U1-U11). Không có câu hỏi mới |
| 2026-11-02 | 2 | approved | `approve 2` |
| 2026-11-02 | 3 | auto-advance | `agent-gate.json` → `step: 3`, `approvedThrough: 2` |
| 2026-11-02 | 3 | implemented | M1 (`TicketLifecycle.java`), M2 (`TicketActivationResult.java`), MP1 (`TicketLifecycleMapper.java`), C1 (`TicketLifecycleCalculator.java`), S1 (`TicketLifecycleServiceImpl.java`), R1 (thêm `findByTransitAccountIdAndStatusIn` vào `PassengerTicketRepository`), R2 (thêm `PASSENGER_TICKET_NOT_USABLE` vào `ErrorCode`), D1 (cập nhật dòng `TicketLifecycle` ở `03-giao-dien-module.md` với chữ ký đã chốt). Soát tĩnh (`unipass-review`) không thấy CRITICAL/Blocker; một rủi ro kỹ thuật ghi ở `SPECS.md` §6 ("Rủi ro cần theo dõi"): mapper lần đầu ánh xạ sang `record` (`TicketActivationResult`), khác các mapper trước đều ánh xạ sang DTO `@Builder` — nếu bước 4 biên dịch lỗi, sửa bằng `@Mapping` rõ ràng hoặc đổi sang `@Builder` |
| 2026-11-02 | 4 | auto-advance | Không có CRITICAL/Blocker ở bước 3 (bảng luồng UniBot: bước 3 chỉ dừng khi có CRITICAL/Blocker/file ngoài plan). `agent-gate.json` → `step: 4`, `approvedThrough: 3` |
| 2026-11-02 | 4 | tests (vòng 1) | `TicketLifecycleCalculatorTest` 13/13, `TicketLifecycleMapperTest` 1/1, `TicketLifecycleScenarioTest` 10/10. Lệnh gộp bằng dấu phẩy (`-Dtest=A,B,C`) gây chạy nhầm toàn bộ 543 test và xung đột `StaffSeeder` giữa các context — không phải lỗi mã, chạy riêng từng lớp đều đạt. Người dùng tự chạy cả bộ: 543/543, 0 lỗi |
| 2026-11-02 | 4 | docs | `scripts/unipass.sh docs`: `export=ok`, `check=ok`, không đổi `docs/api/`. Viết `docs/overview/chuong-{1,2,3}/tuan-anh/uni-31-vong-doi-ve.md`, thêm dòng vào `00-muc-luc.md` |
| 2026-11-02 | 4 | review round 1 | `auto-review` → `REVIEW.md`: `KHÔNG KHỚP`. Không câu hỏi CRITICAL (Q1-Q5 đã chốt). Hai Major: F1 (`pick` không lọc "còn hạn" theo Q5 — vé `ACTIVE` quá hạn chặn nhầm vé `ISSUED` còn dùng được), F2 (`ObjectOptimisticLockingFailureException` không bắt, lộ ra ngoài vì giao diện không qua controller/`GlobalExceptionHandler`). Một Minor F3 (hòa không có khóa phụ, gộp sửa cùng F1) |
| 2026-11-02 | 4 | fix F1/F2/F3 | Sửa `TicketLifecycleCalculator.pick` (thêm `at`, lọc còn hạn, khóa phụ `PassengerTicketId`); viết lại `TicketLifecycleServiceImpl` dùng `TransactionTemplate` tự thử lại tối đa 3 lần khi xung đột khóa lạc quan, hết lần thì `AppException(CONCURRENT_UPDATE_CONFLICT)` (thêm mã lỗi mới). Thêm T12, T13, U12, U13. Chạy lại: Calculator 15/15, Mapper 1/1, Scenario 12/12, cả bộ 547/547, 0 lỗi |
| 2026-11-02 | 4 | docs sau sửa | `auto-review-docs` cập nhật chương 2, chương 3 khớp F1/F2, ghi chú vào `REVIEW.md` |
| 2026-11-02 | 4 | review round 2 | `auto-review-round2` → `REVIEW-2.md`: 3/3. Hai Minor không chặn: G1 (SPECS.md ghi nhầm cả hai mã lỗi là "thêm sau review"), G2 (thiếu ca đồng thời cho `activateOnFirstTap`, chỉ có cho `isUsable`) |
| 2026-11-02 | 4 | fix G1/G2 | Sửa câu ghi chú mã lỗi ở `SPECS.md`; thêm T14 (năm luồng đồng thời gọi `activateOnFirstTap`). Chạy lại: Scenario 13/13, cả bộ 548/548, 0 lỗi. Cập nhật chương 3 (số liệu, hàng T14) |
| 2026-11-02 | 4 | awaiting approval | Mọi test đạt, `KHỚP SPEC`, không còn Blocker/Major/Minor nào mở. `agent-gate.json` → `awaitingApproval: true`. Chờ `approve 4` |
| 2026-11-02 | 4 | approved | `approve 4` |
| 2026-11-02 | 5 | auto-advance | `agent-gate.json` → `step: 5`, `approvedThrough: 4` |
| 2026-11-02 | 5 | staged | `git add` mã sản xuất, ba test mới, tài liệu liên module, `docs/overview/`, và cả `.vibe/UNI-31/`. `DELIVERY.md` viết xong. Không stage `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (việc khác) |
| 2026-11-02 | 5 | approved | `approve 5` |
| 2026-11-02 | 5 | done | Task đóng. `agent-gate.json` đã dọn về rỗng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Giao diện `TicketLifecycle` | `docs/specs/architecture/03-giao-dien-module.md:34` | Cung cấp: Tuấn Anh. Dùng: Bảo. "Kiểm tra vé thời gian còn hạn. Chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu" (UP-SALE-09). Chỉ có mô tả nghiệp vụ, chưa có chữ ký hàm |
| SRS | `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-09, mục 4 | "Vé tháng chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu. Hết hạn thì `EXPIRED`." P0 |
| Quy tắc kích hoạt | `docs/database/06-ticket-sales.md` §4.4 (dòng 202-205) | Quẹt hợp lệ đầu → `ActivatedAt = now()`, `ValidFrom = ActivatedAt`, `ValidTo = ValidFrom + ValidityDays` (lịch ngày, không cộng ngày lễ). `Status`: `ISSUED` → `ACTIVE`; hết `ValidTo` → **job** đổi `EXPIRED` và đẩy phân bổ nếu `AllocationMethod = PRORATA_DTI` |
| Việc này đã bị task khác loại trừ | `.vibe/UNI-30/SPECS.md` §1.8, §2 | UNI-30 (đơn vé) ghi rõ: "Việc chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu là UP-SALE-09 (`TicketLifecycle`), không thuộc task này" — xác nhận UNI-31 là đúng task còn lại đó |
| Luồng nghiệp vụ hai module | `docs/report/nghiep-vu-thu-va-do.md` dòng 106, 114, 155 | "Lan quẹt lần đầu... Thu (do Đo gọi `TicketLifecycle`)"; "Quẹt lên: Đo (hỏi Thu về vé). Chỉ kiểm tra vé còn hạn..."; dòng trạng thái giao diện: "`TicketLifecycle` | Thu | Đo | Vé `ISSUED` thành `ACTIVE`, kiểm vé còn hạn | Chưa làm (task bán vé)" |
| Dữ liệu vào của Bảo lúc quẹt | `server/src/main/java/vn/unipass/dto/response/wallet/FareMediumLookup.java` qua `FareMediumService.findByQr` | Bảo chỉ nhận lại `fareMediumId`, `transitAccountId`, `mediumType` từ QR — không có `passengerTicketId`. Hàm `TicketLifecycle` phải nhận `transitAccountId`, không nhận `passengerTicketId` trực tiếp |
| Mẫu giao diện liên module đã có | `server/src/main/java/vn/unipass/service/{EntitlementService,RideWalletService,NetworkQuery}.java` | `EntitlementService`: tham số thuần, trả `boolean`. `RideWalletService`: tham số là record `Command`, trả record `Result`; interface ghi rõ "checks no logged-in user and has no HTTP endpoint" khi gọi từ lúc quẹt |
| Entity, enum đã có | `entity/PassengerTicket.java`, `enums/PassengerTicketStatus.java`, `entity/TicketProduct.java` (`validityDays`) | Đủ cột (`Status`, `ActivatedAt`, `ValidFrom`, `ValidTo`, `AllocationStatus`) từ UNI-30, không cần migration mới. `ValidityDays` đã có trên `TicketProduct` |
| Người viết không có đăng nhập | `AuthServiceImpl.java:278` (`UserAccount.SYSTEM_ACCOUNT_ID`) | Tiền lệ cho `createdBy`/`updatedBy` khi hệ thống tự ghi, không có người dùng đăng nhập (giống hoàn cảnh bị `RideWalletService` gọi) |
| Phạm vi đa phương thức | `docs/database/04-fare-product-catalog.md` §4.1 (`RequiresScopeRoute` chỉ `true` với `BUS_SINGLE_ROUTE`), `V18__fare_catalog_seed.sql` | Ba sản phẩm seed đều `MULTIMODAL`, `RequiresScopeRoute = false` → không cần lọc theo tuyến khi tìm vé của một tài khoản |
| Mã lỗi đã có | `exception/ErrorCode.java` dòng 57-65 | Chưa có mã cho "không tìm thấy vé đã phát" hay "vé không dùng được"; cần thêm |
