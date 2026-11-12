# SRS: Khiếu nại, thông báo, báo cáo

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-09` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Cả nhóm. Bảo ghi một đoạn ở kết luận |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [09-dispute-notification-report.md](../../database/09-dispute-notification-report.md) |
| Phạm vi code | Chỉ trên giấy đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Giữ chỗ trong bộ spec để hội đồng thấy phần này đã thiết kế. Đợt này không code.

### 1.2 Phạm vi

Không có chức năng chạy được trước hạn.

### 1.3 Người dùng

Không có người dùng trên phần mềm đợt này.

### 1.4 Giới hạn

Toàn bộ domain để trên giấy: khiếu nại, thông báo, báo cáo.

### 1.5 Định nghĩa

«Trên giấy» nghĩa là có trong `docs/database/`, không có migration.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [09-dispute-notification-report.md](../../database/09-dispute-notification-report.md) | Thiết kế bảng |
| [ADR-0001](../architecture/adr/0001-pham-vi-p0.md) | Ngoài P0 |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-DSP-01 | Bộ cài đặt đợt này không được tạo bảng khiếu nại hoặc báo cáo. Ba bảng thông báo (`tblNotificationTemplate`, `tblNotification`, `tblNotificationPreference`) được tạo ở mức P1 theo UNI-81 (Q1 A, 11/11/2026). | Giấy (khiếu nại, báo cáo); P1 (thông báo) | 00 §3 | Xem xét migration |

### 3.1 Dữ liệu

Không bảng P0.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-DSP-01 | Đọc danh sách migration | Không có bảng khiếu nại, báo cáo của domain 09. Chỉ có ba bảng thông báo (P1, UNI-81) |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Không mở thêm. Kết luận báo cáo ghi một câu: đã thiết kế, chưa làm.

### 5.2 Ngoài phạm vi

Mọi chức năng của domain 09.
