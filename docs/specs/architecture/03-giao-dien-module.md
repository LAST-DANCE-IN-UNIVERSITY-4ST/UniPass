# Giao diện giữa ba module

Ngày chốt phân công: 11/10/2026. Trạng thái `DRAFT`.

Ba module nằm trong cùng một chương trình Spring Boot ([02-cong-nghe-va-demo.md](02-cong-nghe-va-demo.md) §3). Module gọi nhau bằng hàm trong process, không gọi HTTP.

File này chỉ ghi **ai cung cấp, ai dùng, và dùng để làm gì**. Tên hàm, tham số và lỗi chốt ở `PLAN.md` của task Jira đầu tiên cần giao diện đó, rồi chép vào §2.1. Theo `AGENTS.md`, một giao diện chỉ liệt kê các lời gọi mà use case thật sự dùng.

## 1. Chuỗi bù trừ

```text
THU (Tuấn Anh)        ĐO (Bảo)             PHÂN BỔ DTi (Tuấn Anh)    KỲ, SAO KÊ, DUYỆT (Kiên)
giá, ví, bán vé  ──►  tuyến, hành khách, ──►  chia giá vé thời gian ──►  kỳ bù trừ, sao kê,
                      quẹt thẻ, chuyến        theo tuyến và tháng       duyệt 2 cấp, RBAC
PricePaidVnd          a_i, b_i (mét)          AllocatedAmountVnd        NetPayableVnd
mã dòng giá           OrganizationId          dòng theo tuyến           hai chữ ký
                      cước vé lượt
```

Bù trừ không nhận tiền mặt: không có dòng `CASH_OFFSET`, `CashCollectedVnd` bằng 0 (Q11, 30/10/2026).

Từ 26/10/2026 phần bù trừ chia đôi: Tuấn Anh giữ khâu phân bổ (vé thời gian chia theo DTi, vé nằm hai tháng), Kiên giữ khâu kỳ, sao kê và duyệt. Hai khâu nối nhau qua giao diện `PassAllocation`.

Nguồn: [08-revenue-clearing.md](../../database/08-revenue-clearing.md) §1 và §6.

## 2. Bảng giao diện

| Giao diện | Bên cung cấp | Bên dùng | Dùng để | Nguồn |
|---|---|---|---|---|
| `FareQuote` | Tuấn Anh | Bảo, gợi ý vé của Tuấn Anh | Tính cước từ phương thức, cự ly mét, cách thanh toán, ngày. Trả số tiền và mã dòng giá | [srs-04](../tuan-anh/srs-04-gia.md) UP-FARE-01..06 |
| `FareWeightRate` | Tuấn Anh | Tuấn Anh (phân bổ DTi), Bảo | Giá mở cửa và giá một km theo phương thức tại một ngày, để tính trọng số DTi | 08 §1, `BaseFareVndUsed` / `PerKmVndUsed` |
| `Wallet` | Tuấn Anh | Bảo | Tạm giữ khi lên buýt, hoàn phần thừa khi xuống, trừ một lần khi đi metro | [srs-05](../tuan-anh/srs-05-vi.md) UP-WAL-05..07 |
| `FareMedium` | Tuấn Anh | Bảo | Từ mã QR đang hiện tìm ra tài khoản và thẻ đang dùng. Demo chỉ QR app (UNI-58 Q10: không quẹt NFC) | [srs-05](../tuan-anh/srs-05-vi.md) UP-WAL-02, QR 30 giây |
| `TicketLifecycle` | Tuấn Anh | Bảo | Kiểm tra vé thời gian còn hạn. Chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu | [srs-06](../tuan-anh/srs-06-ban-ve.md) UP-SALE-09 |
| `SalesQuery` | Tuấn Anh | Tuấn Anh (phân bổ DTi), Kiên (tiền mặt) | Vé thời gian cần phân bổ, giá đã trả, `ActivatedAt`, `ValidTo` và số ngày hiệu lực của sản phẩm để chia theo tháng (Q14). Tiền mặt mỗi tổ chức đã thu trong kỳ, cho Kiên trừ vào sao kê | [srs-06](../tuan-anh/srs-06-ban-ve.md) UP-SALE-08, 08 §6 bước 3 và 5 |
| `PassAllocation` | Tuấn Anh | Kiên | Các dòng phân bổ theo tuyến của từng cửa sổ tháng: `AllocatedAmountVnd`, `a`, `b`, tổ chức, cửa sổ chưa thuộc kỳ nào. Tổng dòng bằng phần giá của cửa sổ. Kiên chỉ đọc, không tính lại | [srs-08](../kien/srs-08-bu-tru.md) UP-CLR-03..05, 09..11, 08 §4.3 và §4.4 |
| `NetworkQuery` | Bảo | Bảo, Tuấn Anh, Kiên | Cự ly theo `routeVariantId` + `SeqNo`: `distanceMetres`, `distanceToTerminalMetres` (UNI-27 Q1; UNI-58 Q2 a). Thêm `zoneCode(stopId)` và `operatorOrganizationId(routeId, onDate)` (đọc `tblRouteOperator`, P0 từ UNI-58 Q1). Không dùng StopId cho cự ly | [srs-02](../bao/srs-02-mang-luoi.md) UP-NET-03..06 |
| `Entitlement` | Bảo | Tuấn Anh | Đối tượng còn hiệu lực của khách tại một ngày, để chọn giá ưu tiên | [srs-03](../bao/srs-03-hanh-khach.md), [srs-06](../tuan-anh/srs-06-ban-ve.md) UP-SALE-03 |
| `RideQuery` | Bảo | Tuấn Anh (phân bổ DTi, gợi ý vé), Kiên (vé lượt) | Chuyến trong cửa sổ / kỳ. Trường tối thiểu (UNI-58 Q13): RideId, BusinessDate, TapInId, TapOutId, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, RouteId, RouteVariantId, OrganizationId, ModeId, FareRuleId, BaseFareVnd, HeldAmountVnd, DistanceM, FareAmountVnd, PaymentClass (chỉ điện tử), FareStatus, Status, FareWeightMilli | [srs-07](../bao/srs-07-chuyen-di.md), 08 §6 bước 2 và 3 |
| `NotificationPublisher`, `SettlementNotifier` | Kiên | Bảo (định danh, ưu đãi, tap), Tuấn Anh (ví, nạp ví, đơn vé, vé), Kiên (kỳ, sao kê) | Ghi một thông báo trong cùng giao dịch của nghiệp vụ gọi. Chỉ người gọi biết người nhận là ai; bên gọi không chạm `repository` hay `entity` thông báo. Redis chỉ là tín hiệu gửi sau commit, outbox nằm trong PostgreSQL (`tblNotification`). Số tiền lấy từ giá trị nghiệp vụ đã ghi, không tính lại | `.vibe/UNI-81/SPECS.md` B7, B12, B16; `docs/database/09-dispute-notification-report.md` §4.4 đến §4.6 |
| `AuthZ` | Kiên | Cả nhóm | Người đang đăng nhập, có quyền không, phạm vi tổ chức | [srs-01](../kien/srs-01-dang-nhap.md) UP-IAM-04, 05 |

