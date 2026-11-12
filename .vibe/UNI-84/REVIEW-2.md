# Review vòng 2: UNI-84 — Quãng đường của dòng vé lượt

Người rà: `auto-review-round2` (ngữ cảnh mới, đọc mã trước, sau đó đối chiếu `REVIEW.md`). Không chạy test; kết quả test lấy từ `TEST.md`.

## 1. Tổng điểm: 3/3 (chỉ để tham khảo)

Không có Blocker, Major hay câu hỏi CRITICAL mở. Có 2 phát hiện mới mức Minor và 1 Nit, đều không chặn `approve 4`.

## 2. Ba tiêu chí

| # | Tiêu chí | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Mọi Blocker và Major của `REVIEW.md` đã sửa hoặc có câu trả lời của người | Đạt | `REVIEW.md:5` không có Blocker hay Major (F-01..F-06 đều Minor/Nit). F-05 đã sửa: `SettlementLineEnricher.java:118` gán thẳng `usage.ridesCount()`. F-06 đã sửa: `SPECS.md:60,64` đã có bảng truy vết |
| 2 | Mỗi câu hành vi của `SPECS.md` có mã và dòng `TEST.md` đạt | Đạt | B2 `RideJdbcRepository.java:39-43,248,271` (T11); B6/B6a/Q10 `RideJdbcRepository.java:269,280` và `SettlementLineEnricher.java:119` (T01, T17-T19); Q5 `:118` (T02); Q9 `:120-121` (T03); Q6 `:104` (T05, T09); B7/Q7 `lineMetrics.ts:5-30` và `SettlementBreakdownTreeTable.tsx:176-177` (T12-T16, T20-T22); B8 không chạm `aggregateSingleRideFares` ngoài hằng số chung (T04, khóa 8.595 giữ nguyên). `TEST.md:9-30` 22 ca đều `Đạt`, có bằng chứng, không thấy số mong đợi bị sửa |
| 3 | `docs/overview/`, mục 6 của `SPECS.md`, `docs/api/` khớp mã | Đạt | `docs/api/chia-duyet.md:611,623,629` khớp `@Schema` mới ở `SettlementLineResponse.java` (nullable, mô tả vé lượt); `docs/specs/architecture/03-giao-dien-module.md:52` khớp `RideQuery.java:47`; overview chương 3 mục 3.4 (`uni-84-km-ve-luot.md:40-49`) ghi lại F-01..F-04. Ghi chú: `docs/api/do.md` có drift từ task khác, không do UNI-84 |

## 3. Kiểm tra độc lập từ mã

- Km và cước dùng một tập chuyến: `SINGLE_RIDE_FILTER` (`RideJdbcRepository.java:39-43`) dùng ở cả hai truy vấn (`:248`, `:271`), cùng `group by`. Đúng.
- `sum(DistanceM)` không `coalesce` (`:269`), `(Long) rs.getObject` giữ `null` (`:280`); PostgreSQL `sum(int)` trả `bigint` nên ép `Long` an toàn. 0 giữ 0 (Q10).
- Chỉ một lần gọi `rideQuery.singleRideUsages` cho cả danh sách (`SettlementLineEnricher.java:135-151`), không query trong vòng lặp; trả rỗng khi không có dòng vé lượt.
- Không công thức tiền nào bị chạm, không schema, không migration. Phân lớp đúng: service chỉ gọi interface `RideQuery`; vẫn đi qua `settlementRunMapper.toLine` (`:128`), không `toResponse` tay.
- `left join tblRoute` không bao giờ cho route null trong thực tế vì `tblRide.RouteId` có khóa ngoại tới `tblRoute` (`V11__clearing.sql:100,121` cho bảng kỳ, và dòng được nhóm theo `RouteId` của ride). Đề xuất của vòng 1 "test tuyến bị xóa" không cần thiết.
- Nơi gọi khác của `RideQuery`: `default` trả `List.of()` nên mọi bản cài đặt khác vẫn biên dịch, dòng vé lượt nhận `null` (T05).
- Giao diện: đã xóa 22/13/16/24; `lineDistanceKm` giữ 0; tổng dùng `sumKnown`. Nơi khác dùng `aiBoardings`/`biDistanceKm`: `reportDocs.ts` (xem N-1).

