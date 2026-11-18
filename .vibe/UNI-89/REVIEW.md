# REVIEW (vòng 1, lần 2) — UNI-89: thống kê chi tiêu, sao kê ví, hành trình mô phỏng, màn quét `/gate`, dashboard tap nhân viên

Đã đọc: `SPECS.md` (4.8 đến 4.11, Q1 đến Q26), `PLAN.md`, `TEST.md`, `SESSION.md`, ba trang overview, `docs/database/07-afc-events-rides.md`, `V17__iam_seed.sql`, `V03__network.sql`, mã backend (`StaffAnalyticsController`, `StaffAnalyticsServiceImpl`, `StaffAnalyticsJdbcRepository`, `StaffAnalyticsFilter`, `TapServiceImpl`), mã frontend (`features/dashboard/**`, `dashboardService.ts`, `dashboard/page.tsx`, `GateTapPanel.tsx`, `features/spending`), test `server/src/test/java/vn/unipass/dashboard/`. Không chạy test, không sửa mã. Không báo lại các lỗi đã biết (14 test frontend, lint `react-hooks/refs`, `UNI-100 T6`, T52/T69, `frontend/.env.example`).

## 1. Kết luận

`KHÔNG KHỚP`

Lý do:
- Có 2 Major xác nhận: D1 (thẻ "Quẹt bị từ chối" và mục "Quẹt bị từ chối" ở tab Cần kiểm tra không thể có dữ liệu thật vì không đoạn mã production nào ghi dòng từ chối) và G1 (số thứ tự thiết bị giữ lại sau khi quẹt lỗi nhưng không gắn với mã QR, khách kế tiếp có thể nhận lại kết quả của khách trước mà không bị ghi chuyến).
- Có 2 câu hỏi CRITICAL chưa có Answer (R4, R5), liên quan đến quyền xem và dữ liệu từ chối.
- `TEST.md` còn T52 và T69 `Chưa test` (đã biết).

Không thấy Blocker. SQL của `StaffAnalyticsJdbcRepository` an toàn (xem mục "Đã kiểm và đạt"). Tiền là số nguyên VND, không số thực, không làm tròn, không đổi bảng hay cột.

## 2. Đã sửa từ lần 1

| Mã cũ | Kết quả | Căn cứ |
|---|---|---|
| F1 (Major, `deviceSeq` phải giữ sau quẹt lỗi) | Đã sửa một phần: giữ số sau lỗi, có 2 test. Phát sinh lỗi mới G1 bên dưới | `GateTapPanel.tsx:65-67,87-88,96`; `GateTapPanel.test.tsx:202,219` |
| F5 (nút nhanh theo giờ Việt Nam) | Đã sửa | `SpendingFilters.tsx:9,20,64` dùng `vietnamDay` |
| R1 (Q19 chiều quẹt) | Đã có Answer | `SPECS.md:161` "đồng ý (a)" |
| R3 (`REVERSAL` và `ADJUSTMENT`) | Đã có Answer | `SPECS.md:196` Q26 |
| F10 (Q19 chưa chốt trong SPECS) | Đã sửa | `SPECS.md:161` |
| R2 | Đóng cùng F1, còn G1 | như trên |

Các Minor F2, F3, F4, F6, F7, F8, F9, F11 của lần 1 chưa thấy được sửa và không được nêu là đã sửa. F4 (khoảng ngày 400 ngày): `SpendingFilters.tsx` vẫn không có `disabledDate` hay giới hạn 366 ngày, còn mở.

