# Review vòng 1: UNI-99, doanh thu trợ giá cho lượt đi của đối tượng được miễn vé

Người review: `auto-review` (vòng 1). Ngày: 09/12/2026. Nhánh: `feat/UNI-99`.

Đã đọc: `.vibe/UNI-99/SPECS.md`, `PLAN.md`, `TEST.md`; `docs/database/08-revenue-clearing.md` (§4.5, §4.6, §4.9, §4.10); `V57__free_ticket_subsidy.sql`; `FreeTicketSubsidyImpl`, `SubsidyJdbcRepository`, `FreeTicketRevenueCalculator`, `Ring1SubsidyCalculator`, `SettlementCalculator`, `DtiAllocationCalculator`, `SettlementRunServiceImpl`, `SettlementLineEnricher`, `TapServiceImpl` (chỗ ghi chuyến miễn phí và Vành đai 1); kết quả ở `server/target/surefire-reports/`. Chưa đọc từng dòng của bốn entity, bốn repository Spring Data và ba trang overview (chỉ đọc trang chương 3).

## 1. Verdict

`KHÔNG KHỚP`

Lý do, không có Blocker: (a) dòng T12 ghi `Đạt` nhưng test đi kèm không kiểm điều T12 mong đợi (F1); (b) còn câu hỏi CRITICAL chưa có trả lời (R1 đến R4), nên không thể nói `KHỚP SPEC`. Bảy lỗi hồi quy `Uni95Journey*Test` đúng là 7 (1 + 2 + 4 trong `server/target/surefire-reports/`), nhưng TEST.md:58 vẫn ghi chưa kiểm xem chúng có sẵn trên `develop` hay không.

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Tháng có người đi miễn phí mà không có giá vé tháng ưu tiên hiệu lực ngày đầu tháng: mã báo lỗi `FREE_SUBSIDY_PRICE_MISSING` và chặn cả kỳ. | SPECS.md:61 (Q6a nói "không còn ca tháng không có vé ưu tiên"); Q10 chỉ nói về thiếu người dùng vé tháng (SPECS.md:65) | FreeTicketSubsidyImpl.java:131-134; SubsidyJdbcRepository.java:56-62 | Nhánh này không có câu nào trong spec. Chặn kỳ, hay xử lý cách khác? | Giữ chặn kỳ như Q10, nhưng người vận hành xác nhận. |
| R2 | CRITICAL | Chuyến Vành đai 1 đã `COMPLETED` nhưng thiếu `BaseFareVnd`, `PerKmVnd` hoặc `DistanceM` làm hỏng cả kỳ (lỗi `RING1_SUBSIDY_RIDE_INCOMPLETE`), không tính 0 và không bỏ qua. | Q3a chỉ quy định chuyến `OPEN` tính 0 (SPECS.md:56); PLAN.md:38 ghi "không đoán số" nhưng SPECS không có câu này | Ring1SubsidyCalculator.java:21-23; FreeTicketSubsidyImpl.java:201 | Một chuyến lỗi dữ liệu có được chặn thanh toán của mọi nhà vận hành trong tháng không? | Chặn kỳ và báo rõ số chuyến lỗi. Người vận hành xác nhận. |
| R3 | CRITICAL | Ràng buộc mới `CK_tblSettlementLine_StateFunded`: dòng là `STATE_SUBSIDY` khi và chỉ khi lớp là `FREE_IMPUTED` hoặc `RING1_SUBSIDY`. Chiều ngược (mọi `STATE_SUBSIDY` phải thuộc hai lớp này) không có trong spec, và chặn dòng `ADJUSTMENT` hay `DEDUCTION` mang nguồn nhà nước trong tương lai. | 08-revenue-clearing.md:332 (FundingSource có ba giá trị, không gắn cứng theo lớp); SPECS.md §1 mục 6 chỉ nói `FREE_IMPUTED` ⇒ `STATE_SUBSIDY` (SPECS.md:19) | V57__free_ticket_subsidy.sql:121-123 | Giữ chiều ngược, hay chỉ giữ chiều thuận (hai lớp ⇒ `STATE_SUBSIDY`)? | Chỉ giữ chiều thuận để không khóa kỳ điều chỉnh (srs-08 Q88, đang ngoài phạm vi). |
| R4 | CRITICAL | Mã băm dữ liệu đầu vào không phủ phần trợ giá (đã ghi ở PLAN A3). Hệ quả cụ thể: chuyến Vành đai 1 còn `OPEN` ở tháng M, rồi quẹt ra sau khi kỳ M đã tính hoặc đã nộp duyệt, trở thành `COMPLETED` + `WAIVED`. Kỳ đã nộp thiếu khoản trợ giá của chuyến đó, và `submitRun`/`approveRun` không báo "dữ liệu đã đổi". | UP-CLR-21 (hash chỉ `A:` và `R:`); PLAN.md:30 | SettlementRunServiceImpl.java:1028-1036 | Chấp nhận giới hạn này cho demo, hay đưa mã của hai dòng tính (`S:` + id) vào hash? | Chấp nhận cho demo, ghi rõ ở overview (đã ghi ở chương 3, mục 3.5). Nếu đưa vào hash thì TEST T16 ("hash y như trước") phải đổi, cần người vận hành quyết. |

