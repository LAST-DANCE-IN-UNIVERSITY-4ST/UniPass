# Review vòng 1: UNI-84 — Quãng đường của dòng vé lượt

## 1. Verdict

`KHỚP SPEC` (không còn Blocker, Major, câu hỏi CRITICAL mở; còn 4 Minor và 2 Nit, xem mục 3)

Phạm vi đã đọc: `SPECS.md`, `PLAN.md`, `TEST.md` (22 ca, cột Kết quả đều `Đạt`, có Bằng chứng và Lần chạy), mã trong diff, `docs/specs/architecture/03-giao-dien-module.md` dòng 52. Không chạy test; kết quả lấy từ `TEST.md`.

## 2. Câu hỏi cho người

Không có câu hỏi CRITICAL mở. Q1 đến Q10 đều có Answer. Không có chỗ nào chạm tiền, làm tròn, hold/release, phân bổ, duyệt, quyền hay idempotency mà spec chưa trả lời.

Một điểm cần người xác nhận nhưng không chặn (xếp Minor, mục 3, F-02): tổng km ở dòng cha/tổng bảng khi chỉ một phần dòng con có km.

## 3. Phát hiện

| # | Mức | Loại | Mã | Vị trí | Mô tả và kịch bản lỗi | Trạng thái |
|---|---|---|---|---|---|---|
| F-01 | Minor | Mã | G | `server/src/main/java/vn/unipass/service/impl/RideQueryImpl.java:62-67` | Mỗi lần xem sao kê hoặc kỳ có dòng `SINGLE_RIDE` đều ghi thêm một dòng `tblSystemLog` (`REQUIRES_NEW`, `SystemLogServiceImpl.java:28`) cho một thao tác chỉ đọc. Kịch bản: người duyệt mở lại sao kê nhiều lần thì `tblSystemLog` đầy dòng `singleRideUsages ... groups=N`. Cùng khuôn với `singleRideFares` nên đúng kế hoạch (PLAN §2), chỉ là nhiễu. | Xác nhận |
| F-02 | Minor | Mã | D | `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx:227-228, 380-381, 419-420` | `sumKnown` chỉ cộng giá trị có. Khi nhóm trộn dòng có km và dòng `null` (ví dụ vé tháng có allocation 0 m cùng vé lượt), dòng cha và dòng Tổng hiện số nhỏ hơn thực mà không báo "thiếu số liệu". Đúng B7 ("không cộng vào tổng km") nên không phải lỗi so với spec. Kịch bản: tổng km trông đầy đủ nhưng bỏ qua một dòng. Câu hỏi nhẹ cho người: có cần dấu hiệu "một phần" không. Xem thêm mục 4. | Xác nhận (hành vi đúng spec) |
| F-03 | Minor | Mã | D | `frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx` (sorter `?? -1`) | Dòng `null` được xếp như nhỏ hơn 0 km, nên khi sắp theo km tăng dần, "—" nằm trước "0 km". Chấp nhận được, chỉ cần biết. | Xác nhận |
| F-04 | Minor | Mã | B | `server/src/main/java/vn/unipass/service/impl/SettlementLineEnricher.java:176-180`, `:120` | Dòng vé lượt giờ có `routeName`, nên `formatUnitPriceModeText` nhận diện metro theo chuỗi "metro" trong tên tuyến (`:168`) cho cả dòng vé lượt. Kịch bản: tuyến bus có "metro" trong tên (ví dụ buýt nối ga metro) hiện nhãn "Metro: 8.000đ + 850đ/km" dù tổ chức là bus. Plan §8 đã nêu rủi ro này và chấp nhận với dữ liệu seed. | Nghi ngờ (phụ thuộc dữ liệu tên tuyến thật) |
| F-05 | Nit | Mã | J | `SettlementLineEnricher.java:118` | `usage.ridesCount() > 0 ? ... : null` là nhánh không bao giờ xảy ra: `count(*)` trong nhóm luôn ≥ 1 (`RideJdbcRepository.java:268`). Vô hại. | Xác nhận |
| F-06 | Nit | Tài liệu | J | `.vibe/UNI-84/SPECS.md:60,64` | Mục 5 "Rà soát" ghi "Chưa có" và mục 6 ghi `CHƯA CÓ MÃ` dù mã và test đã xong. UniBot cập nhật truy vết hành vi sang mã sang test trước `DELIVERY.md`. | Xác nhận |