## 3. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất |
|---|---|---|---|---|---|---|
| R4 | CRITICAL (quyền xem, che dữ liệu) | Ai ngoài nhân viên Transeco, Metro và FMC được xem dashboard, danh sách chuyến (mã hành khách đã che) và cảnh báo gian lận toàn mạng? Mã hiện cho mọi người có `RIDE:READ` hoặc `GATE:TAP` mà tổ chức không phải `BUS_OPERATOR` hay `METRO_OPERATOR` thấy toàn mạng: Sở Xây dựng, Sở Tài chính, hỗ trợ, kiểm toán, và cả tài khoản không có dòng nhân viên (tổ chức null). Ngoài ra khóa là theo phương tiện (bus hoặc metro), không theo tuyến của đơn vị | `SPECS.md:193` Q23 chỉ nói "nhân viên đơn vị chỉ thấy chuyến của tuyến đơn vị mình, FMC thấy toàn mạng" | `StaffAnalyticsServiceImpl.java:204-231` (khóa chỉ khi loại tổ chức là nhà vận hành, mọi trường hợp khác là `ALL`); `V17__iam_seed.sql:63-79` (vai trò có `RIDE:READ`: OPERATOR_ACCOUNTANT, CLEARING_OPERATOR, CLEARING_APPROVER, REGULATOR_APPROVER, SUPPORT_AGENT, AUDITOR); `:97-110` (5 tổ chức) | (a) giữ: mọi tổ chức không phải nhà vận hành thấy toàn mạng, kể cả khi không có dòng nhân viên; (b) chỉ FMC; (c) khóa theo tuyến của nhà vận hành (`tblRouteOperator`) thay vì theo phương tiện | Không chọn thay người dùng. Nếu (a), ghi rõ vào SPECS 4.11 và overview |
| R5 | CRITICAL (dữ liệu quyết định số liệu từ chối) | Quẹt bị từ chối có phải được ghi vào `tblTapEvent` không? Hiện `TapServiceImpl` ném `AppException` và rollback, chỉ ghi dòng `ALLOW`. Spec 4.11 coi `tblTapEvent` "có kết quả từ chối" | `SPECS.md:171` ("`tblTapEvent` (có kết quả từ chối)"); `docs/database/07-afc-events-rides.md:122` (`DENY_*` là giá trị `ResultCode`); `srs-07` | `TapServiceImpl.java:180,278` chỉ có `TapResultCode.ALLOW` khi ghi; không nơi nào trong `server/src/main` dùng `TapResultCode.DENY_*` (grep) | (a) sửa luồng tap để ghi sự kiện từ chối (đổi hành vi tap, thuộc Bảo, cần spec); (b) bỏ thẻ "Quẹt bị từ chối", mục TAP_DENIED và bộ lọc kết quả khỏi dashboard, ghi "designed, not built" | Không chọn thay người dùng |

