# Module CHIA & DUYỆT — tiền ra

| Mục | Giá trị |
|---|---|
| Người phụ trách | Kiên |
| Ngày chốt phân công | 11/10/2026 |
| Trạng thái | `DRAFT` |
| Chương báo cáo | `docs/report/04-kien.md` |
| Giao diện với module khác | [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) |

## 1. Module này làm gì trong bài toán bù trừ

Từ 26/10/2026 phần bù trừ chia đôi. Tuấn Anh giữ khâu phân bổ: chia vé thời gian theo DTi và theo tháng thành các dòng theo tuyến (`UP-CLR-03..05`, `09..11`). Module này giữ khâu sau: nhận các dòng đó qua `PassAllocation`, thêm vé lượt từ Đo, gom thành sao kê từng tổ chức, và cho hai cấp duyệt ([08 §6](../../database/08-revenue-clearing.md)). Không có dòng tiền mặt (Q11, 30/10/2026).

- Vé thời gian: đọc dòng phân bổ của Tuấn Anh, gom vào kỳ theo luật `WindowEnd` (UP-CLR-11, 12). Không tự chia lại.
- Vé lượt ghi thẳng cho tuyến đã đi, một dòng mỗi (tổ chức, tuyến, ngày) (UP-CLR-02, Q83).
- Sao kê: phải trả ròng = doanh thu + trợ giá − tiền mặt đã thu − khấu trừ ([08 §4.10](../../database/08-revenue-clearing.md)). P0: trợ giá, tiền mặt và khấu trừ đều bằng 0 (UP-CLR-18, Q11). Mỗi tổ chức bù trừ có một sao kê, kể cả khi bằng 0 (Q87).
- Nhà vận hành xác nhận sao kê của mình trước khi trình duyệt. Từ chối phải ghi lý do, có thể đính kèm tệp bằng chứng (Q94). Có sao kê bị từ chối thì kỳ đứng ở `CALCULATED` đến khi người lập tính lại (Q16, Q98).
- Trình duyệt và mỗi lượt duyệt kiểm lại `InputDataHash`; dữ liệu đầu vào đổi thì không đi tiếp (Q95).
- Sao kê quá 5 ngày không trả lời thì hệ thống tự xác nhận (`AUTO_CONFIRMED`), tính như đã xác nhận (UP-CLR-30, UNI-73).
- Từ chối (nhà vận hành hay người duyệt) phải ghi lý do và kèm ít nhất 1 tệp PDF, DOCX, XLSX, CSV, PNG, JPG (UP-CLR-33, UNI-73).
- Xem so sánh hai phiên bản và danh sách việc chờ theo vai trò (UP-CLR-31, 32, UNI-73).
- Duyệt hai cấp. Cấp 1: Trung tâm QL&ĐH, kỳ thành `LEVEL_1_APPROVED` (Q96). Cấp 2: Sở Giao thông Vận tải; kỳ có trợ giá thì thêm Sở Tài chính, hai Sở duyệt độc lập (Q93). Ai phải duyệt đọc từ `tblApprovalPolicy` (Q100). Mọi người duyệt trong một version khác nhau và khác người lập ([08 §4.12](../../database/08-revenue-clearing.md)). Người duyệt từ chối phải ghi lý do, kỳ lưu `REJECTED` và phải tính lại thành version mới (Q84). `APPROVED` khóa số, không có `FINALIZED` (Q97).
- Kỳ chỉ `MONTHLY` (Q86). Số kỳ `CLR-<PeriodStart>-<seq>`, số sao kê `<RunNo>-<mã tổ chức>-V<version>` (Q85).

Đăng nhập và phân quyền nằm ở module này. Quyền duyệt, quyền chạy kỳ, và phạm vi «chỉ thấy sao kê của tổ chức mình» là quy tắc của bù trừ ([08 §8](../../database/08-revenue-clearing.md)).

## 2. SRS và tài liệu

| SRS | Nội dung | Thiết kế bảng |
|---|---|---|
| [srs-01-dang-nhap.md](srs-01-dang-nhap.md) | Tài khoản, nhân viên, vai trò, quyền, phạm vi tổ chức | [01-iam-rbac.md](../../database/01-iam-rbac.md) |
| [srs-08-bu-tru.md](srs-08-bu-tru.md) | Phân bổ DTi, kỳ, dòng kỳ, sao kê, duyệt | [08-revenue-clearing.md](../../database/08-revenue-clearing.md) |

Căn cứ công thức: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md) §2.7. Căn cứ vai trò FMC và phân quyền: [can-cu-qd-3680.md](../../database/can-cu-qd-3680.md).