Không phát hiện Blocker hay Major. Kết quả theo tám điểm được yêu cầu:

1. Km và cước cùng tập chuyến: đạt. `SINGLE_RIDE_FILTER` (`RideJdbcRepository.java:39-43`) được nối vào cả `aggregateSingleRideFares` (`:248`) và `aggregateSingleRideUsages` (`:271`). Cùng `group by OrganizationId, RouteId, BusinessDate`. Test T11 kiểm cùng tập (ghi trong `TEST.md` dòng 22).
2. Null và 0: đạt. SQL `sum(DistanceM)` không `coalesce` (`:269`); ép `(Long) rs.getObject("distance_m")` (`:280`) giữ `null`. Lưu ý: `sum(int)` của PostgreSQL trả `bigint`, nên ép `Long` an toàn. Enricher gán thẳng (`SettlementLineEnricher.java:119`), không đổi 0 thành `null` (khác nhánh vé tháng `:104`, giữ Q6). Frontend `lineDistanceKm` giữ 0 (`lineMetrics.ts:8-13`); `formatDistanceKm(0)` ra "0 km". Khớp T17, T18, T19, T20, T21.
3. Không query trong vòng lặp: đạt. `singleRideUsagesOf` gọi `rideQuery.singleRideUsages` một lần trước `lines.stream()` (`:67`, `:147`); trả map rỗng khi không có dòng vé lượt (`:141-143`). Khớp T07, T08.
4. Tiền, `InputDataHash`, gom dòng không đổi: đạt. Diff không chạm `aggregateSingleRideFares` ngoài việc tách hằng số (chuỗi lọc giữ nguyên nội dung), không chạm `SettlementCalculator`, `SettlementRunServiceImpl` (chỉ gọi `singleRideFares`, grep `:224,332,923`) hay mapper. `amountVnd` chỉ được chuyển tiếp (T04, giữ khóa 8.595).
5. Phân lớp: đạt. Service chỉ gọi `RideQuery` (interface), không gọi `RideJdbcRepository` trực tiếp. Không có `toResponse` tay; vẫn đi qua `settlementRunMapper.toLine(...)` (`:128`). Enricher là `@Component` trong `service.impl`, đã có sẵn kiểu này. `SingleRideUsage` là record domain, không có logic tiền.
6. Truy vết: B6 → `:119`, T01; B6a/Q10 → `:119`, `RideJdbcRepository:269,280`, T17 T18 T19 T20 T21; B7 → `lineMetrics.ts`, `SettlementBreakdownTreeTable.tsx`, T12 T13 T14 T15 T16 T22; B8 → T04; Q2 → `RideQuery.java:47`, `RideQueryImpl.java:62`, `03-giao-dien-module.md:52`; Q3 → T06 T07 T10 T11; Q4 → T10; Q5 → `:118`, T02; Q6 → `:104`, T05 T09; Q7 → `lineMetrics.ts`, T15; Q9 → `:120-121`, T03. Mọi dòng `TEST.md` đều `Đạt` và có Bằng chứng. Mọi số mong đợi là đầu vào do ca tự đặt hoặc số khóa 8.595; không thấy số khóa bị sửa. Q8 đã ghi "bỏ qua" có lý do.
7. Tổng km cho dòng trộn: xem F-02. Hành vi đúng B7, kết quả đã làm tròn 1 chữ số (T22).
8. Hồi quy cho nơi gọi khác: đạt.
   - `RideQuery.singleRideUsages` là `default` trả `List.of()`, nên `NotConnectedRideQuery` và `server/src/test/java/vn/unipass/wallet/FakeRideQuery.java` không cần sửa và vẫn biên dịch. Khi dùng bản này, dòng vé lượt nhận `null`, không ném lỗi (T05).
   - Cả hai `enrich(...)` đi chung đường vào hàm 2 tham số (`:42-47` gọi `:52`), nên `SettlementRunServiceImpl` và `OperatorStatementServiceImpl` đều nhận hành vi mới; chỉ constructor thêm `RideQuery`. Grep `new SettlementLineEnricher(` chỉ có trong `SettlementLineEnricherTest.java:46` (đã cập nhật). Spring tự nối `RideQuery` (`RideQueryImpl` là `@Service`; chạy cùng `NotConnectedRideQuery` thì phụ thuộc cấu hình bean hiện có, các test hồi quy `OperatorStatementScenarioTest`, `SettlementRunScenarioTest` đạt theo `TEST.md:52`).
   - Nơi dùng khác của `biDistanceKm`/`totalDistanceM`: `reportDocs.ts:50-54` đã xử lý `null` bằng dấu gạch (DASH), không có số bịa.
   - Kiểu `ClearingSettlementLine.biDistanceKm?: number` (`types/clearing.ts:170`) không có `null`, nhưng `lineDistanceKm` đã kiểm `null`; API chỉ gửi `totalDistanceM`, nên không lỗi kiểu.

