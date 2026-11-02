# Session

- Jira: UNI-32
- Title: Hợp T10–T14 (hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng, job phân bổ)
- Session: 2026-11-02
- Status: done
- Updated: 2026-11-02

## Task

Người dùng giao ngày 02/11/2026, nguyên văn: hợp 5 subtask Jira (T10 đến T14, bỏ phần trùng của T11) thành một task UNI-32 để tăng tốc trước demo:

- T10 Hồ sơ xin thẻ cứng (M, phụ thuộc T8) — UP-SALE-06, 07. Chặn bởi câu hỏi A4 (chỗ lưu ảnh).
- T11 SalesQuery và tiền mặt thu hộ (S, phụ thuộc T8) — UP-SALE-08. Phụ thuộc Q11.
- T12 Hàm chia DTi thuần số nguyên (M) — UP-CLR-03, 04, 05.
- T13 Chia giá vé theo tháng (M) — UP-CLR-09.
- T14 Job phân bổ và giao diện PassAllocation (L, phụ thuộc T11, T12, T13, RideQuery của Bảo) — UP-CLR-05, 10, 11.

Nhánh `feat/UNI-32` tạo từ `develop` (sau khi UNI-31 merge qua PR #56 — kiểm `git log`).

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-02 | 0 | opened | Tạo `.vibe/UNI-32/`, `agent-gate.json` `mode: auto`, `step: 1` |
| 2026-11-02 | 1 | awaiting approval | `SPECS.md` có 5 câu hỏi (Q1 đến Q5): Q1/Q2 CRITICAL (A4 chỗ lưu ảnh; chữ ký `RideQuery` chưa ai viết), Q3/Q4/Q5 Major. Chờ trả lời và `approve 1` |
| 2026-11-02 | 1 | answers | Người dùng: "các câu hỏi làm theo đề xuất hết". Q1 (đĩa cục bộ, `UPLOAD_DIR`), Q2 (`RideQuery` một hàm, mặc định ném lỗi), Q3 (lệnh gọi tay, không `@Scheduled`; chỉ API tạo hồ sơ), Q4 (công khai, không đăng nhập), Q5 (test gọi trực tiếp) đều theo đề xuất |
| 2026-11-02 | 1 | approved | `approve 1` |
| 2026-11-02 | 2 | auto-advance | `agent-gate.json` → `step: 2`, `approvedThrough: 1` |
| 2026-11-02 | 2 | plan written | `PLAN.md` (A1-A16, B1-B2, C1, D1, E1-E14, F1) và `TEST.md` (T1-T13, U1-U11). Không có câu hỏi mới |
| 2026-11-02 | 2 | approved | `approve 2` |
| 2026-11-02 | 3 | auto-advance | `agent-gate.json` → `step: 3`, `approvedThrough: 2` |
| 2026-11-02 | 3 | implemented | Nhóm A (A1-A16): hồ sơ thẻ cứng, lưu ảnh đĩa cục bộ, băm CCCD riêng, endpoint công khai. Nhóm B (B1-B2): `SalesQuery` nội bộ. Nhóm C+D (C1, D1): `DtiAllocationCalculator` (chia theo trọng số, chia theo tháng, cùng luật phần dư lớn nhất). Nhóm E (E1-E14): entity/repo `PassAllocation`/`PassAllocationLine`, `RideQuery` tự định nghĩa + `NotConnectedRideQuery`, `PassAllocationService` (job + hai hàm cho Kiên). Nhóm F: cập nhật `03-giao-dien-module.md` (RideQuery, SalesQuery, PassAllocation). Thêm `PHYSICAL_CARD_UPLOAD_DIR`, `PHYSICAL_CARD_ID_NUMBER_PEPPER` vào `scripts/init-env.mjs` và chạy `node scripts/init-env.mjs` (không in giá trị). `./mvnw compile` sạch. Soát tĩnh không thấy CRITICAL/Blocker |
| 2026-11-02 | 4 | auto-advance | Không có CRITICAL/Blocker ở bước 3. `agent-gate.json` → `step: 4`, `approvedThrough: 3` |
| 2026-11-02 | 4 | review round 1 | `auto-review` → `REVIEW.md`: `KHÔNG KHỚP`. Một Blocker mức Nghi ngờ (F1, lưu ảnh có thể ghi ra ngoài `UPLOAD_DIR` qua tên tệp client gửi — endpoint công khai không đăng nhập), một Major xác nhận (F2, không kiểm loại ảnh thật), một Major xác nhận (F3, `SalesQuery` không lọc `Status`, lệch B3), hai Minor (F4 múi giờ UTC thay vì VN, F5 N+1 khi đọc theo kỳ). Hai câu hỏi CRITICAL còn mở (R1, R2) |
| 2026-11-02 | 4 | fix F1-F5 | Sửa `LocalPhotoStorageService` (không dùng tên tệp client, chỉ UUID + đuôi suy từ loại ảnh đã xác nhận bằng magic byte, thêm `ErrorCode.INVALID_PHOTO_FORMAT`); thêm lọc `Status` vào `SalesQuery`/`PassengerTicketRepository`; đổi múi giờ `allocateDueWindows` sang `LedgerBusinessDate.VIETNAM`; gộp truy vấn dòng phân bổ trong `findForPeriod` bằng `findByPassAllocationIdIn`. Thêm T14 (ảnh giả bị từ chối, không ghi ra ngoài), T15 (vé `CANCELLED` bị loại). Chạy lại: PhysicalCardRequestScenario 6/6, SalesQueryScenario 2/2, PassAllocationScenario 4/4, cả bộ 572/572, 0 lỗi |
| 2026-11-02 | 4 | awaiting approval | Hai câu hỏi CRITICAL (R1, R2) của `REVIEW.md` chưa có người trả lời — chưa thể `KHỚP SPEC`. `agent-gate.json` → `awaitingApproval: true`. Hỏi người dùng |
| 2026-11-02 | 4 | answers | Người dùng: "Làm theo đề xuất hết nhé". R1 (loại trừ `VOID` tường minh) và R2 (chỉ ghi khi chưa `INCLUDED_IN_SETTLEMENT` hoặc đúng kỳ đó, bỏ qua id vi phạm không làm hỏng cả lô) đều theo đề xuất. `agent-gate.json` → `awaitingApproval: false` để tiếp tục sửa trong cùng vòng review (chưa phải `approve 4`, đó là bước chấp nhận cuối) |
| 2026-11-02 | 4 | fix R1/R2 | Sửa `PassAllocationRepository.findForPeriod` (loại `VOID` tường minh) và `PassAllocationServiceImpl.markIncludedInSettlement` (bỏ qua, ghi log, không cướp phân bổ đã thuộc kỳ khác). Thêm T16, T17. Chạy lại: `PassAllocationScenarioTest` 6/6, cả bộ 574/574, 0 lỗi. `scripts/unipass.sh docs` vẫn export=ok, check=ok (không đổi endpoint) |
| 2026-11-02 | 4 | docs sau sửa | `auto-review-docs` cập nhật chương 2, chương 3 khớp F1-F5/R1/R2, ghi chú vào `REVIEW.md` |
| 2026-11-02 | 4 | review round 2 | `auto-review-round2` → `REVIEW-2.md`: 2/3. Hai Minor không chặn: G1 (`@ApiResponses` 400 chưa ghi `INVALID_PHOTO_FORMAT`), G2 (A5 không có assertion test) |
| 2026-11-02 | 4 | fix G1/G2 | Sửa câu mô tả 400 ở `PhysicalCardRequestController`, chạy lại `scripts/unipass.sh docs` (cập nhật `docs/api/`); thêm assertion `PassengerEntitlementId = NULL` vào T1. Chạy lại: `PhysicalCardRequestScenarioTest` 6/6, cả bộ 574/574, 0 lỗi |
| 2026-11-02 | 4 | awaiting approval | Mọi test đạt, `KHỚP SPEC`, không còn Blocker/Major/CRITICAL nào mở. `agent-gate.json` → `awaitingApproval: true`. Chờ `approve 4` |
| 2026-11-02 | 4 | approved | `approve 4` |
| 2026-11-02 | 5 | auto-advance | `agent-gate.json` → `step: 5`, `approvedThrough: 4` |
| 2026-11-02 | 4 | note (tự phát hiện, không phải câu hỏi mới) | Ticket T14 viết "chuyến ngày 14/11 thuộc cửa sổ tháng 11", nhưng cửa sổ tháng 11 của vé kích hoạt 15/10 (30 ngày hiệu lực) là 01/11-13/11 (13 ngày) theo đúng ba nguồn khớp nhau: ví dụ trong `08-revenue-clearing.md` §4.3 mục 3 ("Tháng 11 có 13 ngày"), bảng kiểm `srs-08` UP-CLR-09 ("13 ngày tháng 11"), và chính "Xong khi" của T13 (283.333+216.667, đã chốt ở `SPECS.md` D3). 14/11 rơi ra ngoài 13 ngày đó (ngày thứ 31, sau `ValidTo` theo cách tính ngày hiệu lực k=1..30). Không đổi số đã chốt — chỉ đổi ví dụ test T9 sang một ngày chắc chắn trong cửa sổ (05/11) để tránh biên, không ảnh hưởng hành vi hay số tiền nào |
| 2026-11-02 | 4 | tests | Viết 8 file test (`DtiAllocationCalculatorTest`, `PhysicalCardRequestMapperTest`, `PassAllocationMapperTest`, `FakeRideQuery`, `AllocationScenarioSupport`, `PhysicalCardRequestScenarioTest`, `SalesQueryScenarioTest`, `PassAllocationScenarioTest`). Hai lỗi fixture tự sửa trong lúc chạy: (1) `tblPassAllocation.SettlementRunId` có FK thật tới `tblSettlementRun` — thêm fixture `insertSettlementRun()`; (2) `UX_tblSettlementRun_Regular` (một kỳ thường mỗi `PeriodType`+`PeriodStart`) — mỗi lần gọi fixture dùng một tháng khác nhau. Chạy riêng từng lớp: Calculator 9/9, hai Mapper 1/1 và 2/2, PhysicalCardRequestScenario 5/5, SalesQueryScenario 1/1, PassAllocationScenario 4/4. Cả bộ: 570/570, 0 lỗi. `scripts/unipass.sh docs`: export=ok, check=ok (thêm `docs/api/thu.md`, `openapi.json` cho `POST /physical-card-requests`) |
| 2026-11-02 | 5 | delivered | `DELIVERY.md` viết xong. `git add` đúng file của task (mã nhóm A-E, test, `docs/overview/`, `docs/api/`, `03-giao-dien-module.md`, `.env.example`, `scripts/init-env.mjs`, `.gitignore`, cả `.vibe/UNI-32/`) — không stage `.mcp.json`, `docs/report/diagrams/thu-use-case.mmd`, `docs/report/review-pr-41.md` (việc khác), `server/uploads/` (ảnh test, đã thêm `.gitignore`), `.cursor/agent-gate.json`. Đề xuất message `UNI-32: thêm hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng và job phân bổ cho Kiên đọc` |
| 2026-11-02 | 5 | approved | `approve 5`. Người dùng tự `git commit`/`push` |
| 2026-11-02 | 5 | done | Đóng task. `agent-gate.json` sẽ được xóa về `{}` |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Câu hỏi A4 (chỗ lưu ảnh) | `grep -rn "A4" docs/ .vibe/` | Không có tài liệu nào ghi "A4". Giống tình huống "A3" của UNI-30 (câu hỏi từ nơi khác, không có trong repo) — CRITICAL, phải hỏi |
| Cột ảnh đã có | `docs/database/06-ticket-sales.md:202-204`, `V08__sales.sql:202-204` | `PhotoFrontKey/PhotoBackKey/PortraitKey varchar(300) not null` — chỉ lưu **khóa**, không lưu byte ảnh. Chưa quyết định nơi lưu byte thật |
| Ràng buộc địa chỉ đã có ở DB | `V08__sales.sql:222-224` (`CK_tblPhysicalCardRequest_Address`) | `DeliveryMethod <> 'COURIER' or DeliveryAddress is not null` đã có ở CSDL — khớp đúng "Xong khi" của T10 |
| `TicketOrderId` trên hồ sơ thẻ | `docs/database/06-ticket-sales.md:283` ("Đơn mua vé kèm đăng ký, bước 6 trên web") | `NULL`, tham chiếu đơn đã tạo qua `TicketOrderService` (UNI-30) có sẵn — T10 không tự làm thanh toán |
| Q11 (T11 phụ thuộc) | `docs/database/00-danh-gia-va-pham-vi.md:186` | Đã trả lời 30/10/2026 (UNI-55): "Bỏ không làm dòng tiền mặt... `Kiên không gọi SalesQuery lấy tiền mặt`" — phần tiền mặt của T11 không cần làm, chỉ còn phần vé thời gian |
| `SalesQuery` giao diện | `docs/specs/architecture/03-giao-dien-module.md` dòng 35 | Cung cấp: Tuấn Anh. Dùng: **Tuấn Anh** (phân bổ DTi) — nội bộ module Thu, không phải liên module với Kiên |
| `PassAllocation` giao diện, Q81 | `docs/specs/architecture/03-giao-dien-module.md` dòng 36; `00-danh-gia-va-pham-vi.md:194` (Q81, trả lời 30/10/2026) | Cung cấp: Tuấn Anh, dùng: Kiên. Hai hàm: đọc phân bổ theo kỳ, đánh dấu `INCLUDED_IN_SETTLEMENT`. "Kiên viết chữ ký và bản tạm, Tuấn Anh viết bản thật trong task phân bổ" — nhưng mã hiện tại chưa có gì cả (kiểm bên dưới), nên task này viết luôn cả giao diện thật |
| Mã đã có cho các bảng này | `grep -rln "PassAllocation\|SalesQuery" server/src/main/java` | Không có entity/repository/service nào — chỉ có cột FK tham chiếu ở `SettlementLine`/`SettlementRun`. Hoàn toàn chưa code (kể cả phía Kiên) |
| `RideQuery` của Bảo | `find/grep RideQuery`, `entity/Ride` | Không có interface, không có entity `Ride`, dù `tblRide` đã có từ V10 (`07-afc-events-rides.md`). Giống hệt hoàn cảnh `NetworkQuery` ở UNI-27: Thu tự định nghĩa interface, viết `NotConnectedRideQuery` mặc định (ném lỗi), test dùng `FakeRideQuery` |
| Mẫu giao diện "chưa nối" đã có | `service/NetworkQuery.java`, `service/impl/NotConnectedNetworkQuery.java`, `server/src/test/java/vn/unipass/wallet/FakeNetworkQuery.java` | Xác nhận đúng mẫu để áp dụng cho `RideQuery` |
| Công thức DTi, cửa sổ tháng, làm tròn phần dư | `docs/database/08-revenue-clearing.md` §1, §4.3, §4.4 (dòng 169-220); `docs/database/00-danh-gia-va-pham-vi.md` UP-CLR-03..11 (dòng 62-70), Q14 (dòng 189) | Đã chốt đầy đủ, có cả ví dụ khớp đúng số của T12/T13 (300.000/216.585+83.415; 500.000 buýt-metro/209.924+290.076; vé tháng 500.000 kích hoạt 15/10/283.333+216.667) — tự kiểm lại cộng trừ, khớp |
| `tblUnallocatedRevenuePool` có trong P0 không | `docs/database/00-danh-gia-va-pham-vi.md:47` (danh sách bảng P0 "Bù trừ") | Không có trong danh sách — chỉ `tblPassAllocation.AllocationBucket = 'UNALLOCATED_POOL'` (một giá trị cột), không cần bảng quỹ riêng |
| Job chạy khi nào | `docs/database/08-revenue-clearing.md:165` ("Hệ thống tự động tính bảng này khi vé hết hạn hoặc hết cửa sổ sử dụng") | Không nói rõ cơ chế gọi (cron hay lệnh gọi); không có `@Scheduled` nào trong mã hiện tại — cần hỏi (Q3) |
| Seeder demo tạm của Kiên | `docs/database/00-danh-gia-va-pham-vi.md:114` | Tài liệu tả một seeder tạm + bản cài tạm của Kiên cho `PassAllocation`, nhưng mã hiện tại không có gì (xem trên) — seeder tạm trở nên không cần nữa vì task này viết bản thật luôn |
| Schema đã có, chưa đổi | `V11__clearing.sql` (`tblPassAllocation`, `tblPassAllocationLine`), `V08__sales.sql` (`tblPhysicalCardRequest`) | Không cần migration mới cho T10, T12, T13, T14. Chưa kiểm T11 (không cần bảng mới, chỉ đọc) |
