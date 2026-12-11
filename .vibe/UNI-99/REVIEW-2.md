# Review vòng 2: UNI-99, doanh thu trợ giá cho lượt đi của đối tượng được miễn vé

Người review: `auto-review-round2`. Ngày: 09/12/2026. Nhánh: `feat/UNI-99`. Không sửa mã, test hay spec. Không chạy test; chỉ đọc kết quả đã có.

Đã đọc: SPECS.md, PLAN.md, TEST.md, REVIEW.md; `SubsidyJdbcRepository`, `FreeTicketSubsidyImpl`, `SettlementRunServiceImpl` (calculationOf, recomputeInputDataHash), `SettlementLineEnricher`, `ErrorCode`, `FreeTicketSubsidyScenarioTest` (T12); `docs/api/chia-duyet.md`, `docs/api/openapi.json`, `docs/database/00`, `08`, `srs-08`, ba trang overview UNI-99.

## Tổng điểm: 1/3

(Điểm chỉ để tham khảo. Điều chặn `approve 4` là các mục mở ở dưới: R1 đến R4 còn là câu hỏi CRITICAL chưa có trả lời, và N1 là Major mới.)

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của REVIEW.md đã sửa hoặc có trả lời của người | Đạt | REVIEW.md:24 ghi "Không có Blocker. Không có Major xác nhận". Sửa nhỏ F8 đã có: `SubsidyJdbcRepository.java:60` có `order by pr.PriceVnd desc`. Lưu ý: R1 đến R4 (REVIEW.md:17-20) là CRITICAL, chưa có Answer, nên vẫn chặn; F3, F4, F5, F6, F7 (Minor) chưa sửa (`SubsidyJdbcRepository.java:14,94`, `:88-96`; `FreeTicketSubsidyImpl.java:85-86,169`; `SettlementLineEnricher.java:180-187`) |
| 2 | Mỗi câu hành vi của SPECS khớp mã và một dòng TEST đạt | Chưa đạt | T12 (TEST.md:24) mong "kỳ DAILY: không dòng trợ giá, `TotalSubsidyVnd = 0`", nhưng test chỉ kiểm `subsidyForRun` ném lỗi với một ngày (`FreeTicketSubsidyScenarioTest.java:230-237`); nhánh `PeriodType != MONTHLY` trả `List.of()` (`SettlementRunServiceImpl.java:1021-1025`) vẫn không có test. Ô Result vẫn `Đạt` (F1 chưa xử lý). Các câu còn lại (Q4 đến Q10, Q3a, Q3b) khớp mã và T1 đến T11, T13 đến T16 |
| 3 | `docs/overview/`, SPECS §6 và `docs/api/` khớp mã hiện tại | Chưa đạt | `docs/api/chia-duyet.md:623` (và 7 chỗ khác) và `docs/api/openapi.json:14592,16607` liệt kê enum `revenueClass` không có `RING1_SUBSIDY`, trong khi `RevenueClass.java` đã thêm giá trị này và API trả nó ra. SPECS.md:112 và PLAN.md:7 khẳng định "docs/api không đổi", sai (xem N1) |

## Kiểm lại vòng 1 (không tin kết luận)

- Đã xác nhận F1, F3, F4, F6, F7 còn nguyên trong mã (đọc lại các dòng nêu trên). F5 vẫn có thể xảy ra: `FreeTicketSubsidyImpl.java:166-169` đưa trọng số 0 vào `splitByWeight`, không có `AppException`.
- F8 đã được sửa đúng (`order by pr.PriceVnd desc`). Chọn giá cao nhất khi trùng là một quy ước mới, không có trong spec; chỉ thực tế khi bảng giá có hai dòng `PRIORITY` cùng hiệu lực. Ghi nhận, không chặn.
- R1 đến R4 vẫn là câu hỏi mở. Mã khớp mô tả của vòng 1 (`FreeTicketSubsidyImpl.java:131-134` ném `FREE_SUBSIDY_PRICE_MISSING`; `:201` ném lỗi khi chuyến Vành đai 1 thiếu dữ liệu; `recomputeInputDataHash` gọi `calculate` không có dòng trợ giá nên hash không phủ trợ giá).

## Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Trạng thái | Vị trí | Spec / quy tắc | Tình huống | Cách sửa | Loại |
|---|---|---|---|---|---|---|---|
| N1 | Major | Xác nhận | `docs/api/chia-duyet.md:623,739,856,1175,1268,1361,1514,1610`; `docs/api/openapi.json:14592,16607`; `SPECS.md:112`; `PLAN.md:7,102`; `.vibe/UNI-99/REVIEW.md:87`; overview chương 3 dòng 17 | `unipass-api-docs`; mục tiêu 3 của vòng 2 | UNI-99 thêm `RING1_SUBSIDY` vào enum `RevenueClass` (đã hiện trong `data.lines[].revenueClass` của các endpoint kỳ). Không thêm controller, nhưng hợp đồng phản hồi đổi, nên `docs/api/` cũ. Cả SPECS, PLAN, REVIEW và overview đều ghi "không đổi". Frontend/mobile dựng bảng theo enum này sẽ gặp giá trị lạ. Lệnh `scripts/unipass.sh docs` chưa từng chạy (không có `check=ok`) nên không ai phát hiện. | Chạy lại `node scripts/export-openapi.mjs` (người vận hành, khi stack docker rảnh), stage `docs/api/`; sửa câu "không đổi" ở SPECS §6, overview chương 3 mục 3.2. Cũng nên kiểm `docs/api/chia-duyet.md` có mô tả mã lỗi mới (`FREE_SUBSIDY_COHORT_EMPTY`, `FREE_SUBSIDY_PRICE_MISSING`, `RING1_SUBSIDY_RIDE_INCOMPLETE`, `SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED`, đều 422 trên các endpoint tính kỳ) hay không | Tài liệu |
| N2 | Minor | Xác nhận | `.vibe/UNI-99/SPECS.md:87-89` | `unipass-review` mục 7 | Bảng §6: hàng đầu có 6 ô thay vì 5 (một ô thừa `Khớp; đạt`), hàng "Q6a (b)" để trống cột bước 4. Bảng hiển thị lệch cột. | Sửa hai hàng cho đủ cột | Tài liệu |
| N3 | Minor | Xác nhận | `docs/overview/00-muc-luc.md`; `docs/specs/kien/srs-08-bu-tru.md:78-79` | Docs khớp mã | Mục lục overview chưa có dòng UNI-99 (đã ghi ở REVIEW.md:89 nhưng chưa xử lý). UP-CLR-18a không nhắc hai mã lỗi `FREE_SUBSIDY_PRICE_MISSING` và `RING1_SUBSIDY_RIDE_INCOMPLETE` có trong mã; hai nhánh này chính là R1, R2. | Thêm dòng mục lục khi trang `Sẵn sàng dán`; ghi hai mã lỗi vào srs-08 sau khi người trả lời R1, R2 | Tài liệu |
| N4 | Minor | Xác nhận | `FreeTicketSubsidyImpl.java:128-136,158-160` | Q10 | Tháng không ai miễn phí và không có giá ưu tiên hiệu lực: không lỗi, ghi dòng tổng 0 (đúng Q10). Nhưng tháng không ai miễn phí mà cũng không ai dùng vé tháng: `FreeTicketRevenueCalculator` phải trả 0, không ném `FREE_SUBSIDY_COHORT_EMPTY`. Test T6 chỉ có sẵn vé tháng hay không là chưa rõ; chưa có ca "cả hai nhóm rỗng". Chưa xác nhận lỗi, chỉ là khoảng trống bằng chứng. | Thêm một ca với tháng hoàn toàn trống (kỳ cũ, T16 gần như phủ nếu dữ liệu T16 không có vé tháng) | Mã |

## Câu hỏi cho người

Các mục CRITICAL chưa có trả lời, vẫn chặn `approve 4` (nội dung đầy đủ ở REVIEW.md:17-20):

| # | Câu hỏi ngắn | Đề xuất của round 1 |
|---|---|---|
| R1 | Tháng có người miễn phí mà không có giá vé tháng ưu tiên hiệu lực: chặn kỳ (`FREE_SUBSIDY_PRICE_MISSING`)? | Chặn như Q10 |
| R2 | Chuyến Vành đai 1 `COMPLETED` thiếu cước hoặc cự ly: chặn cả kỳ của mọi nhà vận hành (`RING1_SUBSIDY_RIDE_INCOMPLETE`)? | Chặn kỳ và báo rõ |
| R3 | `CK_tblSettlementLine_StateFunded` (`V57__free_ticket_subsidy.sql:121-123`): giữ chiều ngược (mọi `STATE_SUBSIDY` phải là `FREE_IMPUTED`/`RING1_SUBSIDY`) hay chỉ giữ chiều thuận? | Chỉ chiều thuận |
| R4 | Hash đầu vào không phủ trợ giá: chuyến Vành đai 1 quẹt ra muộn làm kỳ đã nộp thiếu tiền mà không cảnh báo. Chấp nhận cho demo? | Chấp nhận, ghi ở overview |

Thêm một câu cho người (không CRITICAL): N1 cần người vận hành chạy `export-openapi.mjs` vì agent không chạy lệnh đổi trạng thái; có làm trước `approve 4` không?
