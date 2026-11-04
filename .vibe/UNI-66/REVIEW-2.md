# Review vòng 2: UNI-66, tính kỳ kèm bản tạm PassAllocation và seeder

Người review: `auto-review-round2` (01/11/2026). Ngữ cảnh mới, không dựa vào kết luận vòng 1 mà đọc lại. Skill: `unipass-review` và `references/checklist.md`.

Đã đọc: `.vibe/UNI-66/SPECS.md`, `PLAN.md`, `TEST.md`; ba trang `docs/overview/chuong-{1,2,3}/kien/uni-66-tinh-ky.md`, `docs/overview/00-muc-luc.md`; `docs/specs/architecture/03-giao-dien-module.md` §2, §2.1; `docs/specs/kien/00-module-chia.md` §4; `docs/api/chia-duyet.md` (nhóm `SettlementRun`); các file production trong `PLAN.md` §3.1 (`SettlementCalculator`, `SettlementRunServiceImpl`, `SettlementRunController`, `TemporaryPassAllocation`, `PassAllocationJdbcRepository`, `PassAllocation`, `RideQuery`, `NotConnectedRideQuery`, `ClearingDemoSeeder`, `ErrorCode`, `OpenApiConfig`, bốn repository, `application.properties`, `.env.example`); `SettlementRunScenarioTest` (T33 và các helper), `SettlementCalculatorTest`; rồi `REVIEW.md` (vòng 1 và mục "Cập nhật docs"). Kết quả test chỉ đọc từ `server/target/surefire-reports/` và `server/target/unipass-test-all.log`, không chạy lại. Không mở `.env`.

## Điểm: 3/3

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa trong mã hoặc tài liệu, hoặc có câu trả lời của người | Đạt | Vòng 1 không có Blocker hay Major (`REVIEW.md:16`, `:38-41` chỉ có F1–F4 Minor). Dù vậy cả bốn đã xử lý: F1 `SettlementCalculator.java:95-97` và `:106-109` (`requireParty` chạy trước khi bỏ dòng 0 đồng) kèm U18 `SettlementCalculatorTest.java:176-186`; F2 T33 `SettlementRunScenarioTest.java:582-598`; F3 `SPECS.md:128`, `:134-155`; F4 `chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md:27`, `:51`, `:70`, `:72`. Ba việc còn lại của `auto-review-docs` (`REVIEW.md:74-76`): mô tả 422 `SettlementRunController.java:66` = `docs/api/chia-duyet.md:552`; ghi chú số 74 `TEST.md:82`; tên tệp `docs/api` `PLAN.md:124` |
| 2 | Mọi câu hành vi của `SPECS.md` trỏ được tới mã và tới một hàng `TEST.md` đã đạt | Đạt | Bảng đối chiếu `SPECS.md:132-148` kiểm lại từng dòng với mã (ví dụ Q6 A `SettlementRunServiceImpl.java:140-143`, Q1 d `TemporaryPassAllocation.java:58-62`, Q4 `SettlementCalculator.java:77-81`, Q9 A `SettlementCalculator.java:123-127`). Kết quả: `unipass-test-all.log:2231` (kịch bản 35), `:2550` (unit 15), `:2552` (3), `:1440` (UNI-64 74), `:4093` (564/564, xong lúc `:4099` 00:39:15 01/11/2026); có ca `t33_failedMarkRollsTheRunBack` và `u18_zeroRowOutsideThePartiesIsRefused` trong surefire. Mọi ô Result T1–T33 là "Đạt" (`TEST.md:15-47`). B6 là câu tài liệu (kiểm bằng đọc), B14 là việc của bước 5 (`DELIVERY.md`), cả hai không cần hàng test |
| 3 | `docs/overview/`, `SPECS.md` §6 và `docs/api/` khớp mã hiện tại | Đạt | `docs/api/chia-duyet.md:325-330`, `:549-552` khớp `SettlementRunController.java:43-97` (bốn endpoint, mô tả 422 mới); `03-giao-dien-module.md:48-52` khớp `PassAllocation.java:21`, `:27`, `RideQuery.java:16`, `SettlementCalculator.java:95-110`; chương 2 `:34`, `:37`, `:43` khớp `SettlementCalculator.java:77-81`, `:95`, `SettlementRunRepository.java:23-25`, `SettlementRunServiceImpl.java:122-126`; chương 3 `:38-42` khớp thứ tự trong `SettlementRunServiceImpl.java:149-168` và `ClearingDemoSeeder.java:107-112`; mục lục `00-muc-luc.md:18` |

Điểm chỉ để tham khảo. Không có Blocker, Major hay câu hỏi CRITICAL nào đang mở, nên vòng 2 không chặn `approve 4`. Kết luận `KHỚP SPEC` ở `SPECS.md:128` giữ nguyên.

## Phát hiện mới (vòng 1 chưa nêu)

