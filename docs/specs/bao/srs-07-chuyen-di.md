# SRS: Quẹt thẻ và chuyến đi

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-07` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Bảo. Chuyển từ Kiên ngày 11/10/2026, xem [module Đo](00-module-do.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [07-afc-events-rides.md](../../database/07-afc-events-rides.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói một lần quẹt trở thành một chuyến, rồi thành cước. Đây là phần Bảo nối với ví của Tuấn Anh.

Chuyến là đầu vào của bù trừ. Số lần lên `a` và cự ly `b` của từng tuyến, nhà vận hành chụp lúc đi, và cước vé lượt đều lấy từ bảng chuyến ([08 §1](../../database/08-revenue-clearing.md)). Phần chia của Kiên đọc chuyến qua `RideQuery` ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md).

### 1.2 Phạm vi

Lưu lần quẹt đã chuẩn hóa và chuyến đã ghép. Tính cước theo loại vé. Demo không nhận sự kiện đến muộn.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách | Quẹt lên, quẹt xuống |
| Thiết bị | Gửi lần quẹt, có số thứ tự riêng của máy |
| Vận hành | Xem chuyến mở vì quên quẹt xuống |

### 1.4 Giới hạn

Không code: sự kiện thô, điều chỉnh sau khóa, danh sách chặn, khóa ngày vận hành.

### 1.5 Định nghĩa

Chuyến mở là đã lên chưa xuống. Quên xuống là không có lần quẹt ra. Ngày vận hành theo giờ Hà Nội. Chuyến qua nửa đêm thuộc ngày lên xe.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [07-afc-events-rides.md](../../database/07-afc-events-rides.md) | Luồng ghép và mục 4.4 |
| [srs-05-vi.md](../tuan-anh/srs-05-vi.md) | Dòng tạm giữ và hoàn |
| [srs-04-gia.md](../tuan-anh/srs-04-gia.md) | Công thức giá |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-RIDE-01 | Hệ thống phải lưu lần quẹt và chuyến. Một chuyến có một lần lên và không hoặc một lần xuống. | P0 | 07 §1, P0 | Test |
| UP-RIDE-02 | Gửi lại cùng thiết bị, cùng số thứ tự, cùng ngày vận hành không được tạo thêm lần quẹt và không trừ tiền lần nữa. | P0 | 07 §3 | Test |
| UP-RIDE-03 | Vé thời gian đang dùng, đúng tuyến, khi quẹt lên chỉ kiểm tra hạn. Quẹt xuống không trừ ví. Chuyến vẫn lưu để chia DTi. | P0 | 07 §4.4 | Test |
| UP-RIDE-04 | Buýt điện tử lúc lên phải tạm giữ cước đến cuối tuyến. Thiếu số dư thì từ chối vào. | P0 | 07 §4.4, 05 §6 | Test |
| UP-RIDE-05 | Buýt điện tử lúc xuống phải hoàn phần thừa. Cước thực bằng 3.000 + 450 × số km đã đi, theo dòng giá. | P0 | 07 §4.4, 00 §5 | Test |
| UP-RIDE-06 | Quên quẹt xuống thì không hoàn. Cước cuối là khoản đã giữ. | P0 | 07 §4.4 | Test |
| UP-RIDE-07 | Điểm lên `RING1`, buýt trợ giá, trong 01/07/2026–30/06/2027, không phải buýt du lịch, thì cước bằng 0. | P0 | 00 §1 | Test |
| UP-RIDE-08 | Chuyến phải lưu mã dòng giá và mã nhà vận hành tại lúc đi. | P0 | 07 §1 | Test |
| UP-RIDE-09 | Từ chối vé thời gian khi chưa gia hạn, sai tuyến, đã khóa, hoặc đã vô hiệu. | P0 | 07 §4.4 | Test |
| UP-RIDE-10 | Đi Metro bằng ví không mua vé trước: vào ga kiểm tra số dư ≥ 8.000 VND và mở chuyến `OPEN` không `FARE_HOLD`; ra ga cùng thẻ ghi một dòng `FARE_CHARGE` đúng cự ly hai ga. | P0 | 07 §4.4 B.5b | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblTapEvent`, `tblRide` | Ghi | Có |
| Sự kiện thô, điều chỉnh, danh sách chặn, khóa ngày | — | Giấy |

Khóa chống trùng trên lần quẹt là một ràng buộc, không phải bảng mới.

### 3.2 Thuộc tính chất lượng

Buýt 6 km: giữ bằng cước đến cuối tuyến giả lập. Hoàn bằng khoản giữ trừ (3.000 + 450×6). Quên xuống thì hoàn bằng 0.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-RIDE-05 | Lên rồi xuống sau 6 km, số dư đủ | Có hold, có release đúng hiệu |
| UP-RIDE-06 | Chỉ quẹt lên | Không có release |
| UP-RIDE-03 | Vé tháng còn hạn, quẹt xuống | Số dư không đổi. Có chuyến |
| UP-RIDE-07 | Lên tại điểm `RING1` trong thời gian miễn | Cước 0 |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q8 | Vé thời gian quên quẹt ra thì cự ly `b` lấy thế nào | Tử số DTi | **UNI-58 Q4:** ví — `EXIT_INFERRED` lấy cự ly hold (lên→terminal), không release. Vé tháng — **(c)** demo không suy luận quên xuống (`OPEN`, không vào DTi). Miễn phí/RING1 giống vé tháng |
| Q9 | Bao nhiêu ngày cho dữ liệu trễ | Khóa ngày. Demo không có dữ liệu muộn | **UNI-58 Q15 (a):** không nhận tap muộn; không grace days |
| Q11 | Demo có trả theo lượt bằng ví khi đi buýt không. `00 §3` và `02-cong-nghe-va-demo §6` ghi không bán vé lượt. UP-RIDE-04..06 và bài buýt 6 km lại cần | Có thì UP-RIDE-04..06 chạy qua API và kỳ bù trừ có dòng `SINGLE_RIDE`. Không thì chỉ là test đơn vị | **UNI-27 + UNI-58 Q6 (a):** có ví buýt/metro; không tiền mặt / không vé lượt quầy |

### 5.1bis Chốt thêm UNI-58 (hợp đồng chuyến)

- Snapshot trên chuyến: `FareRuleId` (Q8 a), `RouteVariantId` (Q9 a), `OrganizationId` từ `tblRouteOperator` (Q1 a, P0).
- Hold: lên → terminal biến thể; không tap-out → không release (Q3).
- Miễn RING1: `CoverageType = FREE_ENTITLEMENT`, `FareStatus = WAIVED` (Q5 b) — không thêm `ZONE_WAIVER`.
- `RideId` + `BusinessDate` ổn định khi gửi lại; Đo sinh lúc `OPEN` (Q14).
- Seed: điểm lên / thiết bị buýt demo mặc định `OUTSIDE`; ≥1 điểm `RING1` (Q11).

### 5.2 Ngoài phạm vi

Sửa chuyến sau khi khóa kỳ. Đẩy danh sách chặn xuống thiết bị.