## 4. Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| D1 | Major | Xác nhận | Mã + Tài liệu (chờ R5) | `StaffAnalyticsJdbcRepository.java:102` (đếm `ResultCode <> 'ALLOW'`), `:294-295`; `StaffAnalyticsServiceImpl.java:148-151`; `DashboardKpis.tsx:95-100`; `ExceptionsTab.tsx:12-18`; `TapEventsTab.tsx` (bộ lọc kết quả) | `SPECS.md:171,179,183`; `docs/overview/chuong-2.../uni-89-...md:40-46` | Thẻ "Quẹt bị từ chối" có chú thích "mã không hợp lệ, hết hạn, thiếu số dư" (`DashboardKpis.tsx:97`). Các lỗi này đều ném `AppException`, giao dịch rollback, không có dòng `DENY_*` (`TapServiceImpl.java:180,278`; không nơi nào ghi `DENY`). Trên dữ liệu thật thẻ luôn là 0 và danh sách "TAP_DENIED" luôn rỗng, nhưng màn hiện như số đo thật ("Không có gì cần kiểm tra trong kỳ này"). Test T90 và T99 chỉ đạt vì chèn dòng từ chối trực tiếp vào bảng (`StaffAnalyticsRepositoryScenarioTest`), không đi qua `POST /taps`. Overview chương 2 ghi "Quẹt bị từ chối" như tính năng đã làm | Theo R5. Nếu (b): bỏ thẻ và mục, sửa overview. Nếu (a): thêm ca test đi qua `POST /taps` rồi đọc dashboard |
| G1 | Major | Xác nhận | Mã | `frontend/src/features/gate/components/GateTapPanel.tsx:67,87-88,96`; `server/.../TapServiceImpl.java:116-124` | `docs/database/07-afc-events-rides.md:20,71`; `CLAUDE.md` (không trừ hai lần); `TEST.md` T4 | `pendingSeqRef` giữ số sau mọi lỗi, không gắn với mã QR và chiều quẹt. Máy chủ tìm lại theo `(DeviceId, DeviceSeq, BusinessDate)` và trả kết quả đã lưu, không so QR (`TapServiceImpl.java:116-124`). Khách A quẹt xe buýt điện tử, server ghi chuyến và hold nhưng phản hồi mất (lỗi mạng, hết giờ). Khách B quẹt QR khác trước khi ai quẹt lại A: B dùng cùng số, nhận lại "Mời lên xe" của A, không có chuyến và không có hold cho B. Cũng xảy ra khi nhân viên đổi công tắc Máy vào/Máy ra giữa chừng. Test mới chỉ kiểm cùng QR (`GateTapPanel.test.tsx:202`) | Lưu `{seq, qr, direction}` trong ref; dùng lại số chỉ khi cùng QR và cùng chiều, khác thì cấp số mới. Thêm ca test "lỗi rồi quẹt QR khác dùng số khác" |
| D2 | Major | Nghi ngờ (phụ thuộc R4) | Mã | `StaffAnalyticsServiceImpl.java:204-231`; `StaffAnalyticsController.java:46,60,78,87,107` | `SPECS.md:193` Q23 | Quyền dashboard cho mọi `RIDE:READ`/`GATE:TAP`. Tổ chức không phải nhà vận hành, hoặc tài khoản không có dòng nhân viên (`CurrentUserServiceImpl.currentOrganizationId` trả null), rơi vào `ALL`: thấy mọi chuyến, tap, thiết bị và cảnh báo gian lận. Mặc định mở thay vì đóng. Khóa theo phương tiện chứ không theo tuyến của đơn vị, đúng chỉ khi mỗi phương tiện có một nhà vận hành | Chờ R4. Nếu giữ (a): ghi vào tài liệu. Nếu không: mặc định đóng khi không xác định được tổ chức |
| D3 | Minor | Xác nhận | Mã | `StaffAnalyticsServiceImpl.java:181-183`; `StaffDashboardScreen.tsx:76`; `DashboardFilters.tsx:98-107` | `PLAN.md:76` (kỳ tối đa 90 ngày) | Chọn khoảng 120 ngày: backend lặng lẽ cắt `from` còn 90 ngày, không báo. Tiêu đề màn lấy `applied.from/to` (kỳ khách chọn), không lấy `data.from/data.to` (kỳ thật), nên ghi 120 ngày trong khi số là 90 ngày. Danh sách chuyến, quẹt, CSV cũng bị cắt mà không có chỗ nào cho biết | Hiện kỳ thật từ `data.from/to`; giới hạn `RangePicker` 90 ngày hoặc báo "đã cắt còn 90 ngày"; hoặc trả 400 như `spending-summary` |
| D4 | Minor | Xác nhận | Mã | `StaffAnalyticsServiceImpl.java:143-170`, `:159`; `ExceptionsTab.tsx:50` | `SPECS.md:183` | Tab Cần kiểm tra lấy tối đa 50 mục mỗi loại, tổng tối đa 100, không báo bị cắt, không có tổng. Cảnh báo gian lận bị ẩn khi có bất kỳ bộ lọc tuyến, ga, phương tiện hoặc khi là nhân viên đơn vị, nhưng màn ghi "Không có gì cần kiểm tra trong kỳ này", dễ hiểu nhầm là không có cảnh báo | Trả kèm tổng và cờ `fraudHidden`; hiện chú thích "Cảnh báo gian lận chỉ xem được ở phạm vi toàn mạng, không lọc" |
| D5 | Minor | Xác nhận | Mã | `StaffAnalyticsJdbcRepository.java:157-160,170-174`; `OverviewTab.tsx:154-192` | `SPECS.md:179,185` | Cột "Số chuyến" ở bảng Bus và Metro và "Tuyến đông khách nhất" đếm mọi trạng thái (gồm `OPEN`, `CANCELLED`, `DISPUTED`, `FARE_FAILED`), trong khi thẻ "Chuyến hoàn tất" chỉ đếm xong và cước chỉ cộng chuyến đã xong. Cạnh nhau, số chuyến và cước không cùng căn cứ; xếp hạng tuyến "đông khách" có thể tính cả chuyến hủy | Đếm cùng điều kiện với cước, hoặc đổi nhãn "Tất cả chuyến (mọi trạng thái)" |
| D6 | Minor | Xác nhận | Mã | `JourneysTab.tsx:15-16,203-207`; `TapEventsTab.tsx:14-15,69` | `SPECS.md:194` Q24 (xuất CSV) | CSV tối đa 20 trang × 100 = 2.000 dòng, cắt lặng lẽ; với kỳ 90 ngày có thể thiếu dòng mà người dùng tin là đủ | Báo "chỉ xuất 2.000 dòng đầu" hoặc tăng trần có thông báo |
| D7 | Minor | Xác nhận | Mã | `StaffAnalyticsServiceImpl.java:100,134` (`safePage * safeSize`); `StaffAnalyticsJdbcRepository.java:226` | `.claude/rules/unipass-backend.md` (lỗi 400, không 500) | `page` rất lớn làm tràn `int`, offset âm, SQL lỗi, trả 500. `routeIds` không giới hạn số phần tử (số tham số). `status` hoặc `type` sai bị bỏ qua và trả tất cả thay vì 400 (ví dụ `status=FOO`) | Chặn `page`, số `routeIds`; trả `INVALID_KEY` cho giá trị lạ |
| D8 | Minor | Xác nhận | Mã (test) | `StaffAnalyticsServiceImplTest.java:145-150`; `TEST.md:121-163` | `PLAN.md:76` | Phạm vi trên `journeys/{rideId}` chỉ được test với repository giả (mock), không kiểm câu SQL `rideById` có điều kiện `r.ModeId = ?` (`StaffAnalyticsJdbcRepository.java:259-267`). Chưa có ca cho: cắt 90 ngày, cảnh báo gian lận ẩn theo phạm vi, `routeIds` trong `rideWhere`/`tapWhere`, `/exceptions`, `stopId` của quẹt | Thêm ca scenario: chuyến metro gọi bằng nhân viên bus trả 404; `routeIds` hai tuyến; kỳ 120 ngày |
| D9 | Minor | Xác nhận | Tài liệu | `docs/overview/chuong-1-co-so/tuan-anh/uni-89-...md:35`; `chuong-2.../uni-89-...md:40-46`; `chuong-3.../uni-89-...md:44-49` | `SPECS.md:193` | Chương 1 nói "nhân viên FMC thấy toàn mạng" mà không nêu mọi tổ chức khác cũng thấy (R4). Chương 2 liệt kê "cảnh báo gian lận" và "Quẹt bị từ chối" như đã có, không nêu cảnh báo chỉ hiện ở toàn mạng (D4) và từ chối chưa có dòng thật (D1). Mục 3.5 không nhắc dashboard và còn ghi "chờ `approve 4`" | Sửa sau khi R4, R5 có Answer |
| D10 | Nit | Xác nhận | Mã | `OverviewTab.tsx:138` | `SPECS.md:180` | Gợi ý "Dùng để bố trí nhân sự và thiết bị" cho bản đồ nhiệt: số là tổng theo thứ trong kỳ, không phải trung bình; thứ xuất hiện nhiều lần hơn trong kỳ trông đông hơn. Đủ cho demo nếu ghi "tổng trong kỳ" | Đổi chữ: "tổng lượt quẹt trong kỳ" |
| D11 | Nit | Xác nhận | Mã | `frontend/src/features/dashboard/lib/csv.ts:2-5` | RFC 4180 | Ô bắt đầu bằng `=`, `+`, `-`, `@` (tên ga, lý do từ chối) mở trong Excel có thể thành công thức. Dữ liệu do hệ thống tạo nên rủi ro thấp | Thêm ký tự `'` đầu ô |
| D12 | Nit | Xác nhận | Mã | `StaffDashboardScreen.tsx:29,91-92` | Q23 | Phạm vi ban đầu đoán từ email qua `resolveGateNetwork` trước khi server trả; kết quả cuối vẫn do server quyết định (`data.modeFilterAllowed`), nên chỉ có thể nhấp nháy bộ lọc | Chờ server trả phạm vi rồi mới vẽ bộ lọc phương tiện |