## 3. Bảng P0 (15)

| Nhóm | Bảng |
|---|---|
| Đăng nhập | `tblUserAccount`, `tblStaff`, `tblRole`, `tblPermission`, `tblRolePermission`, `tblUserRole`, `tblMfaFactor` (Q23, Q54), `tblUserSession` và `tblUserSession_ATTRIBUTES` của Spring Session JDBC (Q40, Q55, Q60). Vai trò theo loại tổ chức là hằng số trong service (Q56) |
| Bù trừ | `tblSettlementRun`, `tblSettlementLine`, `tblOperatorStatement`, `tblSettlementApproval`, `tblApprovalPolicy` (Q100), `tblStatementEvidence` (Q94). Hai bảng cuối thêm 30/10/2026 (UNI-55) |

`tblPassAllocation` và `tblPassAllocationLine` thuộc Tuấn Anh ([module Thu](../tuan-anh/00-module-thu.md)).

## 4. Giao diện

| Cung cấp | Cho ai |
|---|---|
| `AuthZ` | Cả nhóm |

| Dùng | Của ai |
|---|---|
| `PassAllocation`: đọc dòng phân bổ theo tuyến của các cửa sổ kỳ nhận, đánh dấu phân bổ đã vào kỳ (Q81) | Tuấn Anh |
| `RideQuery` (cước vé lượt theo tổ chức, tuyến, ngày), `NetworkQuery` | Bảo |

Không dùng `SalesQuery`, vì không có dòng tiền mặt (Q11).

Khi bên cung cấp chưa xong (30/10/2026, Q81, Q89–Q91):

- Kiên viết chữ ký `PassAllocation` và một bản cài tạm. Tuấn Anh viết bản thật trong task phân bổ và nhận lại bản tạm.
- Test dùng bản giả `PassAllocation` và `RideQuery`, chỉ trả số đã chốt.
- Một seeder demo, chỉ chạy khi bật biến môi trường, tạo tạm 1 tuyến buýt, 1 tuyến metro, vé trong `tblPassengerTicket`, phân bổ và dòng phân bổ của hai bài 300.000đ và 500.000đ. Seeder không ghi `tblRide`. Báo Tuấn Anh và Bảo về dữ liệu tạm này.

Đã làm ở UNI-66 (31/10/2026): chữ ký ở [03-giao-dien-module.md](../architecture/03-giao-dien-module.md) §2.1; bản tạm `TemporaryPassAllocation` và `NotConnectedRideQuery` (trả rỗng, Q3); `ClearingDemoSeeder` bật bằng `SEED_CLEARING_DEMO=true`, tạo tuyến `DEMO-BUS-01`, `DEMO-METRO-01`, một hành khách demo không tài khoản đăng nhập kèm ví `STORED_VALUE` (vé tháng bắt buộc có ví, Q15), hai vé `DEMO-CLR-300K`, `DEMO-CLR-500K` và phân bổ tháng 10/2026 của hai bài.

Kiên cũng đọc migration của phần AI để giữ UP-AI-05: bảng tiền không có khóa ngoại sang AI ([srs-10a](../tuan-anh/srs-10a-goi-y-ve.md)).

## 5. Phần khó của module

- Máy trạng thái của kỳ: `DRAFT → CALCULATED → PENDING_APPROVAL → LEVEL_1_APPROVED → APPROVED`. Sao kê bị nhà vận hành từ chối thì kỳ đứng ở `CALCULATED` (Q98). Kỳ bị người duyệt từ chối thì lưu `REJECTED`, rồi về `DRAFT` khi người lập tính lại version mới ([srs-08 §3.3](srs-08-bu-tru.md), Q84).
- Sau khi duyệt không sửa số. Điều chỉnh là một kỳ mới (UP-CLR-08).
- Người phải duyệt đọc từ `tblApprovalPolicy`, gồm điều kiện "chỉ khi có trợ giá". Cấp 2 có thể cần hai lượt duyệt độc lập. Người lập không tự duyệt, mọi người duyệt trong một version khác nhau, lượt duyệt chỉ tính trên `RunVersion` hiện tại (UP-CLR-06, 07, 15, 16, 27, 28).
- Kiểm `InputDataHash` lúc trình và trước mỗi lượt duyệt (UP-CLR-26).
- Tải lên, lưu và cấp quyền xem tệp bằng chứng; tệp không sửa được sau khi gửi (UP-CLR-29).
- Kiểm tra quyền và phạm vi tổ chức cho mọi API. Bước duyệt gắn với đúng vai trò (UP-IAM-04, 05, 10).

