# Giao diện giữa ba module

Ngày chốt phân công: 11/10/2026. Trạng thái `DRAFT`.

Ba module nằm trong cùng một chương trình Spring Boot ([02-cong-nghe-va-demo.md](02-cong-nghe-va-demo.md) §3). Module gọi nhau bằng hàm trong process, không gọi HTTP.

File này chỉ ghi **ai cung cấp, ai dùng, và dùng để làm gì**. Tên hàm, tham số và lỗi chốt ở `PLAN.md` của task Jira đầu tiên cần giao diện đó. Theo `AGENTS.md`, một giao diện chỉ liệt kê các lời gọi mà use case thật sự dùng.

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
| `FareMedium` | Tuấn Anh | Bảo | Từ mã QR đang hiện tìm ra tài khoản và thẻ đang dùng | [srs-05](../tuan-anh/srs-05-vi.md) UP-WAL-02, QR 30 giây |
| `TicketLifecycle` | Tuấn Anh | Bảo | `boolean isUsable(transitAccountId, at)`: vé thời gian của tài khoản còn dùng được tại `at` không (chỉ kiểm hạn, không kiểm tuyến). `TicketActivationResult activateOnFirstTap(transitAccountId, at)`: chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu (gọi lại khi đã `ACTIVE` không đổi gì). Không có người đăng nhập khi gọi, không có controller | [srs-06](../tuan-anh/srs-06-ban-ve.md) UP-SALE-09, UNI-31 Q1 |
| `SalesQuery` | Tuấn Anh | Tuấn Anh (phân bổ DTi) | `List<TimePassForAllocation> timePassesActivatedBy(asOf)`: vé thời gian đã kích hoạt tại hoặc trước `asOf`, với giá đã trả, `ActivatedAt`, `ValidTo` và số ngày hiệu lực của sản phẩm để chia theo tháng (Q14). Nội bộ module Thu — không có bên dùng nào khác; phần tiền mặt cho Kiên đã bỏ (Q11, 30/10/2026) | [srs-06](../tuan-anh/srs-06-ban-ve.md), 08 §6 bước 3, UNI-32 |
| `PassAllocation` | Tuấn Anh | Kiên | Ba hàm, đã cài thật ở UNI-32 (Q81, 30/10/2026; không còn "bản tạm" nào). (1) `allocateDueWindows(asOf)`: job tính DTi, gọi tay, không `@Scheduled` (UNI-32 Q3(1)). (2) `findForPeriod(periodStart, periodEnd, settlementRunId)`: đọc phân bổ có `WindowEnd` trong kỳ và chưa thuộc kỳ nào, hoặc đã thuộc chính kỳ đó khi tính lại — trả `AllocatedAmountVnd`, `BoardingsCount` (a), `TotalDistanceM` (b), tổ chức, phương thức theo từng dòng; tổng dòng bằng phần giá cửa sổ. Kiên chỉ đọc, không tính lại. (3) `markIncludedInSettlement(passAllocationIds, settlementRunId)`: ghi `INCLUDED_IN_SETTLEMENT` và `SettlementRunId` cho các phân bổ kỳ đã nhận | [srs-08](../kien/srs-08-bu-tru.md) UP-CLR-03..05, 09..11, 08 §4.3 và §4.4, UNI-32 |
| `NetworkQuery` | Bảo | Bảo, Kiên | Cự ly tích lũy giữa hai điểm, mã vùng, nhà vận hành của tuyến tại một thời điểm | [srs-02](../bao/srs-02-mang-luoi.md) UP-NET-03..06 |
| `Entitlement` | Bảo | Tuấn Anh | Đối tượng còn hiệu lực của khách tại một ngày, để chọn giá ưu tiên | [srs-03](../bao/srs-03-hanh-khach.md), [srs-06](../tuan-anh/srs-06-ban-ve.md) UP-SALE-03 |
| `RideQuery` | Bảo | Tuấn Anh (phân bổ DTi, gợi ý vé), Kiên (vé lượt) | `List<RouteUsage> ridesOfTicketInWindow(passengerTicketId, windowStart, windowEnd)`: số lượt lên xe và tổng quãng đường theo tuyến của đúng vé đó, chỉ chuyến có `BusinessDate` trong cửa sổ, cho phân bổ DTi. `List<RouteUsage> ridesOfAccountInWindow(transitAccountId, observationStart, observationEnd)`: như trên nhưng theo **tài khoản** qua mọi vé/kỳ, cho gợi ý vé (UNI-37 Q1) — lịch sử đi lại không gắn với một vé cụ thể. Cước vé lượt gom theo tổ chức, tuyến và ngày vận hành trong kỳ, kèm các `RideId`, cho Kiên (Q83, Q82) — còn mở, chưa có chữ ký. Chưa có mã ở cả hai phía (UNI-32 Q2, UNI-37 Q1); Thu tự định nghĩa hai chữ ký trên, mặc định production ném lỗi (`NotConnectedRideQuery`, giống `NetworkQuery`), chờ Bảo nối thật | [srs-07](../bao/srs-07-chuyen-di.md), 08 §6 bước 2 và 3, UNI-32, UNI-37 |
| `AuthZ` | Kiên | Cả nhóm | Người đang đăng nhập, có quyền không, phạm vi tổ chức | [srs-01](../kien/srs-01-dang-nhap.md) UP-IAM-04, 05 |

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
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | `Wallet`, `RideQuery` (cước vé lượt), `SalesQuery` (tiền mặt) | 28/10/2026 (UNI-27 Q10): có trả theo lượt bằng ví cho buýt điện tử và metro. 30/10/2026 (UNI-55): "Bỏ không làm dòng tiền mặt" ở bù trừ, `SalesQuery` không còn phần tiền mặt cho Kiên |
| Q12 | Seed có mấy tổ chức | `NetworkQuery` (nhà vận hành), `AuthZ` (tổ chức duyệt) | 17/10/2026: năm tổ chức, xem [srs-01](../kien/srs-01-dang-nhap.md) §3.3 |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | `AuthZ` | 30/10/2026 (UNI-55): viết cứng. Đổi cùng ngày bằng Q100: đọc từ `tblApprovalPolicy` (P0). Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá (Q93) |
| Q81 | Ai đánh dấu phân bổ đã vào kỳ | `PassAllocation` | 30/10/2026 (UNI-55): "chọn đề xuất A". Thêm hàm đánh dấu vào `PassAllocation`, xem §2 |
