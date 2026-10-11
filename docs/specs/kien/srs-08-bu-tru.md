# SRS: Chia doanh thu và duyệt

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-08` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Kiên, [module Chia](00-module-chia.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói tiền vé lượt thuộc tuyến đã đi, tiền vé thời gian được chia theo DTi, và hai người khác nhau phải duyệt trước khi coi kỳ là xong.

### 1.2 Phạm vi

Phân bổ một vé, các dòng theo tuyến, một kỳ quyết toán, dòng kỳ, sao kê nhà vận hành, và hai bước duyệt.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Job chia | Đọc chuyến và vé, ghi phân bổ |
| Cán bộ Trung tâm QL&ĐH | Duyệt bước một |
| Cán bộ Sở Xây dựng | Duyệt bước hai |
| Người lập kỳ | Không được duyệt chính kỳ mình lập |

### 1.4 Giới hạn

Không code: vé miễn phí theo tháng, quỹ vé không đi, lịch khấu trừ, trừ các khoản, chuyển khoản ra ngân hàng.

### 1.5 Định nghĩa

DTi là phần của tuyến i. Tử số là số lần lên nhân giá mở cửa, cộng cự ly nhân giá một km, theo phương thức của tuyến đó. Mẫu số là tổng tử số mọi tuyến trong cửa sổ vé. Nhân với giá vé đã trả. Làm tròn xuống từng dòng, rồi cộng phần dư cho dòng có phần dư lớn nhất. Tổng dòng phải bằng giá vé.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [08-revenue-clearing.md](../../database/08-revenue-clearing.md) | Công thức mục 1 |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Ba số 216.585, 83.415, 300.000 |
| [ADR-0002](../architecture/adr/0002-tien-so-nguyen.md) | Trọng số milli-VND |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-CLR-01 | Hệ thống phải lưu phân bổ vé, dòng theo tuyến, kỳ quyết toán, dòng kỳ, sao kê, và các bước duyệt. | P0 | 08, P0 | Xem xét migration |
| UP-CLR-02 | Vé lượt phải ghi doanh thu trực tiếp cho tuyến của chuyến, không chia DTi. | P0 | 08 §1 | Test |
| UP-CLR-03 | Vé thời gian phải chia theo công thức DTi đã ghi ở domain 08. Trọng số dùng số nguyên milli-VND. | P0 | 08 §1 | Test |
| UP-CLR-04 | Với vé 300.000đ, trọng số metro 651.200 và buýt 250.800, hai dòng phải là 216.585 và 83.415. Tổng bằng 300.000. | P0 | 00 §5 | Test |
| UP-CLR-05 | Tổng các dòng phân bổ của một vé phải bằng giá vé đã trả. | P0 | 08 §1 | Test |
| UP-CLR-06 | Kỳ phải qua đúng hai cấp: Trung tâm QL&ĐH, rồi Sở Xây dựng. | P0 | 00 §2 | Test |
| UP-CLR-07 | Người tạo kỳ không được là người duyệt kỳ đó. | P0 | 00 §4 | Test |
| UP-CLR-08 | Sau khi duyệt, số của kỳ không sửa. Điều chỉnh là một kỳ mới. | P0 | 08, bảng sai lệch | Test |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval` | Ghi | Có |
| Vé miễn phí tháng, quỹ không đi, lịch, khấu trừ, chi trả | — | Giấy |

### 3.2 Thuộc tính chất lượng

Chạy lại cùng chuyến và cùng giá thì ra cùng các dòng. Công thức không nằm trong màn hình.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-CLR-04 | Một vé, hai tuyến, đúng trọng số đã cho | 216.585 và 83.415 |
| UP-CLR-05 | Cộng các dòng | Bằng giá vé |
| UP-CLR-07 | Người lập bấm duyệt | Bị từ chối |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q2 | Cửa sổ vé dài hạn | Kỳ nào nhận tiền | |
| Q3 | Chia doanh thu vé miễn phí về tuyến | Bảng giấy `tblFreeTicketAllocationLine` | |
| Q4 | Phí cổng thanh toán có trừ trước khi chia | Khấu trừ, để giấy | |
| Q5 | Vé thời gian không đi lần nào, tiền thuộc về ai | Quỹ chưa phân bổ, để giấy | |
| Q8 | Quên quẹt ra thì `b` của vé thời gian | Tử số DTi | |
| Q10 | Nhóm nào tính là người dùng vé tháng trong công thức miễn | Để giấy | |
| Q11 | Demo có trả theo lượt bằng ví hoặc tiền mặt không | Có thì kỳ có dòng `SINGLE_RIDE` (UP-CLR-02) và `CASH_OFFSET`. Không thì sao kê chỉ có `PASS_PRORATA` | |
| Q12 | Seed có mấy nhà vận hành và có tổ chức `CLEARING_CENTER`, `REGULATOR` không | Sao kê theo tổ chức và hai cấp duyệt cần ít nhất hai nhà vận hành và hai tổ chức duyệt | |
| Q13 | `tblApprovalPolicy` không có trong P0. Hai bước duyệt viết cứng trong service, hay thêm bảng | UP-CLR-06. Thêm bảng thì phải đổi danh sách P0 | |

### 5.2 Ngoài phạm vi

Tính doanh thu thẻ miễn phí. Lệnh chuyển tiền.
