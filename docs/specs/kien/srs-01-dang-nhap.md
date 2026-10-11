# SRS: Đăng nhập và phân quyền

| Mục | Giá trị |
|---|---|
| Mã tài liệu | `UP-SRS-01` |
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Người phụ trách | Kiên. Chuyển từ Tuấn Anh ngày 11/10/2026, xem [module Chia](00-module-chia.md) |
| Chuẩn mục | ISO/IEC/IEEE 29148:2018, mục SRS, viết tắt |
| Nguồn thiết kế | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| Phạm vi code | P0 đến 20/11/2026 |

## 1. Giới thiệu

### 1.1 Mục đích

Tài liệu này nói nhân viên vào hệ thống thế nào, và vai trò nào được làm việc gì. Dùng cho Kiên khi viết migration và API đăng nhập.

Phần này nằm trong module Chia vì duyệt bù trừ hai cấp, quyền `SETTLEMENT:APPROVE`, và việc kế toán nhà vận hành chỉ thấy sao kê của tổ chức mình đều là quy tắc phân quyền ([08 §8](../../database/08-revenue-clearing.md)). Hai module còn lại gọi kiểm tra quyền qua giao diện `AuthZ` ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md).

### 1.2 Phạm vi

Nhân viên đăng nhập bằng định danh và mật khẩu đã băm. Hệ thống biết người đó thuộc tổ chức nào và có những quyền nào. Hành khách có thể có tài khoản app. Thiết bị quẹt không dùng tài khoản người dùng.

### 1.3 Người dùng

| Người dùng | Việc họ làm |
|---|---|
| Nhân viên nhà vận hành, Trung tâm QL&ĐH, Sở | Đăng nhập và làm việc trong phạm vi tổ chức của mình |
| Hành khách | Đăng ký app, nếu có tài khoản |
| Job hệ thống | Ghi `CreatedBy` bằng tài khoản `SYSTEM` đã seed |

### 1.4 Giới hạn

Không code trong đợt này: MFA, refresh token, tài khoản máy-máy, bảng cấm hai vai trò. Kiểm tra trùng vai trò bằng điều kiện trong service.

### 1.5 Định nghĩa

RBAC là phân quyền theo vai trò: gán vai trò cho người, vai trò mang danh sách quyền.

## 2. Tài liệu viện dẫn

| Tài liệu | Dùng để |
|---|---|
| [01-iam-rbac.md](../../database/01-iam-rbac.md) | Bảng và quy tắc |
| [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md) | Bảng P0 |
| [ADR-0001](../architecture/adr/0001-pham-vi-p0.md) | Không code phần để trên giấy |

## 3. Yêu cầu

| Mã | Phát biểu | Ưu tiên | Nguồn | Cách kiểm tra |
|---|---|---|---|---|
| UP-IAM-01 | Hệ thống phải lưu một tài khoản đăng nhập với loại `STAFF`, `PASSENGER`, hoặc `SERVICE`. | P0 | 01 §4.1 | Test |
| UP-IAM-02 | Hệ thống phải từ chối đăng nhập khi mật khẩu không khớp bản băm đã lưu. | P0 | 01 §4.1 | Test |
| UP-IAM-03 | Hệ thống phải gắn nhân viên với đúng một tổ chức. `StaffId` trùng `UserAccountId`. | P0 | 01 §3, §4 | Test |
| UP-IAM-04 | Hệ thống phải chỉ cho gọi chức năng khi vai trò của người đó có quyền tương ứng. | P0 | 01 §1 | Test |
| UP-IAM-05 | Hệ thống phải giới hạn dữ liệu theo tổ chức ghi trên vai trò được gán. | P0 | 01 §2 | Test |
| UP-IAM-06 | Hệ thống phải có sẵn tài khoản `SYSTEM` với định danh seed cố định để mọi cột `CreatedBy` hợp lệ. | P0 | 01 §3 | Xem xét seed |
| UP-IAM-07 | Hệ thống phải xác thực thiết bị quẹt bằng chứng chỉ, không bằng tài khoản người dùng. | P0 | 01 §1, domain 02 | Xem xét |

### 3.1 Dữ liệu

| Bảng | Đọc hay ghi | P0 |
|---|---|---|
| `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole` | Ghi | Có |
| MFA, refresh token, service client, role conflict | — | Giấy |

### 3.2 Thuộc tính chất lượng

Định danh đăng nhập chuẩn hóa được, và được phép đổi. Định danh đó không phải khóa chính.

## 4. Kiểm tra

| Mã | Việc làm | Kết quả đúng |
|---|---|---|
| UP-IAM-02 | Đăng nhập sai mật khẩu | Bị từ chối |
| UP-IAM-04 | Nhân viên không có quyền duyệt bù trừ gọi API duyệt | Bị từ chối |
| UP-IAM-05 | Nhân viên tổ chức A đọc dữ liệu tổ chức B | Không thấy dữ liệu B |

## 5. Phụ lục

### 5.1 Giả định chưa chốt

Không có câu hỏi Q1–Q10 nào thuộc riêng phần đăng nhập. Thiếu quy tắc thì hỏi, không tự thêm.

### 5.2 Ngoài phạm vi

Đăng nhập nhiều bước. Token làm mới. Tài khoản đối tác máy-máy.