### 2.1 Chữ ký đã chốt

`PassAllocation` và hàm cước vé lượt của `RideQuery` chốt ở UNI-66 (31/10/2026, `.vibe/UNI-66/PLAN.md` §2). Interface ở `server/src/main/java/vn/unipass/service/`, kiểu dữ liệu ở `vn.unipass.domain.clearing`. Tiền là `long` VND, cự ly là mét.

| Giao diện | Hàm | Trả về | Lỗi | Bản đang chạy |
|---|---|---|---|---|
| `PassAllocation` | `List<PassAllocationWindow> windowsForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd)`: cửa sổ có `WindowEnd` trong `[periodStart, periodEnd]`, `Status = CALCULATED` và chưa thuộc kỳ nào, hoặc `INCLUDED_IN_SETTLEMENT` của chính kỳ này (tính lại) | `PassAllocationWindow(passAllocationId, bucket, lines)`, mỗi dòng `PassAllocationRouteLine(routeId, organizationId, modeId, boardingsCount, totalDistanceM, allocatedAmountVnd)`. Cửa sổ `UNALLOCATED_POOL` không có dòng | — | `TemporaryPassAllocation` (Kiên, đọc thẳng `tblPassAllocation` qua `PassAllocationJdbcRepository`). Tuấn Anh thay bằng bản thật trong task phân bổ và xóa hai lớp tạm |
| `PassAllocation` | `void markIncluded(UUID settlementRunId, Collection<UUID> passAllocationIds)`: ghi `INCLUDED_IN_SETTLEMENT` và `SettlementRunId`, trong giao dịch của kỳ | — | `SETTLEMENT_ALLOCATION_CHANGED` (409) khi có phân bổ không còn `CALCULATED` và tự do (hay của chính kỳ); cả lần tính hủy | Như trên |
| `RideQuery` | `List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to)`: cước vé lượt gom theo tổ chức, tuyến, ngày vận hành, hai đầu tính cả | `SingleRideFare(organizationId, routeId, businessDate, fareAmountVnd, rideIds)`. Chuyến nào được tính (ví, không tiền mặt, không vé miễn phí, không vé thời gian) là luật của Bảo | — | `NotConnectedRideQuery` (Kiên): trả danh sách rỗng và log WARN. Bảo thay bằng bản thật và xóa lớp tạm. Hàm cho phân bổ DTi của Tuấn Anh chưa chốt |
| `RideQuery` | `List<SingleRideUsage> singleRideUsages(LocalDate from, LocalDate to)`: số chuyến, tổng `DistanceM`, mã và tên tuyến của đúng các chuyến mà `singleRideFares` cộng, gom theo tổ chức, tuyến, ngày vận hành (UNI-84 Q2, Q3, Q5, Q9, Q10). Chỉ để hiển thị km trên dòng `SINGLE_RIDE`, không dùng cho tiền | `SingleRideUsage(organizationId, routeId, businessDate, ridesCount, distanceM, routeCode, routeName, passengerNames, passengerCount)`; `distanceM` là `Long`, 0 khi chuyến ghi 0 m, `null` khi không chuyến nào có `DistanceM`; `passengerNames` tối đa 3 họ tên (mỗi người một lần, theo chuyến đầu tiên), `passengerCount` là số người của nhóm, chuyến không gắn hành khách tính một khách vãng lai (UNI-84 Q11 đến Q14) | — | Mặc định của giao diện trả rỗng; `RideQueryImpl` đọc `tblRide` bằng cùng bộ lọc với `singleRideFares`. Kiên thêm trong UNI-84, báo Bảo |