## 3. Phát hiện

Không có Blocker. Không có Major xác nhận.

| # | Mức | Trạng thái | Vị trí | Spec | Tình huống | Cách sửa | Loại |
|---|---|---|---|---|---|---|---|
| F1 | Minor | Xác nhận | FreeTicketSubsidyScenarioTest.java:230-237; TEST.md:24; SettlementRunServiceImpl.java:1021-1024 | Q11 (kỳ DAILY không có trợ giá) | TEST.md T12 mong đợi "kỳ `DAILY`: không dòng trợ giá, `TotalSubsidyVnd = 0`" nhưng test chỉ kiểm `subsidyForRun` ném `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED` khi gọi với một ngày. Nhánh `PeriodType != MONTHLY` trả `List.of()` ở `calculationOf` không có test. Ô Result `Đạt` không được bằng chứng ủng hộ. | Sửa dòng T12 trong TEST.md cho đúng điều đã kiểm, hoặc thêm một ca cho nhánh DAILY. Không đổi giá trị kỳ vọng để cho qua. Hiện tạo kỳ DAILY chưa có đường vào (chỉ có `createMonthlyRun`), nên rủi ro thấp. | Tài liệu |
| F2 | Minor | Xác nhận | SPECS.md:83, 105-106; TEST.md:3 | `unipass-review` mục 7 | SPECS.md §6 còn ghi `CHƯA CHẠY TEST`, "Kết quả bước 4" trống, "Ca trong TEST.md: Chưa chạy", "Unit test: Chưa chạy". TEST.md còn `Status: DRAFT` dù T1-T16 đã `Đạt`. Người đọc thấy hai trạng thái trái nhau. | Điền cột bước 4 và đổi Status sau khi vòng review kết thúc (UniBot làm). | Tài liệu |
| F3 | Minor | Xác nhận | SubsidyJdbcRepository.java:14, 94 | `unipass-spring-boot` (gọi xuống một chiều) | Tầng `repository` gọi `Ring1WaiverCalculator.isRing1WaiverDay` ở `service.calculator`, tức đi lên tầng trên, và nhét luật "ngày miễn" vào lúc đọc dữ liệu. | Trả `(BusinessDate, số lượng)` về `FreeTicketSubsidyImpl` rồi lọc ngày ở đó. | Mã |
| F4 | Minor | Xác nhận | SubsidyJdbcRepository.java:88-96; PLAN.md:29 | Q3b-2, A2 | PLAN A2 nói con số ngoại lệ là chuyến buýt ví chưa quẹt ra. Truy vấn không lọc `CoverageType`, nên một chuyến `OPEN` của người đi vé tháng hay người miễn phí, lên ở điểm Vành đai 1 trên tuyến có trợ giá, cũng bị đếm. Chỉ ảnh hưởng con số `OpenRidesExcludedCount`, không ảnh hưởng tiền. T8 không có ca nhiễu loại này. | Thêm `CoverageType = 'STORED_VALUE'` vào truy vấn, thêm một ca có vé tháng `OPEN`. | Mã |
| F5 | Minor | Nghi ngờ | FreeTicketSubsidyImpl.java:164-169; DtiAllocationCalculator.java:85-90 | Q9 | Nếu mọi chuyến miễn phí của tháng có `FareWeightMilli` bằng 0 (hoặc null được `coalesce` thành 0) mà tổng trợ giá > 0, `splitByWeight` ném `IllegalArgumentException`, người dùng thấy lỗi 500 thay vì mã lỗi nghiệp vụ. Xác nhận bằng cách chèn chuyến `COVERED_BY_FREE` có `FareWeightMilli = 0`. `TapServiceImpl.java:732-734` luôn ghi trọng số lúc quẹt vào, nên chỉ xảy ra với dữ liệu lỗi. | Bắt trường hợp tổng trọng số bằng 0 và ném `AppException` rõ nghĩa. | Mã |
| F6 | Minor | Xác nhận | FreeTicketSubsidyImpl.java:85-86; PLAN.md:69 | PLAN ("Ghi `SystemLogService.log` ... số chuyến OPEN ngoại lệ") | Dòng nhật ký nghiệp vụ ghi `free`, `ring1`, `lines`, không ghi số chuyến `OPEN` ngoại lệ như PLAN đã hứa. | Thêm `open=` vào chuỗi nhật ký. | Mã |
| F7 | Minor | Xác nhận | SettlementLineEnricher.java:180-187 | Q12 (chỉ dùng số có sẵn) | Dòng `FREE_IMPUTED` hiển thị nhãn giá "Bus: 3.000đ + 450đ/km", trong khi khoản này tính theo công thức QĐ 3316 (cự ly bình quân × giá ưu tiên), không theo đơn giá km. Với `RING1_SUBSIDY` nhãn đúng. Lỗi cũ của `FREE_IMPUTED` nay mới có dữ liệu thật. | Không gắn nhãn đơn giá cho `FREE_IMPUTED`. | Mã |
| F8 | Minor | Nghi ngờ | SubsidyJdbcRepository.java:56-62 | Q6a (b) | Truy vấn giá ưu tiên lấy `findFirst()` không có `order by`. Nếu bảng giá có hai dòng `PRIORITY` cùng hiệu lực (V18 seed hiện chỉ một), kết quả không ổn định. Xác nhận bằng cách đọc ràng buộc loại trừ của `tblTicketPrice`. | Thêm `order by` rõ ràng, hoặc dựa vào ràng buộc không chồng khoảng nếu đã có. | Mã |

