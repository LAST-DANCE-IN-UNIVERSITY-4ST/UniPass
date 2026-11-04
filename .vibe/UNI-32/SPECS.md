# Spec: UNI-32 — Hồ sơ thẻ cứng, SalesQuery, chia DTi, chia theo tháng, job phân bổ (hợp T10–T14)

Status: `APPROVED` (approve 1 ngày 02/11/2026; Q1 đến Q5 theo đề xuất)

Người dùng hợp 5 subtask Jira (T10, T11, T12, T13, T14) thành một task để tăng tốc trước demo. Giữ nguyên mã T của ticket gốc trong các trích dẫn dưới đây để còn tra lại khi cần, nhưng đánh số lại theo nhóm nghiệp vụ: **A** = T10 (hồ sơ thẻ cứng), **B** = T11 + `SalesQuery` nội bộ, **C** = T12 (chia DTi), **D** = T13 (chia theo tháng), **E** = T14 (job phân bổ + giao diện `PassAllocation`).

Database: `docs/database/06-ticket-sales.md` §4.6 (thẻ cứng), `docs/database/08-revenue-clearing.md` §1, §4.3, §4.4 (công thức DTi, cửa sổ tháng, làm tròn phần dư), `docs/database/00-danh-gia-va-pham-vi.md` (P0, UP-CLR-03 đến 11, Q5, Q11, Q14, Q81, Q91).
SRS: `docs/specs/tuan-anh/srs-06-ban-ve.md` UP-SALE-06, 07, 08; `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-03 đến 05, 09 đến 11 (đọc đầu `srs-08`: "Tuấn Anh: phân bổ DTi, `UP-CLR-03..05` và `UP-CLR-09..11`, bảng `tblPassAllocation`, `tblPassAllocationLine`" — xác nhận các bảng và yêu cầu này thuộc Tuấn Anh dù nằm trong domain 08 chung với Kiên, chia đôi từ 26/10/2026).
Giao diện: `docs/specs/architecture/03-giao-dien-module.md` dòng 35 (`SalesQuery`, cung cấp **và** dùng đều là Tuấn Anh — nội bộ module Thu), dòng 36 (`PassAllocation`, cung cấp Tuấn Anh, dùng Kiên), dòng 39 (`RideQuery`, cung cấp Bảo, dùng Tuấn Anh cho phân bổ DTi — **chưa có mã nào ở cả hai phía**, xem Q2).
P0: `tblPhysicalCardRequest` (06, V08), `tblPassAllocation`, `tblPassAllocationLine` (08, V11) đều có trong P0 (`00-danh-gia-va-pham-vi.md` §3 dòng 15, 45, 47). Không thêm bảng, không thêm cột — toàn bộ migration cần đã có từ V08/V11.

Mã hiện có: không có entity/repository/service nào cho `tblPhysicalCardRequest`, `tblPassAllocation`, `tblPassAllocationLine`, `SalesQuery`, `RideQuery` — toàn bộ là mã mới (`SESSION.md` đã kiểm bằng `grep`). Tài liệu `00-danh-gia-va-pham-vi.md:114` tả một "bản tạm" của Kiên cho `PassAllocation` và một seeder demo tạm — không có trong mã, nên không cần giữ hay thay thế gì, task này viết thẳng bản thật.

## 1. Behavior

### A — Hồ sơ xin thẻ cứng (T10, UP-SALE-06, 07)

A1. **Nhận hồ sơ qua web.** API nhận CCCD (băm, không lưu số thật — `IdNumberHash bytea`, giống `06 §4.6`), số điện thoại, ba ảnh (mặt trước/sau CCCD, chân dung), đối tượng (`STANDARD`/`PRIORITY`/`FREE`), địa chỉ (tùy cách nhận), và tùy chọn `TicketOrderId` của một đơn đã mua qua `TicketOrderService` (UNI-30) — cột này `NULL` được, "đơn mua vé kèm đăng ký" (06 §4.6 dòng `TicketOrderId`). Trạng thái ban đầu `SUBMITTED` (V08 `CK_tblPhysicalCardRequest_Status`).

A2. **Hai cách nhận, một bắt buộc địa chỉ.** `DeliveryMethod` là `COURIER` (giao tận nơi, bắt buộc `DeliveryAddress`) hoặc `PICKUP_KIM_MA` (nhận tại 1 Kim Mã, không cần địa chỉ). Ràng buộc này **đã có ở CSDL** (`CK_tblPhysicalCardRequest_Address`, V08 dòng 222-224: `DeliveryMethod <> 'COURIER' or DeliveryAddress is not null`); task này kiểm lại ở tầng nhận yêu cầu để trả lỗi 400 rõ nghĩa, không chỉ dựa vào constraint violation 500.

A3. **Ảnh chỉ lưu khóa, không lưu byte trong CSDL.** `PhotoFrontKey`/`PhotoBackKey`/`PortraitKey` là `varchar(300)` (06 §4.6 dòng 202-204) — giống mẫu `tblStatementEvidence.StorageKey` (08 §4.14: "tệp thật không lưu trong CSDL, bảng chỉ giữ khóa lưu trữ"). Nơi lưu byte ảnh thật: **Q1 (A4, CRITICAL)**.

A4. **Trạng thái từ nộp đến kích hoạt.** `SUBMITTED` → `APPROVED`/`REJECTED` → (nếu duyệt) `PRODUCING` → `SHIPPED` (chỉ `COURIER`) hoặc `READY_PICKUP` (chỉ `PICKUP_KIM_MA`) → `ACTIVATED`. Việc duyệt hồ sơ (ai duyệt, dựa trên gì) không nằm trong "Xong khi" của ticket — xem Q3.

A5. **Đối tượng không tự xác nhận quyền lợi.** `PassengerEntitlementId` (06 §4.6: "Nếu ưu tiên/miễn phí đã duyệt") để `NULL` khi hồ sơ không gắn với một bản ghi `tblPassengerEntitlement` đã duyệt sẵn — không tự suy ra quyền lợi từ `RequestedClass` do hành khách khai, giống cách UNI-30 để trống cột tương tự khi chưa nối module Đo.

### B — `SalesQuery` nội bộ, vé thời gian cần phân bổ (T11, UP-SALE-08, Q11)

B1. **Tiền mặt thu hộ đã bị bỏ khỏi P0 (Q11, trả lời 30/10/2026).** `docs/database/00-danh-gia-va-pham-vi.md:186`: "Bỏ không làm dòng tiền mặt... `Kiên không gọi SalesQuery lấy tiền mặt`." `UP-SALE-08` (srs-06, P0 lúc viết SRS) bị ghi đè bởi quyết định sau này của chính domain 08 — giống cách UNI-30 đã xử lý `UP-SALE-04` (vé lượt). Task này **không làm** phần `CashCollectedVnd`/tổ chức thu hộ của T11.

B2. **`SalesQuery` chỉ còn phần vé thời gian, dùng nội bộ.** `03-giao-dien-module.md` dòng 35 ghi bên dùng là **Tuấn Anh (phân bổ DTi)**, không phải Kiên — đây là ranh giới giữa hai gói tính năng trong cùng module (bán vé / phân bổ), không phải giao diện liên người. Trả về, cho mỗi vé thời gian đã kích hoạt: `PassengerTicketId`, `PricePaidVnd`, `ActivatedAt`, `ValidTo`, `ValidityDays` của sản phẩm — đúng danh sách trường ghi ở dòng 35.

B3. **Chỉ vé đã kích hoạt mới cần phân bổ.** Vé còn `ISSUED` chưa có `ActivatedAt`/`ValidTo`, không có gì để chia (UNI-31 §1.1). `SalesQuery` chỉ trả vé `ACTIVE` hoặc đã qua các trạng thái sau kích hoạt (không trả `ISSUED`, `CANCELLED`, `REFUNDED`).

### C — Hàm chia DTi thuần số nguyên (T12, UP-CLR-03, 04, 05)

C1. **Trọng số nguyên milli-VND.** `WeightMilli_i = a_i × BaseFareVnd_mode × 1000 + DistanceM_i × PerKmVnd_mode` cho mỗi tuyến `i` (08 §1, §4.4). `BaseFareVnd`/`PerKmVnd` theo phương thức của tuyến lấy từ `FareService.getFareWeightRate` đã có (UNI-24) — không tính lại công thức cước ở đây, chỉ nhân cộng số nguyên.

C2. **Chia phần nguyên, bù phần dư lớn nhất.** `Allocated_i = floor(Price × Weight_i / SumWeight)`, cộng 1đ cho các dòng có phần thập phân lớn nhất của `Price × Weight_i / SumWeight`, bằng nhau thì theo `RouteId` tăng dần (08 §4.4 "Làm tròn phần dư lớn nhất", bốn bước). Tổng các dòng luôn bằng `Price` (ràng buộc ứng dụng, 08 §4.4).

C3. **Hai số đã chốt, không tính lại.** 300.000đ, trọng số 651.200 và 250.800 → 216.585 + 83.415 (số đã khóa, CLAUDE.md). 500.000đ, buýt 20 lượt/50.000 m, metro 10 lượt/40.000 m → `WeightMilli` buýt 82.500.000, metro 114.000.000 (đã tự tính lại bằng công thức C1 ở `SESSION.md`, khớp) → 209.924 + 290.076 (`srs-08` UP-CLR-04, dòng 145, Q17).

C4. **Không có chuyến nào (`SumWeight = 0`).** Không chia được theo tỷ lệ tuyến — `AllocationBucket = UNALLOCATED_POOL` ở mức `tblPassAllocation` (xem E4), hàm chia DTi của mục này không tự quyết định nhánh đó, chỉ nhận đầu vào `SumWeight > 0`.

### D — Chia giá vé theo tháng (T13, UP-CLR-09, dùng chung luật phần dư với C)

D1. **Một cửa sổ cho mỗi tháng dương lịch vé chạm tới.** Ngày hiệu lực thứ `k` là `ActivatedAt + (k − 1)` ngày, `k = 1..ValidityDays` (08 §4.3, Q14 trả lời 17/10/2026). Vé nằm trong nhiều tháng thì có nhiều cửa sổ, mỗi cửa sổ có `WindowStart`/`WindowEnd` là phần giao giữa khoảng hiệu lực và một tháng dương lịch.

D2. **Phần giá theo số ngày, cùng luật phần dư lớn nhất với C2.** `Phần giá tháng m = PricePaid × (số ngày hiệu lực rơi vào tháng m) / ValidityDays`, làm tròn xuống rồi bù phần dư lớn nhất, bằng nhau thì theo `WindowStart` (khác C2 dùng `RouteId` khi bằng nhau — hai khóa phụ khác nhau cho hai bài toán khác nhau, đều trích đúng nguồn). Tổng các phần giá của mọi cửa sổ của một vé bằng `PricePaid`.

D3. **Số đã chốt, không tính lại.** Vé tháng 500.000đ kích hoạt 15/10, 30 ngày hiệu lực: tháng 10 có 17 ngày (15 đến 31), tháng 11 có 13 ngày (1 đến 13, vì ngày thứ 30 là 13/11) → 283.333,33 và 216.666,67 → bù 1đ cho tháng 11 (phần dư 0,67 > 0,33) → **283.333 + 216.667 = 500.000** (08 §4.3 mục 3, `srs-08` UP-CLR-09 dòng 148 — khớp đúng, đã tự tính lại ở `SESSION.md`).

### E — Job phân bổ và giao diện `PassAllocation` (T14, UP-CLR-05, 10, 11)

E1. **`RideQuery` của Bảo chưa có mã — tự định nghĩa interface, theo đúng mẫu `NetworkQuery` (UNI-27).** Không có entity `Ride`, không có interface `RideQuery` ở cả hai phía, dù bảng `tblRide` đã có từ V10 (`07-afc-events-rides.md`). Thu không được đọc trực tiếp `tblRide` (quy tắc tầng, `unipass-spring-boot`: "Another feature is reached only through its service interface"). Đề xuất — xem Q2.

E2. **Chỉ chuyến vé thời gian khớp đúng vé, trong cửa sổ.** Với mỗi cửa sổ, chỉ lấy chuyến có `BusinessDate` trong `[WindowStart, WindowEnd]` và dùng đúng vé đang xét (không lấy chuyến của vé lượt hay vé khác của cùng tài khoản). Câu "vé metro không đưa chuyến buýt vào mẫu số" của ticket không áp dụng được cho P0: cả ba sản phẩm bán ra đều `MULTIMODAL`, không có sản phẩm `METRO`-riêng nào được seed (`V18__fare_catalog_seed.sql`) — không có mã nào cần viết cho câu này, không phải một nhánh bỏ sót.

E3. **Ghi `tblPassAllocation` và `tblPassAllocationLine`, kiểm hai tổng.** Một dòng `tblPassAllocation` cho mỗi (vé, cửa sổ); nhiều dòng `tblPassAllocationLine` cho mỗi tuyến có chuyến trong cửa sổ đó. `SUM(AllocatedAmountVnd) = PassAllocation.PricePaidVnd`, `SUM(WeightMilli) = PassAllocation.TotalWeightMilli` (08 §4.4, ràng buộc ứng dụng). Không ghi trùng cửa sổ đã có: `UX (PassengerTicketId, WindowStart, WindowEnd) WHERE Status <> 'VOID'` đã có ở CSDL (V11 dòng 93-95) — job bỏ qua, không lỗi, khi cửa sổ đã có dòng.

E4. **Không có chuyến nào trong cửa sổ.** `TotalWeightMilli = 0` → `AllocationBucket = 'UNALLOCATED_POOL'`, không sinh dòng `tblPassAllocationLine` nào (UP-CLR-11, 08 §4.3 mục 4). Không ghi vào `tblUnallocatedRevenuePool` — bảng đó không thuộc P0 (`00-danh-gia-va-pham-vi.md` §3, không có trong danh sách bảng "Bù trừ"; xem `SESSION.md`).

E5. **Giao diện `PassAllocation` cho Kiên, hai hàm (Q81, trả lời 30/10/2026).** (1) Đọc: phân bổ có `WindowEnd` trong kỳ Kiên đang xét và `Status <> INCLUDED_IN_SETTLEMENT`, hoặc đã `INCLUDED_IN_SETTLEMENT` bởi đúng kỳ đó (tính lại cùng kỳ). (2) Đánh dấu: ghi `Status = INCLUDED_IN_SETTLEMENT`, `SettlementRunId` cho các phân bổ kỳ đã nhận. Tuấn Anh (bảng của mình) viết cả hai hàm thật — không có "bản tạm" nào của Kiên tồn tại trong mã để nhận lại (`SESSION.md`).

E6. **Job chạy bằng gì.** "Hệ thống tự động tính bảng này khi vé hết hạn hoặc hết cửa sổ sử dụng" (08 §4.3, mục đích) không nói cơ chế gọi. Không có `@Scheduled` nào trong mã hiện tại — Q3.

## 2. Out of scope

- Phê duyệt hồ sơ thẻ (ai duyệt `APPROVED`/`REJECTED`, cần MFA hay không): không có trong "Xong khi" của T10, không SRS nào nói rõ bước duyệt. Task này dựng đủ trạng thái và chuyển trạng thái cơ bản (nộp → sản xuất → giao/nhận → kích hoạt); có để một hàm chuyển trạng thái tối thiểu hay chỉ dựng cột là Q3.
- Sản xuất thẻ vật lý thật, giao hàng thật (3–5 ngày làm việc): "designed, not built" — chỉ lưu `Status` và mốc thời gian.
- Tiền mặt thu hộ (`CashCollectedVnd`, `CASH_OFFSET`) của T11: bỏ theo Q11.
- `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine` (vé miễn phí): không nằm trong 5 subtask này, không thuộc P0 của task này.
- `tblSettlementRun`/`tblSettlementLine`/`tblOperatorStatement`/duyệt 2 cấp: thuộc phần của Kiên, `PassAllocation` chỉ là giao diện đọc/đánh dấu cho Kiên gọi, không tự tạo kỳ.
- Nối `RideQuery` thật của Bảo: dùng bản giả (`NotConnectedRideQuery` mặc định production, `FakeRideQuery` cho test) đến khi Bảo xong, đúng như ticket T14 yêu cầu.
- `tblUnallocatedRevenuePool`: không thuộc P0 (xem E4).

## 3. Data

| Bảng | Đọc/Ghi | Ghi chú |
|---|---|---|
| `tblPhysicalCardRequest` | Thêm, cập nhật `Status` | V08, đã có đủ cột và ràng buộc |
| `tblPassengerTicket` | Đọc (qua `SalesQuery`, nội bộ cùng module) | Không cần qua giao diện liên module vì cùng người sở hữu |
| `tblTicketProduct` | Đọc (`ValidityDays`) | Đã dùng ở UNI-31 |
| `tblPassAllocation`, `tblPassAllocationLine` | Thêm | V11, không migration mới |
| `tblFareRule` (qua `FareService.getFareWeightRate`) | Đọc | Đã có từ UNI-24 |
| `tblRide`, `tblRoute`, `tblOrganization` (của Bảo) | Đọc, chỉ qua `RideQuery` (bản giả đến khi Bảo nối) | Không đọc trực tiếp entity/repository của Bảo |
| `tblSystemLog` | Thêm | Qua `SystemLogService` |

Không có migration mới.

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `grep -rn "A4" docs/ .vibe/` (không có); `06-ticket-sales.md:202-204` (`PhotoFrontKey` chỉ là khóa varchar(300)); `08-revenue-clearing.md §4.14` (`tblStatementEvidence.StorageKey`, mẫu "tệp thật không lưu CSDL"); dự án không có thư viện cloud storage nào đã duyệt (không S3, không MinIO trong `pom.xml`) | **CRITICAL (A4, chặn T10 theo đúng ticket).** Byte ảnh thật (CCCD hai mặt, chân dung) lưu ở đâu? Repo không có tài liệu nào trả lời (giống "A3" của UNI-30). Đề xuất: lưu vào đĩa cục bộ của server, dưới một thư mục đọc từ biến môi trường (`UPLOAD_DIR` trong `.env`, không hard-code đường dẫn), tên tệp là UUID ngẫu nhiên; cột `PhotoFrontKey`/`PhotoBackKey`/`PortraitKey` lưu đường dẫn tương đối đó. Không cần thư viện mới (Spring MVC có sẵn `multipart/form-data`). Đủ cho demo, không phải giải pháp sản xuất thật (đã nói "designed, not built" cho hạ tầng lưu trữ thật nếu cần). Đồng ý, hay có cách khác (ví dụ chưa nhận ảnh thật, chỉ nhận một chuỗi giả cho demo)? | Theo đề xuất: đĩa cục bộ, thư mục đọc từ `UPLOAD_DIR` trong `.env` (02/11/2026) |
| Q2 | `service/NetworkQuery.java`, `service/impl/NotConnectedNetworkQuery.java`, `server/src/test/java/vn/unipass/wallet/FakeNetworkQuery.java` (mẫu interface "chưa nối" đã dùng ở UNI-27); `03-giao-dien-module.md` dòng 39 (`RideQuery`, Bảo cung cấp, Tuấn Anh dùng cho phân bổ DTi) | **CRITICAL (chữ ký giao diện mới, Bảo sẽ phải viết mã khớp đúng khi nối thật).** Đề xuất interface `vn.unipass.service.RideQuery` với một hàm: `List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd)`, mỗi `RouteUsage` gồm `routeId`, `organizationId`, `transportMode`, `boardingsCount` (aᵢ), `totalDistanceM` (bᵢ) — đúng các cột `tblPassAllocationLine` cần (08 §4.4), chỉ chuyến `TIME_PASS` khớp đúng vé này, `BusinessDate` trong cửa sổ. Giá cước (`BaseFareVnd`/`PerKmVnd`) lấy riêng qua `FareService.getFareWeightRate` đã có (UNI-24), không nằm trong `RideQuery`. Production mặc định `NotConnectedRideQuery` ném lỗi (như `NotConnectedNetworkQuery`); test dùng `FakeRideQuery`. Ghi chữ ký này vào `03-giao-dien-module.md` dòng `RideQuery` để báo Bảo trước (quy tắc liên module). Đồng ý, hay chữ ký khác? | Theo đề xuất (02/11/2026) |
| Q3 | `08-revenue-clearing.md:165` (không nói cơ chế gọi); không có `@Scheduled` nào trong mã; T10 ticket không nói ai duyệt hồ sơ thẻ | **Major (hai việc nhỏ, không phải tiền hay quyền quan trọng).** (1) Job phân bổ (E): viết một hàm service gọi được trực tiếp (ví dụ `PassAllocationService.allocateDueWindows(LocalDate asOf)`), không viết `@Scheduled` tự động (chưa rõ chạy giờ nào, múi giờ nào) — demo và Kiên gọi tay hoặc qua test. Đồng ý? (2) Hồ sơ thẻ (A4): có cần một hàm chuyển trạng thái `SUBMITTED → APPROVED/REJECTED → ... → ACTIVATED` trong task này, hay chỉ cần API tạo hồ sơ ở `SUBMITTED` và lưu đủ cột (chuyển trạng thái để task khác làm sau, vì "Xong khi" của T10 chỉ nói về nhận hồ sơ và từ chối thiếu địa chỉ, không nói về duyệt)? Đề xuất: chỉ làm API tạo hồ sơ (`SUBMITTED`), không làm luồng duyệt/chuyển trạng thái tiếp — matching đúng "Xong khi" đã ghi. | Theo đề xuất: (1) lệnh gọi tay, không `@Scheduled`; (2) chỉ API tạo hồ sơ (02/11/2026) |
| Q4 | `06-ticket-sales.md §4.6` (`PassengerId uuid NULL` — hồ sơ có thể chưa gắn `PassengerId`, "điền sau khi đối soát CCCD"); không rõ ai gọi API này (người dùng đăng nhập hay ẩn danh — T10 nói "không cần app") | **Major (quyền gọi API).** Hồ sơ thẻ cứng dành cho người **không dùng app** (00 §3: "Đăng ký thẻ cứng không cần app... Không có hồ sơ"). API này có cần đăng nhập không, hay là endpoint công khai (không `@PreAuthorize`, giống việc nộp hồ sơ công khai trên web)? Đề xuất: công khai, không cần đăng nhập, giống hồ sơ đăng ký ban đầu (trước khi có tài khoản); `PassengerId` để trống lúc nộp. Đồng ý? | Theo đề xuất: công khai, không đăng nhập (02/11/2026) |
| Q5 | `08-revenue-clearing.md §4.3` dòng 165 ("Hệ thống tự động tính... sau đó dữ liệu được đưa vào một kỳ"); E5 cần Kiên gọi — nhưng mã của Kiên (kỳ bù trừ, `SettlementRunService`) cũng chưa có (`SESSION.md`: không có `*Settlement*Service*` nào) | **Major (phạm vi kiểm chứng).** Vì phía Kiên (tạo kỳ, gọi hàm đánh dấu) cũng chưa có mã, "Xong khi" của T14 ("mở `PassAllocation` cho Kiên đọc") sẽ được chứng minh bằng test gọi trực tiếp hai hàm của `PassAllocation` (giống cách UNI-27/UNI-31 test `RideWalletService`/`TicketLifecycle` trực tiếp), không phải bằng việc Kiên thực sự gọi. Đồng ý cách chứng minh này, hay cần dựng thêm một bản giả phía "kỳ" để mô phỏng đầy đủ hơn? | Theo đề xuất (02/11/2026) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có thư viện mới; `multipart/form-data` của Spring MVC cho Q1, dùng `FareService` đã có cho giá cước) | | | | |

## 6. Đối chiếu spec

Skill: `unipass-review`.

Kết luận: `KHỚP SPEC` (bước 4, 02/11/2026: T1 đến T17 và U1 đến U11 đạt; cả bộ 574/574, 0 lỗi; `scripts/unipass.sh docs` export=ok, check=ok). `auto-review` vòng 1 ban đầu `KHÔNG KHỚP` (một Blocker Nghi ngờ F1, hai Major xác nhận F2/F3, hai Minor F4/F5, hai câu hỏi CRITICAL R1/R2) — đã sửa cả năm phát hiện và trả lời cả hai câu hỏi theo đề xuất, xem mục "Sửa theo review" dưới

| Spec | Mã | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| A1, A4 | `PhysicalCardRequestServiceImpl.submit`, `PhysicalCardRequest`, `PhysicalCardRequestStatus` | T1, T3 | Có mã | Khớp |
| A2, Q3(2) | `CK_tblPhysicalCardRequest_Address` (DB) + `SubmitPhysicalCardRequestRequest.isAddressPresentWhenCourier` (`@AssertTrue`, trả `ErrorCode.DELIVERY_ADDRESS_REQUIRED`) | T1, T2, T3 | Có mã | Khớp |
| A3, Q1 | `LocalPhotoStorageService`, `PhysicalCardProperties` | T4 | Có mã | Khớp |
| A1 (hash CCCD) | `IdNumberHasher` | T5 | Có mã | Khớp |
| A5 | `PhysicalCardRequestServiceImpl.submit` (không gán `PassengerEntitlementId`) | — (đọc mã) | Có mã | Khớp |
| Q4 (không đăng nhập) | `PhysicalCardRequestController` (`@SecurityRequirements`, không `@PreAuthorize`), `SecurityConfig.PUBLIC_API_RESOURCES` | — (đọc mã) | Có mã | Khớp |
| B1, B2, B3 | `SalesQueryServiceImpl.timePassesActivatedBy`, `TimePassForAllocation` | T6 | Có mã | Khớp |
| C1, C2, C3 | `DtiAllocationCalculator.weightMilli`, `splitByWeight` | T7, T8, U1-U5 | Có mã | Khớp |
| D1, D2, D3 | `DtiAllocationCalculator.monthlyWindows`, `splitByDays` | T9, U6-U9 | Có mã | Khớp |
| E1, E3 | `PassAllocationServiceImpl.allocateWindow` | T9, T11 | Có mã | Khớp |
| E2 | `RideQuery.ridesOfTicketInWindow`, `NotConnectedRideQuery` | T9, T10 | Có mã | Khớp |
| E4, UP-CLR-11 | `PassAllocationServiceImpl.allocateWindow` (nhánh `totalWeight == 0`) | T10 | Có mã | Khớp |
| E3 (không trùng cửa sổ) | `PassAllocationRepository.existsBy...StatusNot` | T12 | Có mã | Khớp |
| E5, Q81, Q5 | `PassAllocationServiceImpl.findForPeriod`, `markIncludedInSettlement` | T13 | Có mã | Khớp |
| E6, Q3(1) | `PassAllocationService.allocateDueWindows` (gọi tay, không `@Scheduled`) | — (đọc mã) | Có mã | Khớp |
| F1 (chữ ký liên module) | `docs/specs/architecture/03-giao-dien-module.md` dòng `RideQuery`, `SalesQuery`, `PassAllocation` | — (đọc tài liệu) | Có mã | Khớp |
| Mapper (bắt buộc, UNI-62) | `PhysicalCardRequestMapper`, `PassAllocationMapper` | U10, U11 | Có mã | Khớp |
| Review F1/F2 (ảnh không ghi ra ngoài `UPLOAD_DIR`, chỉ nhận JPEG/PNG thật) | `LocalPhotoStorageService` (khóa = UUID + đuôi suy từ loại ảnh đã xác nhận bằng magic byte, không dùng tên tệp client) | T14 | Chưa có (phát hiện ở review) | Khớp |
| Review F3 (`SalesQuery` lọc `Status`) | `SalesQueryServiceImpl.timePassesActivatedBy`, `PassengerTicketRepository.findBy...StatusIn` | T6, T15 | Chưa có (phát hiện ở review) | Khớp |
| Review R1 (loại `VOID` khỏi `findForPeriod`) | `PassAllocationRepository.findForPeriod` | T16 | Chưa có (phát hiện ở review) | Khớp |
| Review R2 (`markIncludedInSettlement` không cướp phân bổ của kỳ khác) | `PassAllocationServiceImpl.markIncludedInSettlement` | T17 | Chưa có (phát hiện ở review) | Khớp |

| Hạng mục | Căn cứ | Bước 3 | Bước 4 |
|---|---|---|---|
| A. Trace spec | Mọi mục §1.A đến §1.E có mã; mọi nhánh (COURIER thiếu địa chỉ, không có chuyến, đã có cửa sổ, không có vé) khớp một câu spec | Đạt | Đạt, xem TEST.md |
| B. Nghiệp vụ đã chốt | Không tính lại số đã chốt (216.585+83.415, 209.924+290.076, 283.333+216.667); không tiền mặt (Q11); không `@Scheduled` (Q3(1)); không duyệt hồ sơ (Q3(2)) | Đạt | Đạt, xem TEST.md |
| C. Tiền | Số nguyên VND, `long`; chia bằng `Math.floorDiv` không dùng `float`/`double` | Đạt | Đạt, xem TEST.md |
| D. Kiến trúc | `controller` → `service`/`service.impl` → `repository`; quy tắc thuần (`DtiAllocationCalculator`) ở `service.calculator`, không Spring, không I/O; `PassAllocationServiceImpl` không đọc trực tiếp bảng của Bảo, chỉ qua `RideQuery` | Đạt | Đạt, xem TEST.md |
| E. Giao dịch và đồng thời | Mỗi hàm ghi trong một `@Transactional`; `allocateDueWindows` bỏ qua cửa sổ đã có qua `existsBy...` trước khi ghi (không cần khóa lạc quan vì không ai sửa cùng dòng đồng thời trong phạm vi task) | Đạt | Đạt, xem T12 |
| F. Bảo mật | `/physical-card-requests` công khai, không `@PreAuthorize` (Q4); không nhận tên tệp/loại tệp từ client cho đường ghi đĩa (sau review F1/F2); `PassAllocationService`/`SalesQuery`/`RideQuery` không controller, không người đăng nhập, giống `RideWalletService`/`TicketLifecycle` | Đạt | Đạt, xem T4/T14 |
| G. Dữ liệu | Không migration; hai cấu hình mới (`PhysicalCardProperties`) đọc từ `.env` (`node scripts/init-env.mjs` đã thêm, không in giá trị); ba mã lỗi mới (`DELIVERY_ADDRESS_REQUIRED`, `INVALID_PHOTO_FORMAT` thêm sau review) | Đạt | Đạt |
| H. Lỗi và log | `AppException`/`ErrorCode.{DELIVERY_ADDRESS_REQUIRED,INVALID_PHOTO_FORMAT}`; `@Slf4j` ở mọi hàm; `tblSystemLog` cho nộp hồ sơ, job phân bổ, đánh dấu kỳ (gồm cảnh báo khi bỏ qua một id ở review R2) | Đạt | Đạt |
| I. Test | `TEST.md` T1-T13, U1-U11; chưa chạy (bước 4) | Chưa chạy | Đạt hết, T1-T17 và U1-U11 "Đạt" (T14-T17 thêm sau review F1/F2/F3/R1/R2); cả bộ 574/574, 0 lỗi; `scripts/unipass.sh docs` export=ok, check=ok |

### Sửa theo review (round 1, `auto-review`)

`REVIEW.md` round 1 kết luận `KHÔNG KHỚP`: một Blocker mức Nghi ngờ, hai Major xác nhận, hai Minor, và hai câu hỏi CRITICAL. Đã tự sửa và hỏi:

- **F1** (Blocker, nghi path traversal): `LocalPhotoStorageService` từng lấy phần mở rộng từ tên tệp client gửi rồi nối vào đường ghi đĩa trên endpoint công khai không đăng nhập. Sửa: khóa lưu trữ luôn là `UUID.randomUUID()` + đuôi cố định suy từ loại ảnh server đã tự xác nhận (không bao giờ đọc tên tệp client) — về cấu trúc không còn khả năng ghi ra ngoài `UPLOAD_DIR`.
- **F2** (Major): thêm kiểm magic byte JPEG/PNG trước khi ghi, từ chối `400 INVALID_PHOTO_FORMAT` nếu sai (mã lỗi mới).
- **F3** (Major): `SalesQueryServiceImpl`/`PassengerTicketRepository` thêm lọc `Status` (chỉ `ACTIVE`/`EXHAUSTED`/`EXPIRED`), đúng câu B3 đã chốt.
- **F4** (Minor): đổi múi giờ `allocateDueWindows` từ `ZoneOffset.UTC` sang `LedgerBusinessDate.VIETNAM`, đúng quy ước toàn repo.
- **F5** (Minor): `findForPeriod` gộp truy vấn dòng phân bổ bằng `findByPassAllocationIdIn` một lần, bỏ N+1.
- **R1** (CRITICAL, người dùng chọn theo đề xuất 02/11/2026): `findForPeriod` loại trừ tường minh phân bổ `VOID`.
- **R2** (CRITICAL, người dùng chọn theo đề xuất 02/11/2026): `markIncludedInSettlement` bỏ qua (không ghi đè) một phân bổ đã `INCLUDED_IN_SETTLEMENT` dưới một kỳ khác, phần còn lại của lô vẫn được đánh dấu; ghi log cảnh báo cho id bị bỏ qua.

Thêm T14, T15, T16, T17 chứng minh năm sửa trên. Chạy lại: `PhysicalCardRequestScenarioTest` 6/6, `SalesQueryScenarioTest` 2/2, `PassAllocationScenarioTest` 6/6, cả bộ 574/574, 0 lỗi.

### Sửa theo review (round 2, `auto-review-round2`)

`REVIEW-2.md` cho điểm 2/3, không chặn `approve 4`, hai ghi chú đã sửa:

- **G1** (tài liệu API lệch mã): `PhysicalCardRequestController` thêm `ErrorCode.INVALID_PHOTO_FORMAT` (từ F2) nhưng `@ApiResponses` của mã 400 chỉ còn ghi `DELIVERY_ADDRESS_REQUIRED` — đã sửa câu mô tả, chạy lại `scripts/unipass.sh docs` (export=ok, check=ok, `docs/api/thu.md`/`openapi.json` đã có `INVALID_PHOTO_FORMAT`).
- **G2** (thiếu bằng chứng test cho A5): `PassengerEntitlementId` để `NULL` chỉ được xác nhận bằng đọc mã, không có assertion nào. Đã thêm vào assertion có sẵn của T1 (không cần ca mới).

Chạy lại: `PhysicalCardRequestScenarioTest` 6/6, cả bộ 574/574, 0 lỗi.

### Điểm đã theo dõi từ bước 3, xác nhận ở bước 4

- **D1** (fixture test) `AllocationScenarioSupport` tự chèn `tblRoute` và `tblSettlementRun` tối thiểu bằng SQL thô (không migration nào seed sẵn tuyến hay kỳ) — đã viết và chạy đạt, không phải lỗi mã sản xuất.
- **D2** `modeIdOf` (trong `PassAllocationServiceImpl`) phụ thuộc đúng hai dòng `tblTransportMode` đã seed (`BUS`, `METRO`) từ UNI-23 (V18) — đã chạy đạt qua T9/T11, không seed riêng cho task này.
