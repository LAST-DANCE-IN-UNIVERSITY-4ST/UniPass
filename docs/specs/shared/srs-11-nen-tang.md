# SRS: Nền tảng hệ thống

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-11` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Tuấn Anh giữ `tblIdempotencyKey`. Phần còn lại cả nhóm ghi ở kết luận |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [11-system-audit.md](../../database/11-system-audit.md) |
| Phạm vi code | Một bảng P0. Còn lại trên giấy |

## 1. Giới thiệu

### 1.1 Mục đích

Tách phần nền ra khỏi nghiệp vụ vé. Đợt này chỉ cần chống gửi trùng lệnh thanh toán. Yêu cầu đó nằm chi tiết ở [srs-06](../tuan-anh/srs-06-ban-ve.md), mã UP-SALE-05.

### 1.2 Phạm vi

Một bảng khóa idempotency. Audit theo chuỗi băm, hộp thư đi, job, và thư chết dùng log ứng dụng, không có bảng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| API bán vé của Tuấn Anh | Ghi và đọc khóa theo từng lệnh |

### 1.4 Giới hạn

Không code audit hash-chain, outbox, job, dead-letter.

### 1.5 Định nghĩa

Khóa idempotency là mã client gửi lại. Cùng mã thì hệ thống trả lại kết quả lần đầu, không làm lần hai.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [11-system-audit.md](../../database/11-system-audit.md) | Bảng khóa và phần để giấy |
| [srs-06-ban-ve.md](../tuan-anh/srs-06-ban-ve.md) | UP-SALE-05 |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-PLT-01 | Hệ thống phải lưu khóa idempotency cho lệnh tạo đơn và thanh toán. | P0 | 00 §3, 06 §6.5 | Test, xem UP-SALE-05 |
| UP-PLT-02 | Bộ cài đặt đợt này không được tạo bảng audit chuỗi băm, outbox, job, hay dead-letter. | Giấy | 00 §3 | Xem xét migration |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblIdempotencyKey` | Ghi | Có |
| Các bảng audit còn lại | — | Giấy |

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-PLT-02 | Đọc migration | Chỉ có `tblIdempotencyKey` từ domain 11 |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q9 | Số ngày chấp nhận dữ liệu trễ | Tham số hệ thống, bảng khóa ngày để giấy | |

### 5.2 Ngoài phạm vi

Hàng đợi job riêng. Nhật ký bất biến.
