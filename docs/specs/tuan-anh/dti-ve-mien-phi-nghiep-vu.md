# Phân bổ doanh thu cho đối tượng miễn giảm (vé miễn phí): nghiệp vụ để triển khai

Người phụ trách: Tuấn Anh (DTi, vé thời gian). Soạn ngày 03/12/2026 để người vận hành đọc, hiểu rồi quyết định triển khai.
**Trạng thái: tài liệu đọc, chưa phải đặc tả đã duyệt.** Chưa có dòng code nào cho phần này. Mọi chỗ ghi `[CÂU HỎI]` là chỗ nguồn im lặng, cần người vận hành trả lời trước khi code (quy tắc "im lặng là một câu hỏi" của `CLAUDE.md`).

## 0. Trả lời ngắn

- Code hiện tại **đã** chia đúng doanh thu cho vé thời gian của người được giảm giá sau khi mua (vé tháng ưu tiên: DTi chia trên số tiền khách thực trả, `PricePaidVnd`).
- Code hiện tại **chưa** có công thức "doanh thu vé miễn phí" (trợ giá cho thẻ miễn phí). Đặc tả Bù trừ cố ý để ngoài P0: `UP-CLR-18` ở `docs/specs/kien/srs-08-bu-tru.md`. Không có bảng `tblFreeTicketMonthlyCalc` hay `tblFreeTicketAllocationLine` trong bất kỳ migration nào.
- Văn bản gốc **chỉ quy định tổng tiền** của vé miễn phí. Cách chia tổng đó về từng tuyến, và "người dùng vé tháng" là nhóm nào, văn bản không nói. Đó là hai câu hỏi `Q3`, `Q10` đang mở trong `docs/database/README.md`.

## 1. Ba nhóm "miễn giảm" khác nhau

Nhiều người gọi chung là "miễn giảm" nhưng tiền chảy khác nhau. Phải tách ra trước khi code.

| Nhóm | Ai | Khách trả | Doanh thu chia cho nhà vận hành | Trạng thái trong code |
|---|---|---|---|---|
| A. Giảm giá vé tháng (ưu tiên) | Học sinh, sinh viên, công nhân khu công nghiệp: vé tháng bus một tuyến 70.000, liên tuyến 140.000 (QĐ 5290 mục a, ghi lại ở `can-cu-qd-3316.md` mục 2.5) | Giá ưu tiên | Chia theo DTi trên **số tiền khách thực trả** | **Đã có** (`PassAllocationServiceImpl`, `DtiAllocationCalculator`) |
| A'. Được duyệt giảm sau khi đã mua giá thường | Cùng nhóm A, hồ sơ duyệt muộn | Có thể xảy ra từ 10/12/2026 (UNI-97 mục 4.16 Q110): khách chờ duyệt vẫn mua vé tháng giá phổ thông. Vé đó dùng đến hết hạn, hệ thống không hoàn chênh lệch và không đổi giá lùi (bỏ hoàn 08/12/2026, UNI-90 mục 4e) | Như nhóm A: DTi trên `PricePaidVnd`, không trừ phần hoàn | **Đã bỏ** (V56; UP-CLR-11a ngừng áp dụng) |
| B. Vé không tính tiền | Người có công, người cao tuổi (từ 60), người khuyết tật, trẻ dưới 6 tuổi, nhân khẩu hộ nghèo (QĐ 5290 mục 3 và NQ 07/2019 điểm b; `FREE_POOR` là một loại, `03-passenger-identity-entitlement.md` dòng 162) | 0 đồng | Nhà nước trợ giá. Cần công thức quy đổi | **Chưa có** (đề tài của file này) |
| C. Miễn cước theo vùng | Chuyến xe buýt có trợ giá nằm trọn Vành đai 1, 01/07/2026 đến 30/06/2027 (NQ 68/2026 Điều 8 khoản 1) | 0 đồng | Ride vẫn ghi `FareWeightMilli` "doanh thu trợ giá" (`07-afc-events-rides.md` dòng 205) | Cước 0 đã có (`Ring1WaiverCalculator`); tiền trợ giá **chưa** chia |