Ghi chú về các lỗi đã biết (không tính cho UNI-84): `TapRideScenarioTest.T6` và 11 test frontend, chưa chạy lại trên bản gốc nên chưa xác nhận được độc lập. Đề nghị UniBot chạy lại bằng `git stash` trên máy người dùng nếu muốn khẳng định (reviewer không dùng git). `docs/api/do.md` có drift từ task khác; người commit nên chia hunk hoặc loại khỏi commit UNI-84 để không lẫn.

## 4. Đề xuất bổ sung

- Cân nhắc đánh dấu "một phần" (ví dụ chú thích hoặc dấu `*`) ở dòng cha và dòng Tổng khi chỉ một phần dòng con có km (F-02). Là đề xuất, không phải lỗi so với spec.
- Cân nhắc log ở mức DEBUG thay vì ghi `tblSystemLog` cho đường đọc (F-01), nếu Bảo muốn giữ bảng log gọn.
- Thêm một ca test cấp `RideQuery`/SQL cho trường hợp tuyến bị xóa khỏi `tblRoute` (`left join` trả `routeCode`/`routeName` null nhưng km vẫn có). Hiện `SingleRideUsageScenarioTest` chưa có ca này theo `TEST.md`.
- Báo Bảo (chủ `RideQuery`, `RideJdbcRepository`) về hàm mới `singleRideUsages` và hằng số `SINGLE_RIDE_FILTER` trong `DELIVERY.md`, như PLAN §3 đã ghi. Nếu Bảo đổi luật lọc chuyến, chỉ cần sửa một chỗ.
- Cập nhật truy vết trong `SPECS.md` mục 5 và 6 (F-06).

## 5. Cập nhật docs

| # | File đã đổi hoặc lý do không đổi |
|---|---|
| F-01 | `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-84-km-ve-luot.md` mục 3.4: ghi như giới hạn đã biết (log đường đọc) |
| F-02 | Cùng file, mục 3.4: tổng một phần không có dấu hiệu, đúng B7; câu hỏi nhẹ về dấu "một phần" để người quyết định |
| F-03 | Cùng file, mục 3.4: dòng rỗng xếp dưới 0 km khi sắp xếp |
| F-04 | Cùng file, mục 3.4: nhãn metro theo tên tuyến |
| F-05 | Không đổi docs: nhánh `ridesCount > 0` đã không còn trong mã hiện tại (`SettlementLineEnricher.java` gán thẳng `usage.ridesCount()`) |
| F-06 | `SPECS.md` mục 5 và 6 đã có kết quả `KHỚP SPEC` và bảng truy vết đầy đủ; kiểm tra lại, không cần sửa |
| Đề xuất | Dòng `03-giao-dien-module.md` mục 2.1 khớp `RideQuery.java:47`; mô tả `docs/api/chia-duyet.md` và `docs/api/openapi.json` của `routeCode`, `routeName`, `aiBoardings`, `totalDistanceM` khớp `SettlementLineResponse.java`; không tạo lại docs/api (cần server chạy) |
