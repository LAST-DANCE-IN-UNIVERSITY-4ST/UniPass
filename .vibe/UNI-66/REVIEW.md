# Review vòng 1: UNI-66, tính kỳ kèm bản tạm PassAllocation và seeder

Kết luận: `KHỚP SPEC`

Người review: `auto-review` (vòng 1, 01/11/2026). Skill: `unipass-review` §2–§6 và `references/checklist.md`.

Đã đọc: `.vibe/UNI-66/SPECS.md`, `PLAN.md`, `TEST.md`; `docs/database/08-revenue-clearing.md` §4.3–§4.10, §6, §7, §8; `docs/specs/kien/srs-08-bu-tru.md` (UP-CLR-02, 11, 12, 17, 18, 21, 23–25, Q81–Q91); `docs/specs/architecture/03-giao-dien-module.md` §2, §2.1, §3; ba trang overview `uni-66-tinh-ky.md`; mọi file production và test mà `PLAN.md` §3 liệt kê; `server/target/surefire-reports/` và `server/target/unipass-test-all.log` (chỉ đọc, không chạy test).

Kết quả đã ghi và đã đối chiếu với báo cáo:

- `SettlementRunScenarioTest`: tests="34" failures="0" errors="0" (`TEST-vn.unipass.clearing.SettlementRunScenarioTest.xml`), khớp `TEST.md:78`.
- `SettlementCalculatorTest` 14 và `SettlementNumbersTest` 3: 17/17 (hai báo cáo surefire), khớp `TEST.md:79`.
- Toàn bộ server: `Tests run: 562, Failures: 0, Errors: 0, Skipped: 0` (`unipass-test-all.log`), khớp `TEST.md:81`.
- Mọi ô Result từ T1 đến T32 là "Đạt" (`TEST.md:15-46`).

Vì sao được `KHỚP SPEC`: mọi câu hành vi B1–B36 đều trỏ được tới mã và tới ca test. B6 đã ghi ở `03-giao-dien-module.md:42-52`. B14 ghi ở `DELIVERY.md` tại bước 5, chưa tới lượt. Q1–Q15 đều có câu trả lời (`SPECS.md:101-116`). Không có câu hỏi CRITICAL nào còn mở, không có Blocker hay Major. Các số khóa chỉ được trích dẫn: seeder ghi hằng có nguồn (`ClearingDemoSeeder.java:62-69`), test dùng hằng có nguồn (`SettlementRunScenarioTest.java:65-69`, `FakeRideQuery.java:15-17`). Không chỗ nào tính lại 216.585, 83.415, 209.924, 290.076, 8.595 hay 18.625.

## Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| — | — | Không có | | | | |

Đã đọc và thấy có trả lời:

- Tiền: Q8 (a)–(d) ở `SPECS.md:108`, mã ở `SettlementCalculator.java:44-70` và `:113-118`. Mã chỉ cộng bằng `Math.addExact`, không chia, không làm tròn.
- Phân bổ: Q1 ở `SPECS.md:101`, mã ở `PassAllocationJdbcRepository.java:34-35` và `TemporaryPassAllocation.java:58-62`.
- Maker và quyền: Q6 ở `SPECS.md:106`, mã ở `SettlementRunServiceImpl.java:140-143`. Q11 (c) ở `SettlementRunController.java:43, 68, 82, 92`.
- Tổ chức bù trừ: Q9 ở `SPECS.md:109`.
- Thời gian: Q7 ở `SPECS.md:107`, mã ở `SettlementRunServiceImpl.java:90`.
- Hash: Q4 ở `SPECS.md:104`, mã ở `SettlementCalculator.java:77-88`.
- Chính sách srs-08 Q5 (tiền của cửa sổ không đi thuộc về ai) vẫn mở ở mức dự án. Người dùng đã cho phép để sau trong task này ("[Q5] để sau", `SPECS.md:101`), nên câu này không chặn kết luận.

## Phát hiện