Điểm đã kiểm và đạt, để người sau khỏi đọc lại:
- Tiền chỉ dùng `long` và `BigInteger`, không số thực (FreeTicketRevenueCalculator.java:38-42; Ring1SubsidyCalculator.java:24). Cắt xuống ở bước cuối đúng Q7. Cộng có `Math.addExact`/`multiplyExact`.
- Số bắt buộc: 216.585 + 83.415 có trong `DtiAllocationCalculatorTest` (10/10 đạt). Không số cố định nào bị đổi.
- Trợ giá không vào `GrossRevenueVnd`, vào `SubsidyRevenueVnd`; `Net = Gross + Subsidy − Cash − Deduction` (SettlementCalculator.java:136-143, khớp 08 §4.10).
- Không đếm trùng: chuyến `WAIVED` có `FareAmountVnd = 0` (TapServiceImpl.java:547-549) nên không sinh dòng `SINGLE_RIDE`; nhóm miễn theo đối tượng lọc `COVERED_BY_FREE`, nhóm Vành đai 1 lọc `WAIVED` (SubsidyJdbcRepository.java:31-33, 76-78).
- Chuyến Vành đai 1 giữ `BaseFareVnd`/`PerKmVnd` từ lúc lên xe ví (TapServiceImpl.java:529-549, `markRing1Waived` chỉ đổi `CoverageType`), nên mã đủ dữ liệu để tính cước điện tử.
- Hủy kỳ gọi `voidForRun` cùng giao dịch (SettlementRunServiceImpl.java:399-403); tính lại hủy dòng cũ trước khi ghi dòng mới, có chỉ mục duy nhất một dòng sống mỗi tháng (V57:49, 94).
- Phê duyệt Sở Tài chính dựa trên `TotalSubsidyVnd` đã có sẵn (SettlementRunServiceImpl.java:636), không đổi.
- Không thêm controller, nên không cần `docs/api/`. Không bảng hay cột nào bị xóa hay đổi tên (V57 chỉ thêm; ràng buộc `CK_tblSettlementLine_Class` được thay bằng bản thêm một giá trị).
- 07 và 08 không mâu thuẫn với mã ở các điểm đã kiểm. Chưa đối chiếu hai bảng overview chương 1 và 2.