Nhóm A và A' không cần công thức mới. Phần còn lại của file nói về nhóm B, và nhóm C ở chỗ nó chạm nhóm B ([CÂU HỎI] 6).

## 2. Văn bản gốc nói gì

Nguồn chính: Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Hà Nội, Phụ lục I. Đã được nhóm đọc từ bản PDF trên cổng chính quyền Hà Nội ngày 08/10/2026 (`docs/database/can-cu-qd-3316.md`, mức tin cậy A trong `van-ban-can-cu.md`).

Hôm nay tôi **không đọc lại được** văn bản gốc trên web: `thuvienphapluat.vn` từ chối truy cập (403), `vbpl.vn` chỉ trả khung JavaScript rỗng, `vanban.hanoi.gov.vn` cần gửi biểu mẫu mới tìm được. Vì vậy các câu dưới đây lấy từ bản ghi của nhóm. Kết quả tìm kiếm web hôm nay (bài tóm tắt, mức B/C) khớp hai ý chính, nhưng **không được trích làm căn cứ**: vé miễn phí là doanh thu nhà nước trợ giá, gồm cả tiền vé và bảo hiểm hành khách; vé lượt chia thẳng cho tuyến đã đi.

### 2.1 Định nghĩa (mục 3.1.2)

Vé không tính tiền là vé **định danh** cho người được miễn theo nghị quyết của HĐND. Khoản này là doanh thu nhà nước trợ giá, **gồm cả tiền vé và bảo hiểm hành khách**. Hành khách chọn một trong ba cách: CCCD gắn chip, vé ảo, hoặc thẻ miễn phí vật lý do cơ quan quản lý phát hành.

### 2.2 Công thức doanh thu (mục 3.3)

Vé không tính tiền **coi như vé tháng buýt liên tuyến, lấy mức giá ưu tiên**. Chỉ đếm thẻ **thực tế được hệ thống ghi nhận đã dùng trong tháng**, không đếm thẻ phát hành mà không đi.

```
Doanh thu một vé   =  (cự ly bình quân của người dùng thẻ miễn phí trong tháng)
                      ───────────────────────────────────────────────────────  ×  (giá vé tháng ưu tiên bình quân)
                      (cự ly bình quân của người dùng vé tháng trong tháng)

Tổng doanh thu     =  Doanh thu một vé  ×  số thẻ miễn phí thực tế dùng trong tháng
```

Giải thích bằng lời: nếu người dùng thẻ miễn phí đi trung bình xa bằng người mua vé tháng, thì mỗi thẻ miễn phí "đáng giá" đúng bằng một vé tháng ưu tiên. Họ đi ngắn hơn một nửa thì chỉ đáng giá một nửa.

Ký hiệu khớp với cột trong `docs/database/08-revenue-clearing.md` mục 4.5:

| Ký hiệu | Cột `tblFreeTicketMonthlyCalc` | Ý nghĩa |
|---|---|---|
| d̄_free | `AvgDistanceFreeM` | Cự ly bình quân (mét) của người dùng thẻ miễn phí |
| d̄_month | `AvgDistanceMonthPassM` | Cự ly bình quân (mét) của người dùng vé tháng |
| P̄ | `AvgPriorityMonthPriceVnd` | Giá vé tháng ưu tiên bình quân (đồng) |
| DT_free | `ImputedValuePerTicketVnd` | Doanh thu một vé, đã làm tròn |
| số thẻ | `ActiveFreeTicketsCount` | Số thẻ miễn phí có ít nhất một chuyến trong tháng |
| Tổng | `TotalImputedRevenueVnd` | DT_free × số thẻ |

### 2.3 Chia về tuyến (mục 3.4)

Mục 3.4 viết công thức DTi cho "vé cần phân bổ" (ngày, tuần, tháng liên tuyến, đa phương thức, dài hạn). **Không có câu nào nói vé không tính tiền chia về tuyến bằng cách nào.** Đây là `Q3`. Thiết kế hiện tại đề xuất dùng cùng công thức trọng số trên các chuyến dùng quyền miễn phí (`08-revenue-clearing.md` mục 4.6), nhưng đó là **đề xuất, chưa phải quyết định**.