| # | Mức | Trạng thái | Sửa ở | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | Mã | `SettlementCalculator.java:94-97` và `:104-107` (bỏ dòng 0 đồng **trước** `requireParty`) | Q9 (A) `SPECS.md:109`: dòng phân bổ hay dòng vé lượt của tổ chức không có `IsSettlementParty` thì trả 422 và không ghi gì | `FakeRideQuery` trả `(FMC, tuyến metro, 05/10/2026, 0, [7])`. Mã trả 200 và kỳ thành `CALCULATED`, `RideId` 7 vào hash (`:61`). Theo đúng chữ Q9, kỳ phải trả 422 `SETTLEMENT_PARTY_MISSING`. Dòng phân bổ 0 đồng của tổ chức ngoài bù trừ cũng đi lọt như vậy. Không có tiền sai, nhưng mã có một nhánh mà spec không có câu nào cho nó | Gọi `requireParty` trước khi bỏ dòng 0 đồng ở cả hai hàm, để Q9 áp cho mọi dòng. Thêm một hàng U vào `SettlementCalculatorTest` (cước 0, tổ chức ngoài bù trừ, mong đợi `SETTLEMENT_PARTY_MISSING`). Muốn giữ cách hiện tại thì người dùng phải ghi ngoại lệ đó vào Q9 |
| F2 | Minor | Xác nhận | Mã (test) | `SettlementRunScenarioTest.java:552-565` (T28 chỉ gọi thẳng `TemporaryPassAllocation.markIncluded`) | Q1 (d) `SPECS.md:101`: "báo lỗi 409 và cả lần tính bị hủy"; `PLAN.md:43` | Không ca nào kiểm rằng khi `markIncluded` ném lỗi bên trong `calculateRun` thì sao kê, dòng kỳ và tổng đã ghi trước đó (`SettlementRunServiceImpl.java:156-167`) bị hủy và kỳ vẫn ở `DRAFT`. Đọc mã thì thấy đúng: `AppException` là lỗi runtime, nên giao dịch của `calculateRun` (`:134`) rollback. Đây là nhánh CRITICAL nhưng chưa có test ở mức kỳ | Thêm một ca kịch bản, ví dụ dùng một `PassAllocation` giả, `@Primary`, trả một cửa sổ mà `markIncluded` từ chối. Mong đợi 409 `SETTLEMENT_ALLOCATION_CHANGED`, rồi gọi `assertNothingWritten(runId)` (`SettlementRunScenarioTest.java:691-696`) |
| F3 | Minor | Xác nhận | Tài liệu | `SPECS.md:128` (vẫn `CHƯA CHẠY TEST`), `SPECS.md:130-146` (cột "Kết quả bước 4" trống); `chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md:75-84` ghi "Chép từ `SPECS.md` §6" và đã điền "Đạt" | `unipass-review` §7 (kết quả ghi vào `SPECS.md` §6 và bảng đối chiếu chương 3 trong cùng một lượt) | Bảng đối chiếu ở chương 3 ghi "Đạt" và nói là chép từ `SPECS.md` §6, nhưng nguồn đó chưa có kết quả bước 4. Hai tài liệu đang lệch nhau | Điền cột "Kết quả bước 4" và các dòng "Ca trong TEST.md" và "Unit test" của `SPECS.md` §6 theo `TEST.md:78-82`. Đổi kết luận của §6 theo kết luận vòng review cuối |
| F4 | Minor | Xác nhận | Tài liệu | `chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md:27` và `:69` | `TEST.md:80`; tệp có thật trong `docs/api/` | (1) Dòng 27 dẫn tới `docs/api/3-chia-duyet.md`, nhưng tệp này không có. Tệp có thật là `docs/api/chia-duyet.md`, và `PLAN.md:124` cũng ghi tên cũ. (2) Dòng 69 ghi "`ClearingSchemaScenarioTest` của UNI-64 đạt 74/74", nhưng 74/74 là kết quả khi chạy chung `SettlementRunScenarioTest,ClearingSchemaScenarioTest` (`TEST.md:80`), không phải của riêng lớp UNI-64 | Sửa đường dẫn thành `docs/api/chia-duyet.md`. Ghi lại thành "chạy chung với `SettlementRunScenarioTest`: 74/74" và có thể thêm dòng toàn bộ server 562/562 (`TEST.md:81`) |

Ghi chú, không phải phát hiện:

- B14 (báo Tuấn Anh và Bảo về dữ liệu tạm: `tblRoute`, `tblPassenger`, `tblTransitAccount`, `tblPassengerTicket`, `tblPassAllocation`) phải có trong `DELIVERY.md` ở bước 5 (`SPECS.md:33`, Q15 `SPECS.md:116`).
- `application.properties` có `${SEED_CLEARING_DEMO:false}` với giá trị mặc định. Cờ này đúng như `PLAN.md:85` đã duyệt và giống tiền lệ `SEED_WALLET_DEMO`. Đó là cờ tính năng, không phải bí mật, nên không cần sửa.

## Đề xuất bổ sung

