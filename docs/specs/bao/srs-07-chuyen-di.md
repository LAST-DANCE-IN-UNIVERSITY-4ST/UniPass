# SRS: Quẹt thẻ và chuyến đi

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-07` |
| Phiên bản | 0.2 |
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

Không code: sự kiện thô, điều chỉnh sau khóa, danh sách chặn, khóa ngày vận hành, GPS, lệch đồng hồ thiết bị, partition. `tblRide` P0 ~12 cột; không lưu `FareWeightMilli` / `ReleasedAmountVnd` (hoàn = Held − Fare; quên xuống `Status = MISSED_OUT`).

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
| UP-RIDE-05 | Buýt điện tử lúc xuống phải hoàn phần thừa (= Held − Fare). Cước thực từ `FareQuote` (3.000 + 450 × km). | P0 | 07 §4.4, 00 §5 | Test |
| UP-RIDE-06 | Quên quẹt xuống thì `Status = MISSED_OUT`, không hoàn; `FareAmountVnd = HeldAmountVnd`. | P0 | 07 §4.4 | Test |
| UP-RIDE-07 | Điểm lên `RING1`, buýt trợ giá, trong 01/07/2026–30/06/2027, không phải buýt du lịch, thì cước bằng 0. | P0 | 00 §1 | Test |
| UP-RIDE-08 | Chuyến phải lưu `OrganizationId` (snapshot từ tuyến) tại lúc đi. Không bắt buộc lưu `FareRuleId` trên ride (giá lấy qua `FareQuote`). | P0 | 07 §4.3 | Test |
| UP-RIDE-09 | Từ chối vé thời gian khi chưa gia hạn, sai tuyến, đã khóa, hoặc đã vô hiệu. | P0 | 07 §4.4 | Test |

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
| UP-RIDE-06 | Chỉ quẹt lên | `MISSED_OUT`; không hoàn (release = 0) |
| UP-RIDE-03 | Vé tháng còn hạn, quẹt xuống | Số dư không đổi. Có chuyến |
| UP-RIDE-07 | Lên tại điểm `RING1` trong thời gian miễn | Cước 0 |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q8 | Vé thời gian quên quẹt ra thì cự ly `b` lấy thế nào | Tử số DTi | |
| Q9 | Bao nhiêu ngày cho dữ liệu trễ | Khóa ngày. Demo không có dữ liệu muộn | |
| Q11 | Demo có trả theo lượt bằng ví khi đi buýt không. `00 §3` và `02-cong-nghe-va-demo §6` ghi không bán vé lượt. UP-RIDE-04..06 và bài buýt 6 km lại cần | Có thì UP-RIDE-04..06 chạy qua API và kỳ bù trừ có dòng `SINGLE_RIDE`. Không thì chỉ là test đơn vị | |

### 5.2 Ngoài phạm vi

Sửa chuyến sau khóa kỳ. Blacklist. Raw event. Partition. Cột ride đã cắt (07 §7): TapIn/Out FK, FareWeightMilli, ReleasedAmountVnd, CoverageType/FareStatus trùng, ledger trên ride.