## 3. Công thức chia về tuyến đã có sẵn (dùng lại nếu chọn đề xuất của Q3)

Trong `DtiAllocationCalculator`:

```
WeightMilli_i = a_i × BaseFareVnd × 1000 + DistanceM_i × PerKmVnd
Share_i       = floor(Tổng × WeightMilli_i / Σ WeightMilli) + phần dư lớn nhất (hòa thì RouteId nhỏ hơn)
Σ Share_i     = Tổng   (luôn khớp, không lệch đồng nào)
```

Ca kiểm thử đã chốt của hàm này: giá 300.000 đồng, trọng số metro 651.200 và bus 250.800, ra 216.585 + 83.415 = 300.000. **Đây là số của vé thời gian, không phải của vé miễn phí.** Số kỳ vọng cho vé miễn phí chưa tồn tại: không được tự tính rồi viết vào test (`CLAUDE.md`: không tính lại số bắt buộc thành số kỳ vọng mới).

## 4. Ví dụ minh họa (số giả định, KHÔNG dùng làm số kiểm thử)

Mục đích duy nhất: để đọc thấy công thức chạy thế nào. Mọi số dưới đây do tôi đặt ra.

Giả sử tháng 12: người dùng vé tháng đi trung bình 10.000 m, người dùng thẻ miễn phí đi trung bình 5.000 m, giá vé tháng ưu tiên bình quân 140.000 đồng, có 1.000 thẻ miễn phí đã dùng.

```
Doanh thu một vé = 5.000 / 10.000 × 140.000 = 70.000 đồng
Tổng doanh thu   = 70.000 × 1.000          = 70.000.000 đồng  (nguồn tiền STATE_SUBSIDY)
```

Tổng 70.000.000 đồng rồi được chia về các tuyến theo mục 3 và vào sao kê của từng nhà vận hành.

## 5. Dữ liệu và code đã có để dùng

| Cần | Đã có chưa | Ở đâu |
|---|---|---|
| Chuyến của thẻ miễn phí | Có. `CoverageType = FREE_ENTITLEMENT`, `FareStatus = COVERED_BY_FREE`, cước 0 | `07-afc-events-rides.md` mục B.2; `RideFareStatus.COVERED_BY_FREE` |
| Chuyến miễn vùng Vành đai 1 | Có. `FareStatus = WAIVED`, vẫn ghi `FareWeightMilli` | `07-afc-events-rides.md` dòng 205; `RideJdbcRepository.markRing1Waived` |
| Cự ly và trọng số mỗi chuyến | Có. `DistanceM`, `FareWeightMilli` | `tblRide`, `RideJdbcRepository` |
| Loại dòng và nguồn tiền cho kỳ | Có sẵn tên: `RevenueClass.FREE_IMPUTED`, `FundingSource.STATE_SUBSIDY` | `enums/`, `V11__clearing.sql` |
| Nhãn "Vé miễn phí / Ưu tiên" trên sao kê | Có | `SettlementLineEnricher` dòng 206 |
| Duyệt cấp 2 có Sở Tài chính khi kỳ có trợ giá | Đã thiết kế (Q93); demo đi nhánh không trợ giá | `srs-08-bu-tru.md` Q93, UP-CLR-27, 28 |
| Bảng `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine` | **Chưa có migration** | Thiết kế ở `08-revenue-clearing.md` mục 4.5, 4.6 |
| Hàm tính DT_free | **Chưa có** | Cần thêm vào `service/calculator/` (hàm thuần số nguyên, không Spring) |

## 6. Câu hỏi cần người vận hành trả lời trước khi code

Mỗi câu ghi nguồn đã tra và phương án. Chưa có câu nào được trả lời.