## 5. Đã kiểm và đạt

- Chống chèn SQL: mọi giá trị người dùng đi qua tham số `?` (`rideWhere` dòng 42-59, `tapWhere` 62-83); chỉ có hai đoạn nối chuỗi từ giá trị ngoài là `placeholders(n)` (n là số phần tử danh sách) và `tapExtraSql` (`:288-297`), đoạn sau chỉ nối khi `type` bằng đúng `"IN"` hoặc `"OUT"`; `statusSql` chọn bằng `switch` trên hằng. `VIETNAM` là hằng.
- Thứ tự tham số: `totals` (`:104`) hai dấu `?` của `FILTER` trước, rồi các tham số `where`, khớp thứ tự SQL; `topStops` (`:144`) `where`, `tapType`, `limit`; `rides` (`:237-244`) `where`, ngưỡng quá hạn, `limit`, `offset`; `countRides` khớp; `rideById` (`:259-266`) `rideId` rồi `modeId`; `fraudAlerts` `from`, `to`, `limit`. Không lệch.
- Phạm vi: mọi endpoint đều gọi `scope(...)`; `journeys/{rideId}` truyền `lockedModeId` vào SQL và trả 404 `RIDE_NOT_FOUND` cho chuyến ngoài phạm vi (không lộ sự tồn tại). Phương tiện của nhân viên đơn vị luôn thắng yêu cầu (`:184`). Cảnh báo gian lận chỉ khi `lockedModeId == null` và không có bộ lọc tuyến, ga, phương tiện (`:159`).
- Che mã: `UP-••••` cộng 4 ký tự cuối (`:251-257`); danh sách quẹt và ngoại lệ không mang mã hành khách; cảnh báo gian lận chỉ trả loại và mức, không trả `PassengerId`.
- Giờ Việt Nam: "hôm nay" theo `clock.withZone(HANOI)` (`:174`), ngày tương lai bị cắt về hôm nay, bản đồ nhiệt và biểu đồ giờ dùng `at time zone 'Asia/Ho_Chi_Minh'`.
- Tiền: `FareAmountVnd` cộng bằng `sum`, kiểu `long`, không chia, không làm tròn; tỷ lệ hoàn tất và chênh lệch chỉ là đếm chuyến, hiển thị ở frontend, không phải tiền (`dashboardFilter.ts:58-61`). Mapper: các `record` dựng trực tiếp từ hàng JDBC, không có thực thể JPA nên không cần MapStruct.
- `GET /dashboard/tap-stats` cũ không bị sửa (`StaffDashboardController.java`).