## 4. Đề xuất bổ sung

Không phải lỗi. Mỗi mục có thể đổi thành câu hỏi ở bước 1 của một task sau.

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Một tháng có người đi miễn phí nhưng chưa ai dùng vé tháng thì chặn cả kỳ (Q10), kể cả tiền vé lượt và vé tháng của mọi nhà vận hành. Với dữ liệu demo nhỏ, tình huống này dễ xảy ra. | SPECS Q10 chọn "báo lỗi chặn" | Chuẩn bị dữ liệu demo luôn có ít nhất một vé tháng `MULTI_MONTH` đã đi trong tháng, ghi vào kịch bản demo. | S | Có |
| P2 | Chuyến Vành đai 1 quẹt ra muộn sau khi kỳ đã tính (R4): tiền trợ giá thiếu, không cảnh báo. | UP-CLR-21 và PLAN A3 | Thêm ghi chú trên màn hoặc tài liệu kỳ: "tính lại kỳ để lấy chuyến quẹt ra muộn". Cách đầy đủ là phủ hash (cỡ M). | S | Có (ghi chú) |
| P3 | Người dùng không biết chuyến Vành đai 1 `OPEN` nào bị bỏ ngoài (Q3b-2 chỉ lưu số đếm). | Q3b-2 (chỉ số đếm) | Sau demo, thêm truy vấn chỉ-đọc liệt kê chuyến theo `tblRing1SubsidyCalc`. | M | Không, để sau |
| P4 | Chuyến miễn phí `EXIT_INFERRED` (quên quẹt ra) bị loại hoàn toàn, nhà vận hành không nhận trợ giá cho chuyến đã chở khách. | README Q8 (demo không suy luận quên xuống cho miễn phí) | Giữ như hiện tại, ghi rõ "designed, not built" cho phần này nếu chưa có. | S | Có (ghi chú) |
| P4b | Chạy lại kiểm hồi quy 7 lỗi `Uni95Journey*Test` trên `develop` sạch để xác nhận chúng có sẵn trước UNI-99. | TEST.md:58 | Người vận hành chạy trên `develop` và ghi kết quả vào TEST.md. | S | Có |