| # | Câu hỏi | Vì sao nguồn chưa đủ | Phương án |
|---|---|---|---|
| 1 | **Có đưa vé miễn phí vào P0 không?** | `UP-CLR-18` đang ghi P0 không tính; `CLAUDE.md` ghi "designed, not built" cho nhiều phần quanh đây | (a) Giữ "designed, not built", chỉ viết tài liệu (không code). (b) Làm một phần: chỉ tính tổng DT_free, chưa chia tuyến. (c) Làm cả chia tuyến. Chọn (b) hoặc (c) phải sửa `UP-CLR-18` và ghi vào "Nhật ký thay đổi thiết kế" |
| 2 | **Q10: "người dùng vé tháng" là nhóm nào?** | QĐ 3316 không nói (`can-cu-qd-3316.md` mục 2.6). Trả lời 30/10/2026 (UNI-58 Q16 a): designed, not built | Mọi người mua vé tháng trong tháng; chỉ người mua vé tháng ưu tiên (tên cột đề xuất `MONTH_PASS_PRIORITY_USERS`); chỉ vé tháng bus liên tuyến (vì văn bản coi vé miễn phí như vé này) |
| 3 | **Q3: chia tổng về tuyến theo cách nào?** | QĐ chỉ nói tổng | Mặc định: theo trọng số DTi trên các chuyến dùng quyền miễn phí trong tháng. Khác: chia đều theo số lượt lên |
| 4 | **"Giá vé tháng ưu tiên bình quân" lấy giá nào?** | Văn bản nói "coi như vé tháng buýt liên tuyến, mức ưu tiên" (bus liên tuyến ưu tiên 140.000 theo QĐ 5290) nhưng sản phẩm liên thông tháng ưu tiên trong seed là 250.000 | Giá bus liên tuyến ưu tiên (140.000); hoặc bình quân giá thực trả của các vé tháng ưu tiên bán ra trong tháng (từ `tblPassengerTicket`) |
| 5 | **Làm tròn DT_free thế nào?** | Văn bản không nêu. Cột là `bigint` nên phải có quy tắc. UNI-90 đã chọn FLOOR cho tiền hoàn (xác nhận 17/11/2026) | Làm tròn xuống (FLOOR) cho nhất quán với tiền hoàn; không có căn cứ chọn hướng khác |
| 6 | **Chuyến miễn Vành đai 1 (`WAIVED`) có tính vào "thẻ miễn phí dùng trong tháng" không?** | Đây là chính sách vùng, không phải thẻ miễn phí; khách có thể không có thẻ miễn phí nào. Ride vẫn ghi `FareWeightMilli` "doanh thu trợ giá" nhưng chưa ai nói trợ giá đó theo công thức nào | Tính riêng bằng cách khác (nguồn ngân sách của NQ 68/2026); hoặc gộp vào cùng công thức; hoặc để ngoài P0 |
| 7 | **Cự ly của chuyến chưa có tap-out (`OPEN`)** | `07-afc-events-rides.md` mục B.2 và UNI-58 Q4: chuyến thẻ miễn phí có thể để `OPEN`, không vào DTi, demo không suy luận quên xuống. Vậy d̄_free thiếu chuyến | Chỉ tính chuyến có cự ly (`COMPLETED`); hoặc suy đích như vé lượt (cần câu trả lời mới, đang bị loại khỏi demo) |
| 8 | **Bảo hiểm hành khách** | Văn bản nói khoản trợ giá "gồm cả tiền vé và bảo hiểm hành khách". Hệ thống không có bảng nào cho bảo hiểm | Công thức chỉ ra phần tiền vé; bảo hiểm ngoài phạm vi và ghi rõ trong tài liệu |
| 9 | **Tháng chưa đủ dữ liệu (không có người dùng vé tháng hoặc d̄_month = 0)** | Thiết kế có ràng buộc `AvgDistanceMonthPassM > 0 OR ActiveFreeTicketsCount = 0` nhưng chưa nói tháng đó xử lý ra sao | Báo lỗi, không sinh dòng; kỳ ghi chú "chưa tính được" |
| 10 | **Ai duyệt khoản trợ giá** | Q93 đã trả lời: Sở Tài chính cùng Sở Giao thông Vận tải duyệt cấp 2 khi kỳ có trợ giá lớn hơn 0 | Không cần hỏi lại; cần kiểm tra code chạy đúng khi `TotalSubsidyVnd > 0` (hiện đường này chưa bao giờ chạy) |

## 7. Việc phải làm nếu quyết định triển khai (chưa làm)