## 6. Đề xuất bổ sung (không phải lỗi)

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| E1 | Thẻ, bảng ghi "Quẹt bị từ chối" khi chưa ghi sự kiện từ chối | `SPECS.md:171` | Nếu chọn R5 (b), ghi "designed, not built" ở chương 2 và gỡ thẻ | S | Có |
| E2 | Màn không cho biết số dòng đang xem so với tổng (Cần kiểm tra, CSV) | Q24 | Hiện "Đang hiện 100 trong N" và "CSV tối đa 2.000 dòng" | S | Có |
| E3 | Mã hành khách che 4 ký tự hex có thể trùng giữa hai người | Q23 | Giữ nguyên cho demo; ghi giới hạn vào overview | S | Có |
| E4 | `GET /dashboard/tap-stats` cũ không còn nơi gọi ở giao diện | `PLAN.md:81` | Ghi vào overview là còn giữ để tương thích, quyết định gỡ sau | S | Có |

## 7. Bảng đối chiếu

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt | Phân tầng đúng, `ApiResponse`, `AppException(RIDE_NOT_FOUND)`, annotation tiếng Anh, i18n có `fallback` |
| Logic khớp spec | Không đạt một phần | D1 và G1 (Major), D2 chờ R4, R5 |
| Ca trong TEST.md | Có ca chưa có kết quả; T90, T99 đạt trên dữ liệu chèn tay | T52, T69 `Chưa test`; D1, D8 |
| Unit test | Theo `TEST.md:158-164`, không chạy lại ở vòng này | 14 lỗi frontend và `UNI-100 T6` là lỗi có sẵn, không báo lại |
| Số liệu khóa | Không bị sửa | 8,595; 18,625; 5,700; 9,750; 42,670 = tổng các số khóa (`TEST.md:98`) |

