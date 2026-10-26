# Module CHIA & DUYỆT — tiền ra

| Mục | Giá trị |
|---|---|
| Người phụ trách | Kiên |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/04-kien.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Từ 26/10/2026 phần bù trừ chia đôi. Tuấn Anh giữ khâu phân bổ: chia vé thời gian theo DTi và theo tháng thành các dòng theo tuyến (`UP-CLR-03..05`, `09..11`). Module này giữ khâu sau: nhận các dòng đó qua `PassAllocation`, thêm vé lượt và tiền mặt từ Thu và Đo, gom thành sao kê từng tổ chức, và cho hai cấp duyệt ([08 §6](../../database/08-revenue-clearing.md)).

- Vé thời gian: đọc dòng phân bổ của Tuấn Anh, gom vào kỳ theo luật `WindowEnd` (UP-CLR-11, 12). Không tự chia lại.
- Vé lượt ghi thẳng cho tuyến đã đi (UP-CLR-02).
- Sao kê: phải trả ròng = doanh thu + trợ giá − tiền mặt đã thu − khấu trừ ([08 §4.10](../../database/08-revenue-clearing.md)).
- Nhà vận hành xác nhận sao kê của mình trước khi trình duyệt. Từ chối kèm lý do thì kỳ về `DRAFT` (Q16).
- Duyệt: Trung tâm QL&ĐH rồi Sở Xây dựng, hai người khác nhau. Người lập kỳ không được duyệt kỳ đó ([08 §4.12](../../database/08-revenue-clearing.md)).

Đăng nhập và phân quyền nằm ở module này. Quyền duyệt, quyền chạy kỳ, và phạm vi «chỉ thấy sao kê của tổ chức mình» là quy tắc của bù trừ ([08 §8](../../database/08-revenue-clearing.md)).

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-01-dang-nhap.md](srs-01-dang-nhap.md) | Tài khoản, nhân viên, vai trò, quyền, phạm vi tổ chức | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| [srs-08-bu-tru.md](srs-08-bu-tru.md) | Phân bổ DTi, kỳ, dòng kỳ, sao kê, duyệt | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) |

Căn cứ công thức: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md) §2.7. Căn cứ vai trò FMC và phân quyền: [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md).

## 3. Bảng P0 (13)

| Nhóm | Bảng |
|---|---|
| Đăng nhập | `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole`, `tblMfaFactor` (Q23, Q54), `tblUserSession` và `tblUserSession_ATTRIBUTES` của Spring Session JDBC (Q40, Q55, Q60). Vai trò theo loại tổ chức là hằng số trong service (Q56) |
| Bù trừ | `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval` |

`tblPassAllocation` và `tblPassAllocationLine` thuộc Tuấn Anh ([module Thu](../tuan-anh/00-module-thu.md)).

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `AuthZ` | Cả nhóm |

| Dùng | Của ai |
|---|---|
| `PassAllocation` (dòng phân bổ theo tuyến), `SalesQuery` (tiền mặt) | Tuấn Anh |
| `RideQuery`, `NetworkQuery` | Bảo |

Kiên cũng đọc migration của phần AI để giữ UP-AI-05: bảng tiền không có khóa ngoại sang AI ([srs-10a](../tuan-anh/srs-10a-goi-y-ve.md)).

## 5. Phần khó của module

- Máy trạng thái của kỳ: `DRAFT → CALCULATED → PENDING_APPROVAL → APPROVED`. Sao kê bị nhà vận hành từ chối, hoặc kỳ bị người duyệt từ chối, thì về `DRAFT` ([srs-08 §3.3](srs-08-bu-tru.md)).
- Sau khi duyệt không sửa số. Điều chỉnh là một kỳ mới (UP-CLR-08).
- Người lập không tự duyệt. Bước 2 chỉ duyệt khi bước 1 đã duyệt cùng `RunVersion`, và do người khác (UP-CLR-06, 07, 15, 16).
- Kiểm tra quyền và phạm vi tổ chức cho mọi API. Bước duyệt gắn với đúng vai trò (UP-IAM-04, 05, 10).

## 6. Màn hình

| Màn hình | Người dùng |
|---|---|
| Đăng nhập nhân viên: email và mật khẩu, rồi OTP | Mọi nhân viên |
| Đổi mật khẩu lần đầu | Nhân viên mới do admin tạo |
| Quản lý nhân viên: tạo, khóa, mở, gán vai trò | `SYS_ADMIN`, `ORG_ADMIN` |
| Đăng ký hành khách bằng email và OTP, đăng nhập hành khách | Hành khách |
| Chốt kỳ | Người lập kỳ |
| Sao kê theo tổ chức, tổng dòng bằng giá vé, số lượt và km theo tuyến | Người lập, người duyệt, kế toán nhà vận hành |
| Xác nhận hoặc từ chối sao kê, xem version cũ và lý do từ chối | Kế toán nhà vận hành |
| Quên mật khẩu bằng OTP | Mọi người dùng |
| Duyệt hoặc từ chối | Trung tâm QL&ĐH, Sở Xây dựng |

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Dòng phân bổ của vé 300.000đ (216.585 + 83.415) đi vào sao kê | Tổng dòng `PASS_PRORATA` của các tổ chức bằng tổng `AllocatedAmountVnd` | [srs-08](srs-08-bu-tru.md) UP-CLR-12 |
| Mở sao kê của bài 500.000đ | Buýt 20 lượt, 50 km. Metro 10 lượt, 40 km | [srs-08](srs-08-bu-tru.md) UP-CLR-19 |
| Trình duyệt khi còn sao kê chưa xác nhận | Bị từ chối | [srs-08](srs-08-bu-tru.md) UP-CLR-14 |
| Người lập bấm duyệt | Bị từ chối | [srs-08](srs-08-bu-tru.md) UP-CLR-07 |
| Nhân viên không có quyền duyệt gọi API duyệt | Bị từ chối | [srs-01](srs-01-dang-nhap.md) UP-IAM-04 |