Theo năm cổng của `CLAUDE.md`, cần mã Jira (chưa có, không tự đặt). Trình tự đề xuất:

1. **Bước 1, phân tích:** điền cột Answer cho các câu ở mục 6, đặc biệt câu 1, 2, 3, 4, 5, 6, 7. `approve 1` chỉ khi mọi ô Answer đã điền.
2. **Quy tắc đổi thiết kế:** sửa `UP-CLR-18` là đổi hành vi đã khóa. Ghi quyết định vào `docs/database/08-revenue-clearing.md` ("Nhật ký thay đổi thiết kế"), trang tổng quan chức năng, `SPECS.md` và `DELIVERY.md`. Báo Kiên vì `TotalSubsidyVnd`, duyệt cấp 2 và sao kê thuộc phần của Kiên.
3. **Bước 2, kế hoạch và test:** số kỳ vọng phải đến từ đặc tả đã duyệt. Cần ít nhất một ca kiểm thử mới có số do người vận hành chốt (không dùng số ở mục 4).
4. **Bước 3, code** (nếu chọn mức (c) ở câu 1):
   - Migration tiếp theo: `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine` theo `08-revenue-clearing.md` mục 4.5, 4.6 (lấy số `V` kế tiếp trong thư mục migration).
   - `FreeTicketImputationCalculator` trong `service/calculator/`: số nguyên (`MoneyVnd`, `DistanceMetres`), tránh số thực, dùng `Math.multiplyExact`; tái dùng `DtiAllocationCalculator.splitByWeight` cho phần chia tuyến.
   - Một service chạy cuối tháng, ghi dòng `FREE_IMPUTED` với `FundingSource.STATE_SUBSIDY` vào kỳ bù trừ.
   - Khi `TotalSubsidyVnd > 0`: kiểm tra đường duyệt có Sở Tài chính (UP-CLR-27, 28).
   - Mapper MapStruct cho DTO, annotation OpenAPI nếu thêm endpoint.
5. **Bước 4, kiểm thử:** hai hướng sai phải có test: tổng các dòng tuyến luôn bằng tổng DT_free; một thẻ không đi không được đếm.

## 8. Màn hình của app và API mà màn đó gọi

Mọi đường dẫn bên dưới nằm sau tiền tố `API_BASE_PATH` (mặc định `/api/v1`). Cột "Có trong `openapi.json`" đã đối chiếu từng đường với `docs/api/openapi.json` ngày 03/12/2026: **tất cả đều có**. Quyền lấy từ `@PreAuthorize` của controller. Màn hình và hàm gọi lấy từ `frontend/src/app/(dashboard)/`, `features/` và `services/`.

**Hôm nay không màn hình nào có số liệu vé miễn phí.** Không có endpoint nào tính DT_free, và `RevenueClass.FREE_IMPUTED` chưa được ghi dòng nào. Các màn dưới đây là nơi số liệu đó (nếu làm) sẽ hiện, hoặc là nơi nhóm A và A' đang chạy.

### 8.1 Màn của nhân viên bù trừ (nơi DTi chạy và hiện kết quả)

| Màn (route) | Hàm trong `clearingService.ts` | Phương thức và API | Quyền | Việc của màn |
|---|---|---|---|---|
| Danh sách kỳ bù trừ `/settlement` | `getSettlementRuns`, `getSettlementTasks` | `GET /settlement-runs`, `GET /settlement-tasks` | `SETTLEMENT:READ` | Xem kỳ và việc đang chờ |
| | `createSettlementRun` | `POST /settlement-runs` | `SETTLEMENT:RUN` | Tạo kỳ |
| Chi tiết kỳ `/settlement/{runId}` | `getSettlementRun`, `getSettlementApprovals`, `getRoutes` | `GET /settlement-runs/{id}`, `GET /settlement-runs/{id}/approvals`, `GET /routes` | `SETTLEMENT:READ` (approvals: `RUN` hoặc `APPROVE`) | Xem số liệu kỳ, lịch sử duyệt, tên tuyến |
| | `prepareAndCalculateSettlementRun` = `runSettlementAllocationJob` rồi `calculateSettlementRun` | `POST /settlement-runs/{id}/allocation-jobs` rồi `POST /settlement-runs/{id}/calculations` | `SETTLEMENT:RUN` | **Chạy phân bổ DTi cho vé thời gian** rồi tính kỳ. Đây là nơi công thức DTi của nhóm A và A' chạy |
| | `recalculateSettlementRun` | `POST /settlement-runs/{id}/recalculations` | `SETTLEMENT:RUN` | Tính lại kỳ |
| | `submitSettlementRun`, `voidSettlementRun` | `POST /settlement-runs/{id}/submit`, `POST /settlement-runs/{id}/void` | `RUN`, `VOID` | Trình duyệt, hủy kỳ |
| | `getSettlementStatements` | `GET /settlement-runs/{id}/statements` | `SETTLEMENT:READ` | Sao kê theo nhà vận hành của kỳ |