Chưa thể `KHỚP SPEC` cho tới khi: người dùng trả lời R4 và R5; D1 và G1 được xử lý; D2 được chốt theo R4; T52, T69 có kết quả xem tay.

## Cập nhật tài liệu

| Hạng mục | File đã sửa hoặc lý do không sửa |
|---|---|
| Mục Review, trạng thái từng phát hiện (D1 đến D12, G1, F4, R4, R5, T52, T69) | `SPECS.md` mục 3 (Đã sửa, Mở, Chấp nhận rủi ro) |
| G1 | `TEST.md` thêm T86 (Result "Chưa xác nhận chạy", vì chưa thấy kết quả chạy lại ca này); chương 2 mục 2.4 nêu số thiết bị gắn QR, chiều, thiết bị |
| D1, R5 | Không cần sửa: PLAN, TEST, ba trang overview đã nêu `tblTapAttempt`, V42, T110–T114; không còn câu nói quẹt từ chối chưa làm hay thẻ bằng 0 |
| D2, R4 | Không cần sửa: chương 1 và 2 đã ghi FMC và nhà vận hành xem cả hai, tổ chức khác thấy toàn mạng là rủi ro |
| D3 đến D8 | Mã đã sửa và overview đã nêu giới hạn (90 ngày, 100 mục, cảnh báo gian lận chỉ toàn mạng); chương 2 thêm "màn chưa báo khi CSV bị cắt" cho D6 |
| D9 | Chương 3: mục 3.5 thêm dashboard và thẻ từ chối, kết đoạn nêu các mục còn mở |
| `docs/api/` | Không sửa. Đã kiểm: có `spending-summary` (`thu.md`), `/dashboard/overview`, `/journeys`, `/journeys/{rideId}`, `/tap-events`, `/exceptions`, `heldAmountVnd` và `routeId` trên `GET /rides/mine` (`do.md`) |
| `docs/database/` | Không sửa (phiên chính đã cập nhật 07 §4.2b, nhật ký, 00) |
| PLAN.md | Không sửa: đã có V42, `TapAttemptRecorder`, dashboard |
| Giá trị kỳ vọng, số khóa | Không đổi |

Còn mở, chưa xử lý ở tài liệu: D6 (ghi chú CSV trên màn), D10 (chữ bản đồ nhiệt), D11 (CSV công thức), D12, F4 (giới hạn ngày chi tiêu), T52, T69.

Câu hỏi cho người:

| # | Câu hỏi | Căn cứ |
|---|---|---|
| Q-doc1 | T86 (G1) đã có chạy lại chưa? Dòng `Unit-test run` của TEST.md không có lần chạy `GateTapPanel.test.tsx` sau sửa; cần kết quả để ghi Đạt | `GateTapPanel.test.tsx:222` |
| Q-doc2 | Tab Giao dịch quẹt gộp hai nguồn `EVENT` và `ATTEMPT`: overview nêu "kết quả" chung; đã đủ, hay cần mô tả cột `source`? SPECS 4.13 có nêu, overview chưa | SPECS 4.13 |