## 5. Bảng đối chiếu

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| §1.2-1.3, Q4-Q7, Q15 | FreeTicketRevenueCalculator.java:24-45 | T1, U1-U4 | Khớp; đã đạt |
| Q8, Q5, A1 | SubsidyJdbcRepository.java:38-53 | T3, T4 | Khớp; đã đạt |
| Q6a (b) | SubsidyJdbcRepository.java:56-62 | T1 | Khớp; xem F8; R1 chưa có câu trả lời |
| Q9, 08 §4.4 | FreeTicketSubsidyImpl.java:162-189 | T2, U8, U9 | Khớp; xem F5 |
| Q3, Q3a, Q3b-1 | Ring1SubsidyCalculator.java; FreeTicketSubsidyImpl.java:192-239 | T7, T9, T10, U5-U7 | Khớp; R2 chưa có câu trả lời |
| Q3b-2, A2 | SubsidyJdbcRepository.java:88-96 | T8 | Lệch nhẹ so với A2 (F4) |
| Q3b-3, Q2 | V57 | T11, T16 | Khớp; R3 chưa có câu trả lời |
| §1.6-1.8, UP-CLR-12 | SettlementCalculator.java:75-143 | T11, T13, U10-U12 | Khớp; đã đạt |
| Q10 | FreeTicketRevenueCalculator.java:35-37; FreeTicketSubsidyImpl.java:158-160 | T5, T6, U3, U4 | Khớp; đã đạt |
| Q11 | SettlementRunServiceImpl.java:1021-1024, 399-403 | T12, T14, T15 | Khớp mã; T12 chưa kiểm đúng nhánh DAILY (F1) |

Mã khớp các câu của spec về công thức, làm tròn, chia về tuyến, tách trợ giá khỏi doanh thu gộp, và hủy hoặc tính lại kỳ. Lệch nhẹ ở F1 (bằng chứng test) và F4 (con số ngoại lệ). Các test đã chạy và đạt (T1-T16, unit); không tự chạy lại.

## 6. Cập nhật docs

Người làm: `auto-review-docs`, 09/12/2026. Không sửa mã, test hay giá trị kỳ vọng.

| Phát hiện | File đã đổi / lý do không đổi |
|---|---|
| F1 (Tài liệu) | `.vibe/UNI-99/SPECS.md` mục 6 (dòng Q11 ghi T12 chưa kiểm nhánh DAILY), `.vibe/UNI-99/TEST.md` dòng Status, chương 3 mục 3.3 và 3.5. Không đổi giá trị kỳ vọng T12 và không đổi ô Result; việc sửa dòng T12 hoặc thêm ca DAILY là của UniBot/người vận hành |
| F2 (Tài liệu) | `.vibe/UNI-99/SPECS.md` mục 6: kết luận, cột bước 4 và bảng hạng mục đã điền; `.vibe/UNI-99/TEST.md` Status đã đổi |
| R1–R4 (câu hỏi người) | Chương 2 mục 2.5 nêu bốn câu mở; SPECS.md mục 6 kết luận `CHỜ NGƯỜI TRẢ LỜI R1–R4`, không ghi `KHỚP SPEC`. Không trả lời thay người |
| F3–F8 (Mã) | Chưa sửa mã nên không đổi docs. SPECS.md mục 6 chỉ ghi chú các lệch ở cột bước 4. Nếu UniBot sửa F4, F5, F6, F7, F8, cần rà lại hàng tương ứng |
| `docs/api/` | Không đổi: không controller nào được thêm hay sửa. `scripts/unipass.sh docs` chưa chạy được do xung đột docker compose với stack chính, chưa có `check=ok`; đã ghi ở SPECS.md mục 6 và chương 3 mục 3.2 |
| Trang overview chương 1 | Không đổi (không có phát hiện nào chạm phạm vi hay căn cứ) |
| Trang overview chương 2, 3 | Đã cập nhật (trạng thái dán `Chưa khớp spec`, câu hỏi mở, giới hạn F1). Chưa chạy `check-readability.mjs` vì trang chưa ở trạng thái `Sẵn sàng dán`. `docs/overview/00-muc-luc.md` chưa có dòng UNI-99, chưa thêm |