### 8.2 Màn sao kê (nơi số tiền từng tuyến và dòng loại "Vé miễn phí / Ưu tiên" hiện)

| Màn (route) | Hàm | Phương thức và API | Việc của màn |
|---|---|---|---|
| Danh sách sao kê `/statements` | `getSettlementRuns`, `getSettlementTasks`, `getSettlementStatements` | `GET /settlement-runs`, `GET /settlement-tasks`, `GET /settlement-runs/{id}/statements` | Chọn kỳ, xem sao kê |
| Chi tiết sao kê `/statements/{statementId}` | `getOperatorStatement`, `getSettlementRun` | `GET /operator-statements/{id}`, `GET /settlement-runs/{id}` | Số tiền từng tuyến, aᵢ, bᵢ (UP-CLR-19). Nhãn "Vé miễn phí / Ưu tiên" do `SettlementLineEnricher` gắn cho dòng `FREE_IMPUTED` |
| | `confirmOperatorStatement`, `disputeOperatorStatement` | `POST /operator-statements/{id}/confirm`, `POST /operator-statements/{id}/dispute` | Nhà vận hành xác nhận hoặc từ chối sao kê |
| | `deleteStatementEvidence` và tải bằng chứng | `POST /operator-statements/{id}/evidence`, `DELETE /operator-statements/{id}/evidence/{evidenceId}` | Đính kèm, xóa bằng chứng |

### 8.3 Màn duyệt (nơi kỳ có trợ giá cần thêm Sở Tài chính)

| Màn (route) | Hàm | Phương thức và API | Quyền |
|---|---|---|---|
| Danh sách duyệt `/approvals` | `getSettlementRuns`, `getSettlementTasks` | `GET /settlement-runs`, `GET /settlement-tasks` | `SETTLEMENT:READ` |
| Chi tiết duyệt `/approvals/{runId}` | `getSettlementRun`, `getSettlementApprovals`, `getRoutes` | `GET /settlement-runs/{id}`, `GET /settlement-runs/{id}/approvals`, `GET /routes` | `READ`; approvals: `RUN` hoặc `APPROVE` |
| | `approveSettlementRun`, `rejectSettlementRun` | `POST /settlement-runs/{id}/approve`, `POST /settlement-runs/{id}/reject` | `SETTLEMENT:APPROVE` hoặc `RUN` |
| | `deleteDecisionEvidence` và tải lên | `POST /settlement-runs/{id}/decision-evidence`, `DELETE /settlement-runs/{id}/decision-evidence/{evidenceId}` | `APPROVE` hoặc `RUN` |

Ghi chú: `GET /settlement-runs/{id}/comparisons` (so sánh phiên bản, `SETTLEMENT:READ`) có trong API và `clearingService.ts`, tôi chưa kiểm màn nào dùng nó.

### 8.4 Màn của hành khách (nơi nhóm A, A' và B phát sinh)