## 4. Phát hiện mới mà vòng 1 bỏ sót

| # | Mức | Loại | Vị trí | Mô tả và kịch bản lỗi | Trạng thái |
|---|---|---|---|---|---|
| N-1 | Minor | Mã | `frontend/src/features/clearing/lib/reportDocs.ts:349-356` | Báo cáo PDF tổng hợp theo tuyến kiểm tra `!== undefined`, nhưng API gửi JSON `null` (các `@Schema` ghi `nullable`, DTO lồng không có `NON_NULL`). Kịch bản: dòng vé lượt không khớp nhóm (`aiBoardings = null`, `totalDistanceM = null`) làm `hasBoardings = true`, `boardings += null` (cộng 0) và `distance = null / 1000 = 0` với `hasDistance = true`, nên báo cáo in "0 lượt / 0 km" thay vì "—". Chính là kiểu số bịa mà B7 muốn bỏ, nằm ở đường in báo cáo mà UNI-84 không sửa (vòng 1 chỉ kết luận "đã xử lý null" ở `reportDocs.ts:50-54`, đúng với hàm `km` nhưng không đúng với đoạn gom `:349-356`). Phụ thuộc việc dòng không khớp có xảy ra với dữ liệu thật (ví dụ chuyến sửa sau khi chốt kỳ làm lệch bộ lọc B2), nên mức Minor. Đề xuất: đổi sang `!= null`/`!== null` hoặc dùng `lineDistanceKm`. Ngoài danh sách file của `PLAN.md`, nên là task riêng hoặc hỏi người. | Nghi ngờ (cần dữ liệu không khớp để tái hiện) |
| N-2 | Minor | Tài liệu | `frontend/src/types/clearing.ts:168,170` | Kiểu `aiBoardings?: number`, `biDistanceKm?: number` không có `null`, trong khi API thật trả `null`. `lineDistanceKm` đã chặn nên giao diện bảng đúng, nhưng chính kiểu sai này là lý do N-1 không bị trình biên dịch bắt. `PLAN.md:56` ghi "không đổi (đã `?`)" nên là lựa chọn có chủ ý, chỉ nêu để người biết. | Xác nhận |
| N-3 | Nit | Mã | `server/src/main/java/vn/unipass/service/impl/SettlementLineEnricher.java:111` | Nhánh vé lượt chạy với mọi dòng không có `SourcePassAllocationId` mà có `SourceRideBusinessDate`. Hiện chỉ dòng vé lượt ghi trường này (`SettlementRunServiceImpl.java:430`), nên đúng. Nếu sau này dòng loại khác (tiền mặt, điều chỉnh) cũng ghi ngày, dòng đó sẽ bị gán nhãn "Vé lượt điện tử" và km. Không phải lỗi hiện tại. | Xác nhận |

Các phát hiện F-01..F-04 của vòng 1 xem như đã đọc và đồng ý, không lặp lại.

## 5. Câu hỏi cho người

Không có câu hỏi CRITICAL chưa trả lời. Một câu nhẹ, không chặn: N-1 (báo cáo PDF in "0 km" cho dòng không có số liệu) sửa trong UNI-84 (thêm `reportDocs.ts` vào phạm vi) hay mở task riêng?

## 6. Ghi chú về lỗi đã biết

`TapRideScenarioTest.T6` và 11 test frontend ở file auth, entitlement, notifications, recommendations, wallet, nav: không có file nào trong diff UNI-84 nằm trong đường chạy của chúng (`TEST.md:54,56`), nhưng chưa chạy lại trên bản gốc nên chưa khẳng định độc lập. `docs/api/do.md` có drift từ task khác; người commit nên chia hunk hoặc loại khỏi commit UNI-84.