## 6. Màn hình

Chi tiết từng màn (route, vai trò, dữ liệu API, trạng thái, hành động, lỗi) ở [man-hinh-ky-duyet-sao-ke.md](man-hinh-ky-duyet-sao-ke.md) (UNI-73) để task màn hình dùng.

| Màn hình | Người dùng |
|---|---|
| Đăng nhập nhân viên: email và mật khẩu, rồi OTP | Mọi nhân viên |
| Đổi mật khẩu lần đầu | Nhân viên mới do admin tạo |
| Quản lý nhân viên: tạo, khóa, mở, gán vai trò | `SYS_ADMIN`, `ORG_ADMIN` |
| Đăng ký hành khách bằng email và OTP, đăng nhập hành khách | Hành khách |
| Chốt kỳ | Người lập kỳ |
| Sao kê theo tổ chức, tổng dòng bằng giá vé, số lượt và km theo tuyến | Người lập, người duyệt, kế toán nhà vận hành |
| Xác nhận hoặc từ chối sao kê, đính kèm tệp bằng chứng khi từ chối, xem version cũ, lý do và tệp | Kế toán nhà vận hành |
| Quên mật khẩu bằng OTP | Mọi người dùng |
| Duyệt hoặc từ chối | Trung tâm QL&ĐH, Sở Giao thông Vận tải, Sở Tài chính (kỳ có trợ giá) |

## 7. Bài kiểm tra bắt buộc

| Bài | Kết quả đúng | Nguồn |
|---|---|---|
| Dòng phân bổ của vé 300.000đ (216.585 + 83.415) đi vào sao kê | Tổng dòng `PASS_PRORATA` của các tổ chức bằng tổng `AllocatedAmountVnd` | [srs-08](srs-08-bu-tru.md) UP-CLR-12 |
| Mở sao kê của bài 500.000đ | Buýt 20 lượt, 50 km. Metro 10 lượt, 40 km | [srs-08](srs-08-bu-tru.md) UP-CLR-19 |
| Trình duyệt khi còn sao kê chưa xác nhận | Bị từ chối | [srs-08](srs-08-bu-tru.md) UP-CLR-14 |
| Người lập bấm duyệt | Bị từ chối | [srs-08](srs-08-bu-tru.md) UP-CLR-07 |
| Nhân viên không có quyền duyệt gọi API duyệt | Bị từ chối | [srs-01](srs-01-dang-nhap.md) UP-IAM-04 |
| Kỳ có trợ giá, chỉ Sở Giao thông Vận tải duyệt cấp 2 (unit test hàm "ai phải duyệt") | Chưa `APPROVED`, còn chờ Sở Tài chính | [srs-08](srs-08-bu-tru.md) UP-CLR-28 |

Số chia (216.585 + 83.415, 209.924 + 290.076, 283.333 + 216.667) do Tuấn Anh giữ. Kiên nối kịch bản chạy hết đường demo: đăng ký → mua vé → quẹt → phân bổ → chốt kỳ → hai người duyệt → tổng dòng bằng giá vé. Mỗi người viết đoạn của module mình.

## 8. Lịch

| Tuần | Việc |
|---|---|
| 09–15/10 | Migration bảng của mình. Seed vai trò, quyền, tài khoản `SYSTEM`. Đăng nhập nhân viên và OTP |
| 16–22/10 | `AuthZ` cho cả nhóm. Phiên, đăng ký hành khách. Máy trạng thái của kỳ. API duyệt hai cấp |
| 23–29/10 | Kỳ đọc vé lượt (`RideQuery`) và dòng phân bổ (`PassAllocation`, bản giả đúng số đã chốt). Gom sao kê. Tiền mặt bỏ (Q11) |
| 30/10–06/11 | Màn hình đăng nhập, chốt kỳ, sao kê, duyệt |
| 07–13/11 | Nối kịch bản demo cùng nhóm. Viết `04-kien.md` |
| 14–20/11 | Chạy lại bài kiểm tra bù trừ. Cố định số liệu demo |

## 9. Câu hỏi còn mở