| Màn (route) | Hàm | Phương thức và API | Liên quan đến miễn giảm thế nào |
|---|---|---|---|
| Nộp hồ sơ miễn giảm (bước chọn quyền lợi khi mua vé, `PurchaseBenefitStep` trong `/tickets`; `PassengerVerifyWizard` cũng gọi form này nhưng hiện không được màn nào import) | `listEntitlementTypes`, `listMyEntitlements`, `ocrEntitlementEvidence`, `submitEntitlementApplication` | `GET /entitlement-types`, `GET /passengers/me/entitlements`, `POST /passengers/me/entitlements/ocr`, `POST /passengers/me/entitlements` | Khách nộp hồ sơ để thành `FREE` hoặc `PRIORITY` (nhóm B, A) |
| Mua vé `/tickets` | `placeTicketOrder`, `payTicketOrder`, `listMyTickets`, `cancelTicket`, `listLegalBasis` | `POST /ticket-orders`, `POST /ticket-orders/{id}/payments`, `GET /passenger-tickets/mine`, `POST /passenger-tickets/{id}/cancel`, `GET /fares/legal-basis` | Vé tháng giá ưu tiên (nhóm A): số khách thực trả đi vào `PricePaidVnd` rồi vào DTi |
| Lịch sử chuyến `/trips` (`RideHistoryList`), chi tiêu `/spending` và thẻ `/card` (cùng gọi) | `listMyRides` | `GET /rides/mine` | Chuyến của thẻ miễn phí hiện cước 0 (`COVERED_BY_FREE`, `WAIVED`) |

### 8.5 Màn của nhân viên duyệt hồ sơ miễn giảm

| Màn (route) | Hàm | Phương thức và API | Việc của màn |
|---|---|---|---|
| Duyệt hồ sơ `/entitlements/review` | `listReviewEntitlements`, `approveEntitlement`, `rejectEntitlement` | `GET /entitlements`, `POST /entitlements/{id}/approve`, `POST /entitlements/{id}/reject` | Duyệt hoặc từ chối hồ sơ. Duyệt hồ sơ không còn sinh khoản hoàn nào; trong lúc hồ sơ chờ duyệt, khách không mua được vé tháng (nhóm A') |

### 8.6 API cần thêm nếu triển khai nhóm B (chưa tồn tại, chỉ là gợi ý để thảo luận)

Chưa có endpoint, nên **không có đường dẫn nào để ghi chắc**. Nếu chọn mức (b) hoặc (c) của câu hỏi 1, có hai hướng; chọn theo cách đã làm với `allocation-jobs`:

- Tính DT_free trong cùng lần `POST /settlement-runs/{id}/allocation-jobs` (không thêm endpoint, màn chi tiết kỳ không đổi, chỉ thêm dòng `FREE_IMPUTED` trong sao kê).
- Hoặc thêm endpoint riêng (ví dụ cho tháng đã chọn), kèm `@PreAuthorize("hasAuthority('SETTLEMENT:RUN')")`, annotation OpenAPI và chạy `node scripts/export-openapi.mjs`. Tên đường dẫn do người vận hành chốt ở bước 1.

## 9. Nguồn

- QĐ 3316/QĐ-UBND ngày 27/06/2025, Phụ lục I mục 3.1.2, 3.3, 3.4 (qua `docs/database/can-cu-qd-3316.md` mục 2.2, 2.6, 2.7; chưa đọc lại bản gốc hôm nay).
- `docs/database/08-revenue-clearing.md` mục 1 (công thức), 4.3 đến 4.6, 4.9; nhật ký thay đổi 17/11/2026.
- `docs/database/07-afc-events-rides.md` mục B (chọn quyền chi trả).
- `docs/database/van-ban-can-cu.md` (bảng mức tin cậy văn bản).
- `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-11a, 18, 27, 28 và bảng Q3, Q10, Q93.
- Code: `DtiAllocationCalculator`, `PassAllocationServiceImpl`, `SettlementLineEnricher`, `RideJdbcRepository`, `FundingSource`, `RevenueClass`.
- NQ 07/2019/NQ-HĐND (danh sách đối tượng miễn vé) và NQ 68/2026/NQ-HĐND Điều 8 khoản 1: lấy qua bản ghi trong repo, **chưa đọc được bản gốc hôm nay** (xem mục 2).
- Màn hình và API (mục 8): `frontend/src/app/(dashboard)/`, `frontend/src/features/*`, `frontend/src/services/*.ts`, `docs/api/openapi.json`, `server/src/main/java/vn/unipass/controller/SettlementRunController.java`.
