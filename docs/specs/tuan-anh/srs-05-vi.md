# SRS: Ví và thẻ

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-05` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Tuấn Anh, [module Thu](00-module-thu.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [05-account-wallet.md](../../database/05-account-wallet.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói số dư nằm ở đâu, thẻ nào đang dùng, và sổ cái ghi tạm giữ cùng hoàn tiền thế nào.

### 1.2 Phạm vi

Một tài khoản đi lại, một số dư, một thẻ đang hoạt động (ảo hoặc vật lý), và các dòng sổ không sửa được.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Hành khách | Nạp ví, xem một thẻ đang dùng |
| Phần chuyến đi của Bảo | Gọi tạm giữ khi lên buýt, gọi hoàn khi xuống, qua `Wallet` ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

### 1.4 Giới hạn

Không code: lịch sử gắn thẻ, thẻ ngân hàng EMV.

### 1.5 Định nghĩa

Tạm giữ là dòng nợ `FARE_HOLD` bằng cước từ điểm lên đến cuối tuyến. Hoàn phần thừa là dòng có `FARE_RELEASE`. Sổ cái không sửa dòng cũ. Sai thì ghi dòng đảo.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [05-account-wallet.md](../../database/05-account-wallet.md) | Quy tắc mục 6 |
| [07-afc-events-rides.md](../../database/07-afc-events-rides.md) | Lúc nào gọi giữ và hoàn |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-WAL-01 | Hệ thống phải có một tài khoản đi lại, một số dư, phương tiện đi (thẻ), và sổ cái. | P0 | 05 §4, P0 | Xem xét migration |
| UP-WAL-02 | Một tài khoản chỉ được một thẻ `APP_QR` hoặc `NFC_CARD` ở trạng thái `ACTIVE`. | P0 | 05 §4.3 | Test |
| UP-WAL-03 | Đổi loại thẻ phải khóa thẻ cũ rồi mới kích hoạt thẻ mới. | P0 | 05 §4.3 | Test |
| UP-WAL-04 | Giấy tờ căn cước dùng soát vé miễn phí không tính vào giới hạn một thẻ. | P0 | 05 §4.3 | Test |
| UP-WAL-05 | Lên buýt điện tử phải ghi `DR` loại `FARE_HOLD` bằng cước đến cuối tuyến. Số dư nhỏ hơn khoản đó thì từ chối. | P0 | 05 §6.1 | Test |
| UP-WAL-06 | Xuống buýt phải ghi `CR` loại `FARE_RELEASE` bằng phần thừa. Quên xuống thì không có dòng hoàn. Khoản đã giữ là cước cuối. | P0 | 05 §6.1 | Test |
| UP-WAL-07 | Đi Metro bằng ví (`STORED_VALUE`) không ghi `FARE_HOLD` lúc vào ga (chỉ kiểm tra số dư ≥ 8.000 VND); lúc ra ga ghi `FARE_CHARGE` một lần đúng cự ly ga vào → ga ra. | P0 | 05 §6.1b, 07 §4.4 B.5b | Test |
| UP-WAL-08 | Hệ thống không được sửa một dòng sổ đã ghi. | P0 | 05 §4.5 | Xem xét |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblTransitAccount`, `tblAccountBalance`, `tblFareMedium`, `tblLedgerEntry` | Ghi | Có |
| Lịch sử gắn thẻ | — | Giấy |

### 3.2 Thuộc tính chất lượng

Số dư sau một cụm giữ hoặc hoàn phải khớp tổng sổ. Mã QR thẻ ảo đổi mỗi 30 giây, theo phạm vi P0.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-WAL-02 | Kích hoạt thẻ thứ hai khi thẻ thứ nhất còn `ACTIVE` | Bị từ chối |
| UP-WAL-05 | Buýt 6 km, số dư đủ cước đến cuối tuyến | Có `FARE_HOLD` |
| UP-WAL-06 | Xuống tại 6 km | `FARE_RELEASE` = hold trừ (3.000 + 450×6) |
| UP-WAL-06 | Không quẹt xuống | Không có `FARE_RELEASE` |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Không thêm. EMV nằm ngoài P0 nên không chọn cách ghi nhận ở đây.

### 5.2 Ngoài phạm vi

Ví thẻ ngân hàng không có số dư nội bộ. Bảng lịch sử đổi thẻ.