Kỳ của Kiên xử lý dòng mà hai giao diện trả về như sau (`.vibe/UNI-66/SPECS.md` Q8, Q9 A). Dòng 0 đồng không thành dòng kỳ, nhưng `RideId` của dòng cước 0 đồng vẫn vào `InputDataHash`. Dòng của một tổ chức không có `IsSettlementParty = true`, kể cả dòng 0 đồng, làm tính kỳ dừng với 422 `SETTLEMENT_PARTY_MISSING` và không ghi gì.

Bản giả trong test: `FakePassAllocation`, `FakeRideQuery` (`server/src/test/java/vn/unipass/clearing/`), chỉ trả 216.585 / 83.415, 209.924 / 290.076, 8.595, 18.625.

## 3. Quy tắc

- Mỗi giao diện ở bảng trên là một interface ở tầng `service`. Bên dùng chỉ gọi interface đó, không gọi `repository` hay `entity` của bên cung cấp, và hai service không gọi vòng tròn.

- Công thức chỉ nằm ở bên cung cấp. Bên dùng không tính lại giá hay trọng số ([ADR-0003](adr/0003-mot-backend.md)).
- Tiền là `long` VND, cự ly là mét ([ADR-0002](adr/0002-tien-so-nguyen.md)).
- Phần AI chỉ dùng giao diện đọc (`RideQuery`, `FareQuote`, `NetworkQuery`). Không gọi `Wallet` ([srs-10a](../tuan-anh/srs-10a-goi-y-ve.md) UP-AI-04).
- Trước khi bên cung cấp xong, bên dùng viết bản giả trong test. Bản giả trả đúng các số đã chốt (8.595, 18.625, 4.000, buýt 6 km, 651.200 / 250.800), không tự đặt số mới.
- Bên dùng cần dữ liệu của task khác mà task đó chưa xong thì seed tạm (Q89, 30/10/2026). Seeder chỉ chạy khi bật biến môi trường, không nằm trong migration, dùng id cố định, gặp dữ liệu đã có thì bỏ qua. Không ghi bảng sự kiện hay chuyến của người khác khi bản giả trong test đã đủ (Q90). Báo chủ bảng, không cần hỏi trước (Q91).

## 4. Câu hỏi còn mở ảnh hưởng giao diện

| Mã | Câu hỏi | Giao diện bị ảnh hưởng | Trả lời |
|---|---|---|---|
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | `Wallet`, `RideQuery` (cước vé lượt), `SalesQuery` (tiền mặt) | 28/10/2026 (UNI-27 Q10): có trả theo lượt bằng ví cho buýt điện tử và metro. **UNI-58 Q6 (a):** demo **không** tiền mặt và **không** vé lượt tại quầy (chỉ ví + vé thời gian) |
| Q12 | Seed có mấy tổ chức | `NetworkQuery` (nhà vận hành), `AuthZ` (tổ chức duyệt) | 17/10/2026: năm tổ chức, xem [srs-01](../kien/srs-01-dang-nhap.md) §3.3 |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | `AuthZ` | 30/10/2026 (UNI-55): viết cứng. Đổi cùng ngày bằng Q100: đọc từ `tblApprovalPolicy` (P0). Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá (Q93) |
| Q81 | Ai đánh dấu phân bổ đã vào kỳ | `PassAllocation` | 30/10/2026 (UNI-55): "chọn đề xuất A". Thêm hàm đánh dấu vào `PassAllocation`, xem §2 |