Các mục dưới đây là đề xuất, không phải lỗi. Mỗi mục có thể thành một hàng Question ở bước 1 của task sau.

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Cửa sổ `ROUTE_PRORATA` có tổng dòng khác phần giá của cửa sổ, hoặc không có dòng nào. Kỳ vẫn nhận cửa sổ, đánh dấu `INCLUDED_IN_SETTLEMENT`, nhưng tiền không vào sao kê nào và không ai thấy. `PassAllocationWindow` không mang `PricePaidVnd` (`PassAllocationWindow.java:11`), nên bên dùng không kiểm được | `03-giao-dien-module.md:36` ("Tổng dòng bằng phần giá của cửa sổ") chỉ là cam kết của bên cung cấp. 08 §4.4 (`08-revenue-clearing.md:210-212`) là ràng buộc ứng dụng của bên ghi. Q1 và Q8 không nói bên dùng làm gì khi cam kết bị vi phạm | Thêm `pricePaidVnd` vào `PassAllocationWindow`. Calculator so Σ `allocatedAmountVnd` với giá: lệch, hoặc `ROUTE_PRORATA` mà không có dòng, thì trả 422 và không ghi gì (giống Q1 c). Đây là quy tắc tiền, nên phải hỏi người dùng trước khi làm | S | Có |
| P2 | Bên cung cấp trả số tiền âm, ở dòng phân bổ hoặc cước vé lượt. Hiện số âm đi tới `CK_tblSettlementLine_Amount`, `DataIntegrityViolationException` rơi vào `GlobalExceptionHandler.java:25-29` và người gọi nhận 500 "Lỗi hệ thống không xác định". Tiền không ghi sai vì cả lần tính rollback, nhưng người lập không biết vì sao | Q8 chỉ nói dòng 0 đồng (`SPECS.md:108`). `SPECS.md:155` ghi đã bỏ kiểm số âm vì spec không có câu nào | Hỏi người dùng có cần một `ErrorCode` riêng (ví dụ 422, dữ liệu đầu vào của kỳ không hợp lệ) kèm log tên bên cung cấp hay không | S | Có |
| P3 | Số tiền của dòng phân bổ đổi giữa lúc đọc và lúc đánh dấu, hoặc sau khi tính, mà `Status` vẫn là `CALCULATED`. Câu đọc không khóa dòng (`PassAllocationJdbcRepository.java:42-46`), còn hash chỉ băm id (Q82, `SettlementCalculator.java:77-81`), nên UP-CLR-26 sẽ không phát hiện được thay đổi về số tiền | srs-08 Q82, UP-CLR-21 (băm id, không băm số tiền); 03 §2.1 không nói về khóa | Ở bản thật của Tuấn Anh: `windowsForRun` khóa dòng (`for update`) trong giao dịch của kỳ, hoặc chốt rằng dòng phân bổ chỉ được ghi một lần trước khi chuyển `CALCULATED`. Muốn băm cả số tiền thì phải sửa Q82, và việc đó cần người dùng quyết | M | Có (khóa); băm số tiền thì cần người dùng quyết |
| P4 | `periodMonth` không có cận dưới. `"0001-01"` khớp mẫu (`CreateSettlementRunRequest.java:21`), không phải tháng tương lai (`SettlementRunServiceImpl.java:90`), nên vẫn tạo được kỳ `CLR-00010101-001` | Q7 (c) chỉ nói "tháng đã qua và tháng hiện tại" (`SPECS.md:107`) | Hỏi người dùng có muốn đặt một tháng nhỏ nhất hay không, ví dụ tháng hệ thống bắt đầu chạy, và trả 422 khi nhỏ hơn | S | Có |

## Cập nhật docs

