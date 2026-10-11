# Module CHIA & DUYỆT — tiền ra

| Mục | Giá trị |
|---|---|
| Người phụ trách | Kiên |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/04-kien.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Module này nhận tiền từ module Thu và số liệu đi lại từ module Đo. Rồi nó chia tiền cho từng tuyến, gom thành sao kê từng tổ chức, và cho hai cấp duyệt ([08 §6](../../database/08-revenue-clearing.md)).

- Vé thời gian chia theo DTi. Trọng số là số nguyên milli-VND. Làm tròn xuống từng dòng, phần dư cho dòng có phần lẻ lớn nhất. Tổng dòng bằng giá vé ([08 §4.4](../../database/08-revenue-clearing.md)).
- Vé lượt ghi thẳng cho tuyến đã đi (UP-CLR-02).
- Sao kê: phải trả ròng = doanh thu + trợ giá − tiền mặt đã thu − khấu trừ ([08 §4.10](../../database/08-revenue-clearing.md)).
- Duyệt: Trung tâm QL&ĐH rồi Sở Xây dựng. Người lập kỳ không được duyệt kỳ đó ([08 §4.12](../../database/08-revenue-clearing.md)).

Đăng nhập và phân quyền nằm ở module này. Quyền duyệt, quyền chạy kỳ, và phạm vi «chỉ thấy sao kê của tổ chức mình» là quy tắc của bù trừ ([08 §8](../../database/08-revenue-clearing.md)).

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-01-dang-nhap.md](srs-01-dang-nhap.md) | Tài khoản, nhân viên, vai trò, quyền, phạm vi tổ chức | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| [srs-08-bu-tru.md](srs-08-bu-tru.md) | Phân bổ DTi, kỳ, dòng kỳ, sao kê, duyệt | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) |

Căn cứ công thức: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md) §2.7.

## 3. Bảng P0 (12)

| Nhóm | Bảng |
|---|---|
| Đăng nhập | `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole` |
| Bù trừ | `tblPassAllocation`, `tblPassAllocationLine`, `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval` |

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `AuthZ` | Cả nhóm |

| Dùng | Của ai |
|---|---|
| `SalesQuery` (giá đã trả, tiền mặt), `FareWeightRate` | Bảo |
| `RideQuery`, `NetworkQuery` | Tuấn Anh |

Kiên cũng đọc migration của phần AI để giữ UP-AI-05: bảng tiền không có khóa ngoại sang AI ([srs-10a](../bao/srs-10a-goi-y-ve.md)).

## 5. Phần khó của module

- Chia DTi với làm tròn phần dư lớn nhất, ổn định khi bằng nhau (UP-CLR-03..05).
- Máy trạng thái của kỳ: `DRAFT → CALCULATED → PENDING_APPROVAL → APPROVED`, bị từ chối thì về `DRAFT` ([08 §4.8](../../database/08-revenue-clearing.md)).
- Sau khi duyệt không sửa số. Điều chỉnh là một kỳ mới (UP-CLR-08).
- Người lập không tự duyệt. Bước 2 chỉ duyệt khi bước 1 đã duyệt (UP-CLR-06, 07).
- Kiểm tra quyền và phạm vi tổ chức cho mọi API (UP-IAM-04, 05).

## 6. Màn hình

| Màn hình | Người dùng |
|---|---|
| Đăng nhập nhân viên | Mọi nhân viên |
| Chốt kỳ | Người lập kỳ |
| Sao kê theo tổ chức, tổng dòng bằng giá vé | Người lập, người duyệt, kế toán nhà vận hành |
| Duyệt hoặc từ chối | Trung tâm QL&ĐH, Sở Xây dựng |

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Vé 300.000đ, trọng số metro 651.200 và buýt 250.800 | 216.585 + 83.415 = 300.000 | [00 §5](../../database/00-danh-gia-va-pham-vi.md) |
| Người lập bấm duyệt | Bị từ chối | [srs-08](srs-08-bu-tru.md) UP-CLR-07 |
| Nhân viên không có quyền duyệt gọi API duyệt | Bị từ chối | [srs-01](srs-01-dang-nhap.md) UP-IAM-04 |

Kiên nối kịch bản chạy hết đường demo: đăng ký → mua vé → quẹt → chốt kỳ → hai người duyệt → tổng dòng bằng giá vé. Mỗi người viết đoạn của module mình.

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed vai trò, quyền, tài khoản `SYSTEM`. Đăng nhập. Hàm chia DTi và bài 216.585 |
| 16–22/10 | `AuthZ` cho cả nhóm. Máy trạng thái của kỳ. API duyệt hai cấp |
| 23–29/10 | Kỳ đọc chuyến và tiền mặt qua giao diện. Gom sao kê |
| 30/10–06/11 | Màn hình đăng nhập, chốt kỳ, sao kê, duyệt |
| 07–13/11 | Nối kịch bản demo cùng nhóm. Viết `04-kien.md` |
| 14–20/11 | Chạy lại bài kiểm tra bù trừ. Cố định số liệu demo |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q2 | Cửa sổ vé dài hạn | |
| Q5 | Vé thời gian không đi lần nào, tiền thuộc về ai | |
| Q8 | Quên quẹt ra thì `b` của vé thời gian | |
| Q11 | Demo có dòng vé lượt và tiền mặt không | |
| Q12 | Seed có mấy tổ chức | |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | |

## 10. Ngoài phạm vi

MFA, refresh token, tài khoản máy-máy. Vé miễn phí theo tháng, quỹ vé không đi, lịch chốt kỳ, khấu trừ, chi trả ngân hàng.