| # | Mức | Trạng thái | Sửa ở | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| R1 | Minor | Xác nhận | Mã (test) | `SettlementCalculator.java:95-97` (nhánh dòng phân bổ); `SettlementCalculatorTest.java:176-186` (U18 chỉ có dòng vé lượt) | Q9 (A) `SPECS.md:109`; F1 `REVIEW.md:38` ("ở cả hai hàm") | F1 sửa cả `addPassLine` và `addSingleRideLine`, nhưng U18 chỉ kiểm dòng cước 0 đồng. Không ca nào kiểm dòng phân bổ 0 đồng của tổ chức ngoài bù trừ. Nếu sau này ai đổi lại thứ tự trong `addPassLine`, không test nào bắt được | Thêm một hàng U mới vào `TEST.md` (sau đó mã hóa): cửa sổ `ROUTE_PRORATA` có một `PassAllocationRouteLine` của `NOT_A_PARTY`, `allocatedAmountVnd` 0; mong đợi `SETTLEMENT_PARTY_MISSING`. Số mong đợi lấy từ Q9 (A), không có số tiền mới |
| R2 | Minor | Xác nhận | Mã | `SettlementRunRepository.java:34` (`findAllByOrderByPeriodStartDescCreatedAtDesc`); `ClearingDemoSeeder.java:86-100` (`ticketId`, `allocationId`, `transitAccountId`, `passengerId`) | `unipass-backend` "One comment per function"; `unipass-clean-code` | Năm hàm không có chú thích ngay phía trên. Các hàm cạnh đó đều có (`SettlementRunRepository.java:22`, `:27`, `:31`; `ClearingDemoSeeder.java:81`) | Thêm một dòng chú thích nêu việc và nguồn, ví dụ "Runs, latest period first (UNI-66 Q11 (a))", "Fixed id of a demo ticket (PLAN §3.3)". Không đổi hành vi |
| R3 | Minor | Xác nhận | Mã (test) | `SettlementRunServiceImpl.java:120-126` | B17 `SPECS.md:41`; `PLAN.md:47` ("trùng lúc ghi … bắt `DataIntegrityViolationException` … → 409"); chương 2 `:43` | Nhánh bắt lỗi unique khi hai người tạo cùng tháng cùng lúc không có ca test: T6 (`TEST.md:20`) chỉ đi qua kiểm `existsBy…` ở `:95-99`. Nhánh này cũng đổi mọi `DataIntegrityViolationException` khi ghi kỳ (không riêng unique của V20) thành 409 `SETTLEMENT_RUN_ALREADY_EXISTS`. Mọi giá trị của dòng kỳ do mã tự đặt, nên hiện chưa thấy đường nào gây lỗi CHECK khác | Chấp nhận và ghi là khoảng trống test đã biết. Muốn đóng thì thêm một ca kịch bản giả lập hai lệnh tạo đồng thời (ví dụ hai luồng cùng gọi `POST /settlement-runs` cho 2026-10, mong đợi một 201 và một 409, vẫn một kỳ). Không chặn |

Không có phát hiện về tài liệu ở mức Minor trở lên. Hai ghi chú nhỏ, không phải phát hiện:

- `TEST.md:85` (lần export sau REVIEW-docs) nằm trên `TEST.md:86` (lần export đầu). Thứ tự ngược thời gian; nội dung đúng.
- Lần chạy 127/127 (`TEST.md:87`, `SPECS.md:165`, chương 3 `:72`) không còn báo cáo riêng: báo cáo surefire của bốn lớp (00:36–00:38) thuộc lần chạy toàn bộ 564/564 (`unipass-test-all.log:4093`). Lần đó đã có mã của F1, F2 (`SettlementCalculator.java`, `SettlementCalculatorTest.java`, `SettlementRunScenarioTest.java` sửa lúc 00:27) và cùng ra 35 + 15 + 3 + 74, nên con số vẫn có bằng chứng. `SettlementRunController.java` sửa lúc 00:39:06, sau khi lần chạy đó đã biên dịch; thay đổi chỉ là chuỗi mô tả OpenAPI ở `:66`, và lần export lúc 00:40 (`docs/api/chia-duyet.md:552`) đã biên dịch bản mới (`TEST.md:85`). Không có hành vi nào chưa được kiểm.

## Đã kiểm lại, không có vấn đề

- Số khóa chỉ được trích: seeder ghi hằng 216.585, 83.415, 209.924, 290.076 (`ClearingDemoSeeder.java:65-69`); test dùng hằng của `FakePassAllocation`, `FakeRideQuery` (`SettlementCalculatorTest.java:70-71`, `:114-121`). Không chỗ nào tính lại.
- Tiền: chỉ cộng bằng `Math.addExact`, không chia, không làm tròn (`SettlementCalculator.java:66-67`, `:116-118`).
- Tầng: service chỉ gọi `PassAllocation`, `RideQuery` (`SettlementRunServiceImpl.java:50-51`, `:149-150`), không gọi `PassAllocationJdbcRepository` (B7).
- Rollback: `markIncluded` ném `AppException` trong giao dịch của `calculateRun` (`TemporaryPassAllocation.java:58-62`, `SettlementRunServiceImpl.java:134`, `:168`); T33 xác nhận kỳ vẫn `DRAFT`, hash vẫn `"0"×64` (`SettlementRunScenarioTest.java:596-597`).
- Thứ tự tham số SQL của `TAKEABLE` khớp (`PassAllocationJdbcRepository.java:45`, `:57`, `:68-74`).
- Không có migration mới, không bảng hay cột nào bị xóa, đổi tên hay chuyển chủ (`git diff develop --stat`: chỉ thêm hàm repository, mã lỗi, nhóm OpenAPI).

## Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không có câu hỏi CRITICAL chưa trả lời | `SPECS.md:101-116` (Q1–Q15 đều có Answer) | | | Chính sách srs-08 Q5 vẫn mở ở mức dự án nhưng người dùng đã cho để sau (`SPECS.md:101`). Các đề xuất P3–P6 (`SPECS.md:191-194`) cần người quyết ở task sau, không chặn task này |