Người cập nhật: `auto-review-docs` (01/11/2026). Đọc lại: `REVIEW.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `SettlementCalculator.java`, `TemporaryPassAllocation.java`, `PassAllocationJdbcRepository.java`, `PassAllocation.java`, `RideQuery.java`, `NotConnectedRideQuery.java`, `SettlementRunServiceImpl.java` (thứ tự trong `calculateRun`), `SettlementRunController.java:66`, ca T33 (`SettlementRunScenarioTest.java:583-589`) và U18 (`SettlementCalculatorTest.java:177-178`), báo cáo surefire của bốn lớp, ba trang overview, `03-giao-dien-module.md` §2.1, `docs/api/chia-duyet.md`. Không sửa mã, test, số mong đợi hay `TEST.md`.

| # | Đã sửa ở | Nội dung |
|---|---|---|
| F1 (mã, UniBot đã sửa) | `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-66-tinh-ky.md` §2.2.1; `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-66-tinh-ky.md` §3.2.3, §3.4; `docs/specs/architecture/03-giao-dien-module.md` §2.1; `SPECS.md` §6 | Chương 2: Q9 (A) áp cho cả dòng 0 đồng, kiểm tổ chức trước rồi mới bỏ dòng 0 đồng; `RideId` của dòng cước 0 đồng vẫn vào hash (Q8 b). Chương 3: thêm đoạn về thứ tự kiểm và U18. 03 §2.1: thêm một đoạn cho bên cung cấp biết kỳ xử lý dòng 0 đồng và dòng của tổ chức ngoài bù trừ thế nào. `docs/api/` không đổi: chưa có endpoint mới, và câu 422 hiện có vẫn đúng (xem ghi chú 1) |
| F2 (test, UniBot đã sửa) | Chương 3 §3.2.3, bảng ca kịch bản; `SPECS.md` §6 | Thêm hàng T33 và câu "kỳ vẫn `DRAFT`, không còn sao kê hay dòng nào". Thêm T33 vào hai dòng đối chiếu (B2, Q1 (a)(d), Q2 và B21, B32, Q6, Q10) |
| F3 (tài liệu) | `.vibe/UNI-66/SPECS.md` §6 | Kết luận `KHỚP SPEC` theo vòng 1 (giữ câu "vòng 2 kết luận khác thì đổi theo"); cột "Kết quả bước 4" điền cho cả 15 dòng; dòng "Ca trong TEST.md" (35/35, T1–T33) và "Unit test" (18/18 = 15 + 3, UNI-64 74/74, toàn bộ 562/562 ngày 31/10/2026 trước T33, U18); thêm "Ghi chú bước 4" (F1–F4 và bốn ghi chú môi trường của `TEST.md`); F1–F4 vào §6.2; P1–P4 của review thành P3–P6 ở §6.3 |
| F4 (tài liệu) | Chương 3 | Sửa đường dẫn thành `docs/api/chia-duyet.md`; 35 lượt chạy kịch bản; `SettlementCalculatorTest` 15, đạt 18/18; câu hồi quy ghi cả hai lần chạy; thêm ghi chú `MSYS2_ENV_CONV_EXCL`; chép nguyên bảng đối chiếu của `SPECS.md` §6 (cột bước 4). Phần (2) của F4 dựa trên giả định chưa đúng, xem ghi chú 2 |
| Chương 1 | Không sửa | `docs/overview/chuong-1-co-so/kien/uni-66-tinh-ky.md` không có câu nào về Q9, dòng 0 đồng hay lỗi đánh dấu. Các liên kết `can-cu-qd-3680.md`, `can-cu-qd-3316.md` và ADR-0003 đều có thật |
| Mục lục | Không sửa | `docs/overview/00-muc-luc.md:18` đã là `Sẵn sàng dán`, đúng với `KHỚP SPEC` |

Ghi chú cho UniBot và người dùng (chưa sửa được vì ngoài phạm vi của agent này):

1. Chú thích OpenAPI ở `SettlementRunController.java:66` (sinh ra `docs/api/chia-duyet.md:552`) ghi "revenue belongs to an organization that is not a settlement party". Sau F1, dòng 0 đồng cũng trả 422 này. Câu này không sai, nhưng nên ghi rõ hơn, ví dụ "a route share or single-ride row, even of 0 VND, belongs to an organization that is not a settlement party (SETTLEMENT_PARTY_MISSING)", rồi chạy lại `scripts/unipass.sh docs`. Thông điệp `ErrorCode.java:94` ("Có doanh thu của tổ chức không tham gia quyết toán") cũng tương tự. Không có chú thích nào sai hẳn.
2. Về F4 (2): `TEST-vn.unipass.clearing.ClearingSchemaScenarioTest.xml` ghi `tests="74"` cho riêng lớp UNI-64, khớp `.vibe/UNI-64/TEST.md:128` (74 + 24 + 9 + 9). Như vậy 74/74 ở `TEST.md:82` là số của riêng lớp đó: chạy chung với `SettlementRunScenarioTest` (34 ca) thì phải ra 108. Câu cũ ở chương 3 về số thì đúng. Ô "Command" và "Result" của `TEST.md:82` nên ghi rõ 74 là của lớp nào. Đây là việc của UniBot, không phải số mong đợi, và agent này không sửa.
3. `PLAN.md:83` và `:124` vẫn ghi tên nhóm `3-chia-duyet` và tệp `docs/api/3-chia-duyet.md`, `docs/api/0-all.md`. Tệp sinh ra thật là `docs/api/chia-duyet.md`, `openapi.json`, `README.md`. Agent này không sửa `PLAN.md`.
4. `server/target/unipass-test-all.log` lúc agent đọc (01/11/2026, khoảng 00:35) là một lượt chạy toàn bộ mới, chưa xong, đã ghi đè log 562/562 mà vòng 1 trích. Số 562/562 trong tài liệu chỉ còn dựa vào `TEST.md:83`. Nếu lượt chạy mới xong, nên ghi kết quả của nó vào `TEST.md` rồi cập nhật dòng "Unit test" của `SPECS.md` §6 và câu hồi quy ở chương 3.