| Mã | Câu hỏi | Trả lời |
|---|---|---|
| Q2 | Cửa sổ vé dài hạn | Theo [srs-08](srs-08-bu-tru.md) §5.1: vé dài hạn ngoài phạm vi sản phẩm. Nếu sau này bán, đề xuất dùng luật Q14 |
| Q5 | Vé thời gian không đi lần nào, tiền thuộc về ai | |
| Q8 | Quên quẹt ra thì `b` của vé thời gian | |
| Q11 | Demo có dòng vé lượt và tiền mặt không | 28/10/2026 (UNI-27 Q10): có vé lượt trả bằng ví. 30/10/2026 (UNI-55): "Bỏ không làm dòng tiền mặt" |
| Q12 | Seed có mấy tổ chức | 17/10/2026: năm tổ chức, xem [srs-01](srs-01-dang-nhap.md) §3.3 |
| Q27 | Tài khoản nhân viên tạo thế nào | 17/10/2026: seed lúc triển khai, không tự đăng ký. Sửa 22/10/2026 (Q37): thêm `SYS_ADMIN` và `ORG_ADMIN` tạo |
| Q28–Q34 | Mật khẩu seed, hành khách đăng ký, seed đủ vai trò, thư viện token, BCrypt, token thiết bị, phạm vi theo `tblStaff` | 17/10/2026, xem [srs-01](srs-01-dang-nhap.md) §5.1 |
| Q35 | Chỗ lưu token thiết bị (cần chủ module Đo) | |
| Q36 | Tổ chức của `SUPPORT_AGENT`, `AUDITOR` | 22/10/2026: Trung tâm QL&ĐH |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | 30/10/2026 (UNI-55): "duyệt" viết cứng. Đổi cùng ngày bằng Q100: đưa `tblApprovalPolicy` vào P0 |
| Q81–Q91 | Đánh dấu phân bổ đã vào kỳ, `InputDataHash`, cách gom vé lượt, từ chối khi duyệt, mẫu số kỳ và sao kê, kỳ tháng, tổ chức có sao kê, kỳ điều chỉnh, dữ liệu demo tạm | 30/10/2026 (UNI-55), xem [srs-08](srs-08-bu-tru.md) §5.1 |
| Q93–Q100 | Sở Tài chính cùng duyệt cấp 2 khi có trợ giá, tệp bằng chứng, kiểm hash khi trình và duyệt, `LEVEL_1_APPROVED`, không `FINALIZED`, kỳ giữ `CALCULATED` khi có tranh chấp, giữ cột trạng thái, cấu hình người duyệt | 30/10/2026 (UNI-55), xem [srs-08](srs-08-bu-tru.md) §5.1 |
| Q101 | Lượt duyệt phát hiện `InputDataHash` lệch thì kỳ đi đâu | 30/10/2026 (UNI-55): hệ thống tự chuyển kỳ sang `REJECTED`, lý do "dữ liệu đầu vào đã đổi" |
| Q15 | Thêm bước Sở Tài chính | 17/10/2026: không, giữ hai cấp. Bổ sung 30/10/2026 (Q93): vẫn hai cấp, Sở Tài chính cùng duyệt cấp 2 khi kỳ có trợ giá |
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
| Q58, Q59 | Mã tổ chức seed, `StaffCode` và họ tên nhân viên seed | 23/10/2026 (UNI-13 Q58, Q59b): mã tổ chức `FMC`, `SXD`, `STC`, `TRANSERCO`, `METRO`, tên chính thức. `StaffCode` = `<mã tổ chức>-NNN`, `FullName` theo chức danh kèm tên tổ chức. Xem [srs-01](srs-01-dang-nhap.md) §5.1 | **Đổi 04/11/2026 (UNI-73, Q102 của srs-08): mã `SXD` thành `SGTVT`, mã nhân viên `SGTVT-00n`, email `sgtvt.*`.**
| Q44, Q46–Q53 (22/10/2026, đã trả lời, xem srs-01 §5.1) | Họ tên lúc đăng ký, ai cấp `ORG_ADMIN`, số phiên hành khách, tự đăng nhập sau đăng ký, thu hồi phiên khi đổi mật khẩu, giới hạn gửi lại OTP, email tài khoản seed, `EMAIL_OTP` cho nạp ví, độ dài tối đa mật khẩu | |

## 10. Ngoài phạm vi

MFA riêng cho từng thao tác nhạy cảm (nhân viên đã nhập OTP mỗi lần đăng nhập), refresh token, tài khoản máy-máy. Vé miễn phí theo tháng, quỹ vé không đi, lịch chốt kỳ, khấu trừ, chi trả ngân hàng. Dòng tiền mặt `CASH_OFFSET` (Q11). Kỳ điều chỉnh `ADJUSTMENT` (Q88). Kỳ `DAILY` (Q86). Màn quản trị `tblApprovalPolicy` (Q100d). Tính trợ giá vé miễn phí thật (UP-CLR-18): nhánh Sở Tài chính có code và unit test nhưng demo không chạy. Xử lý tranh chấp domain 09.