Số chia (216.585 + 83.415, 209.924 + 290.076, 283.333 + 216.667) do Tuấn Anh giữ. Kiên nối kịch bản chạy hết đường demo: đăng ký → mua vé → quẹt → phân bổ → chốt kỳ → hai người duyệt → tổng dòng bằng giá vé. Mỗi người viết đoạn của module mình.

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed vai trò, quyền, tài khoản `SYSTEM`. Đăng nhập nhân viên và OTP |
| 16–22/10 | `AuthZ` cho cả nhóm. Phiên, đăng ký hành khách. Máy trạng thái của kỳ. API duyệt hai cấp |
| 23–29/10 | Kỳ đọc vé lượt (`RideQuery`), tiền mặt (`SalesQuery`) và dòng phân bổ (`PassAllocation`, bản giả đúng số đã chốt). Gom sao kê |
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
| Q12 | Seed có mấy tổ chức | 17/10/2026: năm tổ chức, xem [srs-01](srs-01-dang-nhap.md) §3.3 |
| Q27 | Tài khoản nhân viên tạo thế nào | 17/10/2026: seed lúc triển khai, không tự đăng ký. Sửa 22/10/2026 (Q37): thêm `SYS_ADMIN` và `ORG_ADMIN` tạo |
| Q28–Q34 | Mật khẩu seed, hành khách đăng ký, seed đủ vai trò, thư viện token, BCrypt, token thiết bị, phạm vi theo `tblStaff` | 17/10/2026, xem [srs-01](srs-01-dang-nhap.md) §5.1 |
| Q35 | Chỗ lưu token thiết bị (cần chủ module Đo) | |
| Q36 | Tổ chức của `SUPPORT_AGENT`, `AUDITOR` | 22/10/2026: Trung tâm QL&ĐH |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | |
| Q15 | Thêm bước Sở Tài chính | 17/10/2026: không, giữ hai cấp |
| Q16 | Nhà vận hành xác nhận sao kê | 17/10/2026: có, chặn trình duyệt |
| Q18 | Sao kê hiện sản lượng theo tuyến | 17/10/2026: có, aᵢ và bᵢ |
| Q19 | Bản gốc QĐ 3680/QĐ-UBND | 17/10/2026: đã đọc, xem [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md) |
| Q20–Q22 | Khóa đăng nhập, thời hạn phiên, seed vai trò | 17/10/2026, xem [srs-01](srs-01-dang-nhap.md) §5.1 |
| Q23 | OTP quên mật khẩu | 17/10/2026: hạn 3 phút, sai 5 lần thì hủy, gửi bằng cổng `OtpSender`. Sửa 22/10/2026 (Q39, Q54): mã vẫn trên `tblMfaFactor`, thêm mục đích và bộ đếm gửi lại |
| Q26 | Công cụ mail dev | 17/10/2026: `spring-boot-starter-mail`, không dùng Mailpit. Sửa 22/10/2026: Mailpit được duyệt làm SMTP dev, `JavaMailSender` giữ nguyên |
| Q24 | Thời hạn token | 17/10/2026: 15 phút. Thay 22/10/2026 (Q40): phiên máy chủ, nhân viên 30 phút không thao tác và tối đa 8 giờ, hành khách 30 ngày, đọc từ `.env` |
| Q25 | Thu hồi token khi đăng xuất | 17/10/2026: không thu hồi. Thay 22/10/2026 (Q40): đăng xuất thu hồi phiên ngay |
| Q37–Q45 | Admin tổ chức, OTP mỗi lần đăng nhập nhân viên, phiên, đăng ký hành khách bằng email, mật khẩu | 22/10/2026 (UNI-11), xem [srs-01](srs-01-dang-nhap.md) §5.1 |
| Q54–Q56, Q60 | OTP trên `tblMfaFactor`, phiên bằng Spring Session JDBC, vai trò theo loại tổ chức là hằng số | 22–23/10/2026, xem [srs-01](srs-01-dang-nhap.md) §5.1 |
| Q58, Q59 | Mã tổ chức seed, `StaffCode` và họ tên nhân viên seed | |
| Q44, Q46–Q53 (22/10/2026, đã trả lời, xem srs-01 §5.1) | Họ tên lúc đăng ký, ai cấp `ORG_ADMIN`, số phiên hành khách, tự đăng nhập sau đăng ký, thu hồi phiên khi đổi mật khẩu, giới hạn gửi lại OTP, email tài khoản seed, `EMAIL_OTP` cho nạp ví, độ dài tối đa mật khẩu | |

## 10. Ngoài phạm vi

MFA riêng cho từng thao tác nhạy cảm (nhân viên đã nhập OTP mỗi lần đăng nhập), refresh token, tài khoản máy-máy. Vé miễn phí theo tháng, quỹ vé không đi, lịch chốt kỳ, khấu trừ, chi trả ngân hàng.
