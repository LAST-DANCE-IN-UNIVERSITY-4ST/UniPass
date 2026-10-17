# Giao diện giữa ba module

Ngày chốt phân công: 11/10/2026. Trạng thái `DRAFT`.

Ba module nằm trong cùng một chương trình Spring Boot ([02-cong-nghe-va-demo.md](02-cong-nghe-va-demo.md) §3). Module gọi nhau bằng hàm trong process, không gọi HTTP.

File này chỉ ghi **ai cung cấp, ai dùng, và dùng để làm gì**. Tên hàm, tham số và lỗi chốt ở `PLAN.md` của task Jira đầu tiên cần giao diện đó. Theo `AGENTS.md`, một giao diện chỉ liệt kê các lời gọi mà use case thật sự dùng.

## 1. Chuỗi bù trừ

```text
THU (Bảo)                    ĐO (Tuấn Anh)                 CHIA & DUYỆT (Kiên)
giá, ví, bán vé       ──►    tuyến, hành khách,     ──►    phân bổ DTi, kỳ bù trừ,
                             quẹt thẻ, chuyến              sao kê, duyệt 2 cấp, RBAC
PricePaidVnd                 a_i, b_i (mét)                AllocatedAmountVnd
CashCollectedVnd             OrganizationId chụp lúc đi    NetPayableVnd
mã dòng giá                  cước vé lượt                  hai chữ ký
```

Nguồn: [08-revenue-clearing.md](../../database/08-revenue-clearing.md) §1 và §6.

## 2. Bảng giao diện

| Giao diện | Bên cung cấp | Bên dùng | Dùng để | Nguồn |
|---|---|---|---|---|
| `FareQuote` | Bảo | Tuấn Anh, gợi ý vé của Bảo | Tính cước từ phương thức, cự ly mét, cách thanh toán, ngày. Trả số tiền và mã dòng giá | [srs-04](../bao/srs-04-gia.md) UP-FARE-01..06 |
| `FareWeightRate` | Bảo | Tuấn Anh, Kiên | Giá mở cửa và giá một km theo phương thức tại một ngày, để tính trọng số DTi | 08 §1, `BaseFareVndUsed` / `PerKmVndUsed` |
| `Wallet` | Bảo | Tuấn Anh | Tạm giữ khi lên buýt, hoàn phần thừa khi xuống, trừ một lần khi đi metro | [srs-05](../bao/srs-05-vi.md) UP-WAL-05..07 |
| `FareMedium` | Bảo | Tuấn Anh | Từ mã QR đang hiện tìm ra tài khoản và thẻ đang dùng | [srs-05](../bao/srs-05-vi.md) UP-WAL-02, QR 30 giây |
| `TicketLifecycle` | Bảo | Tuấn Anh | Kiểm tra vé thời gian còn hạn. Chuyển `ISSUED` sang `ACTIVE` ở lần quẹt đầu | [srs-06](../bao/srs-06-ban-ve.md) UP-SALE-09 |
| `SalesQuery` | Bảo | Kiên | Vé thời gian cần phân bổ, giá đã trả, `ActivatedAt`, `ValidTo` và số ngày hiệu lực của sản phẩm để chia theo tháng (Q14). Tiền mặt mỗi tổ chức đã thu trong kỳ | [srs-06](../bao/srs-06-ban-ve.md) UP-SALE-08, 08 §6 bước 3 và 5 |
| `NetworkQuery` | Tuấn Anh | Tuấn Anh, Kiên | Cự ly tích lũy giữa hai điểm, mã vùng, nhà vận hành của tuyến tại một thời điểm | [srs-02](../tuan-anh/srs-02-mang-luoi.md) UP-NET-03..06 |
| `Entitlement` | Tuấn Anh | Bảo | Đối tượng còn hiệu lực của khách tại một ngày, để chọn giá ưu tiên | [srs-03](../tuan-anh/srs-03-hanh-khach.md), [srs-06](../bao/srs-06-ban-ve.md) UP-SALE-03 |
| `RideQuery` | Tuấn Anh | Kiên, gợi ý vé của Bảo | Chuyến của một vé trong cửa sổ. Cước vé lượt gom theo tổ chức và tuyến trong kỳ | [srs-07](../tuan-anh/srs-07-chuyen-di.md), 08 §6 bước 2 và 3 |
| `AuthZ` | Kiên | Cả nhóm | Người đang đăng nhập, có quyền không, phạm vi tổ chức | [srs-01](../kien/srs-01-dang-nhap.md) UP-IAM-04, 05 |

## 3. Quy tắc

- Công thức chỉ nằm ở bên cung cấp. Bên dùng không tính lại giá hay trọng số ([ADR-0003](adr/0003-mot-backend.md)).
- Tiền là `long` VND, cự ly là mét ([ADR-0002](adr/0002-tien-so-nguyen.md)).
- Phần AI chỉ dùng giao diện đọc (`RideQuery`, `FareQuote`, `NetworkQuery`). Không gọi `Wallet` ([srs-10a](../bao/srs-10a-goi-y-ve.md) UP-AI-04).
- Trước khi bên cung cấp xong, bên dùng viết bản giả trong test. Bản giả trả đúng các số đã chốt (8.595, 18.625, 4.000, buýt 6 km, 651.200 / 250.800), không tự đặt số mới.

## 4. Câu hỏi còn mở ảnh hưởng giao diện

| Mã | Câu hỏi | Giao diện bị ảnh hưởng | Trả lời |
|---|---|---|---|
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | `Wallet`, `RideQuery` (cước vé lượt), `SalesQuery` (tiền mặt) | |
| Q12 | Seed có mấy tổ chức | `NetworkQuery` (nhà vận hành), `AuthZ` (tổ chức duyệt) | 17/10/2026: năm tổ chức, xem [srs-01](../kien/srs-01-dang-nhap.md) §3.3 |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | `AuthZ` | |
