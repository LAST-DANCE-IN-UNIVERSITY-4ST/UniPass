# Căn cứ hệ thống AFC — QĐ 3680/QĐ-UBND

Đọc ngày 17/10/2026 từ file PDF Kiên gửi (bản tải từ LuatVietnam, có dấu "Hiệu lực: Đã biết"). Bản PDF bị cắt mất phần cuối bên phải nhiều dòng. Mục dưới chỉ ghi ý đọc được trọn. Chỗ nào chữ bị cắt thì ghi "(bị cắt)". **Cập nhật 16/11/2026 (UNI-90):** người vận hành dán toàn văn Quyết định và Quy định, nên các chỗ "(bị cắt)" đã được điền lại theo bản đầy đủ. Hai chỗ điền là Điều 13.1.c ("phân tích") và Điều 19.1 ("tập trung"). Chữ ký: Phó Chủ tịch Nguyễn Mạnh Quyền.

## 1. Văn bản

| Mục | Giá trị |
|---|---|
| Số | 3680/QĐ-UBND |
| Ngày | 16/07/2024 (đầu trang 1). QĐ 3316 viện dẫn đúng ngày này. Một số báo ghi 18/07/2024, không khớp bản gốc |
| Cơ quan | UBND thành phố Hà Nội |
| Tên | Ban hành Quy định về việc quản lý và hướng dẫn áp dụng các tiêu chuẩn kỹ thuật cho hệ thống thu soát vé tự động (AFC) liên thông dùng trong giao thông công cộng trên địa bàn thành phố Hà Nội |
| Hiệu lực | Từ ngày ký. Thay thế QĐ 3978/QĐ-UBND ngày 13/08/2015 (Điều 2) |
| Đề nghị | Sở Giao thông vận tải, Tờ trình 363 ngày 12/04/2024 và Văn bản 4319/SGTVT-QLCLCTGT ngày 11/07/2024 |
| Người ký | KT. Chủ tịch, Phó Chủ tịch. Nguyễn Mạnh Quyền (toàn văn bản đã đọc 16/11/2026) |

Bản Quy định kèm theo có 4 chương, 20 điều.

## 2. Những điều liên quan đến UniPass

| Điều | Nội dung | Dùng cho |
|---|---|---|
| 2.2 | Hệ thống liên thông, liên kết nhiều chủ thể (Nhà nước, đơn vị vận hành, nhà cung cấp dịch vụ, người sử dụng), quản lý tập trung. Cho phép trích xuất báo cáo theo yêu cầu của cơ quan quản lý Nhà nước **và các đơn vị vận hành** | Sao kê cho nhà vận hành xem và xác nhận (srs-08 UP-CLR-13, 19) |
| 2.8 | Thanh toán liên kết với tài khoản giao thông. Mỗi thẻ vé liên thông có một tài khoản | Domain 05 |
| 3.7 | FMC: Fare Management Center — **Trung tâm quản trị vé** | Thuật ngữ trong báo cáo |
| 4 | Kiến trúc 5 cấp. Cấp 1 dạng thức thanh toán, Cấp 2 thiết bị đầu cuối, Cấp 3 ga/đề-pô/trạm/tuyến, Cấp 4 công ty vận hành, **Cấp 5 trung tâm thanh toán bù trừ FMC**: quản lý tập trung toàn bộ dữ liệu, thanh toán bù trừ, quản lý dạng thức, an toàn thông tin. Cấp 4 và Cấp 5 tuân thủ ISO/IEC 24014-1 | Chương kiến trúc của báo cáo |
| 4 (sau hình 1) | Cơ quan quản lý Nhà nước có thẩm quyền quản lý AFC thu thập toàn bộ dữ liệu, **khởi tạo, xử lý phân bổ doanh thu giữa các đơn vị vận hành**, làm việc với ngân hàng. Mọi giao dịch Cấp 1–Cấp 2 đi qua Cấp 3, Cấp 4 lên Cấp 5 | Module Chia nằm ở Cấp 5 |
| 10.1 | Thu thập dữ liệu giao dịch **theo chu kỳ**. Dữ liệu phải chuyển tiếp và lưu tại Cấp 5, truy vết được thời gian và địa điểm phát sinh | `tblTapEvent`, `tblRide` |
| 10.2–10.3 | Dữ liệu quan trọng lưu tối thiểu hai địa điểm cách biệt, sao lưu tối thiểu một tuần một lần | Ngoài phạm vi code, nêu trong báo cáo |
| 12.1.c | Hệ thống AFC tối thiểu đáp ứng an toàn hệ thống thông tin **cấp độ 3** theo TCVN 11930:2017 | Báo cáo phần an toàn |
| 12.4 | Kiểm soát truy cập: các lớp người dùng có quyền khác nhau trên tài nguyên. Phân quyền theo TCVN ISO/IEC 27002:2020 | RBAC (srs-01 UP-IAM-04, 05) |
| 12.8.a | Có phương án quản lý tài khoản đặc quyền | `SYS_ADMIN` toàn hệ thống và `ORG_ADMIN` theo tổ chức, không kiêm vai trò duyệt tiền (srs-01 UP-IAM-15, 19, 20) |
| 12.8.c | Phân quyền truy cập, quản trị, sử dụng tài nguyên khác nhau theo người hoặc nhóm người dùng | RBAC |
| 12.8.d | Xác thực đa nhân tố khi truy cập, quản trị máy chủ quan trọng | Nhân viên nhập mật khẩu và OTP qua email ở mỗi lần đăng nhập (srs-01 UP-IAM-21). Bắt OTP lại riêng cho từng thao tác nhạy cảm vẫn để trên giấy. Chế độ demo `AUTH_STAFF_LOGIN_OTP_ENABLED=false` bỏ OTP đăng nhập và **lệch** điều này, chỉ dùng để trình diễn (UNI-76) |
| 12.8.đ | **Vô hiệu hóa tài khoản nếu đăng nhập sai nhiều lần** vượt quy định. Văn bản không ghi số lần | srs-01 UP-IAM-12: 5 lần, 15 phút (Q20) |
| 12.8.e | Giới hạn số kết nối đồng thời | Mỗi nhân viên một phiên còn hiệu lực (srs-01 UP-IAM-23, `tblUserSession`) |
| 13.1.c | FMC quản lý thanh toán bù trừ: thu thập, tổng hợp, phân tích và thanh toán bù trừ giữa các đơn vị cung cấp dịch vụ và cơ quan quản lý Nhà nước | Module Chia |
| 13.1.đ | FMC quản lý các quy định, chính sách của hệ thống AFC, thay đổi chính sách khi cơ quan có thẩm quyền yêu cầu | `FormulaVersion` |
| 13.3.b | Phần mềm FMC đáp ứng TCVN 12849:2020 (ISO/IEC/IEEE 29119:2013) về kiểm thử phần mềm | Chương kiểm thử của báo cáo |
| 14 | Chủ thể: đơn vị quản trị hệ thống, các đơn vị vận hành (buýt, BRT, đường sắt đô thị…), đơn vị cung ứng dịch vụ, hành khách | Người dùng trong srs-01 |
| 15 | AFC liên thông do **một cơ quan quản lý Nhà nước có thẩm quyền** quản lý và vận hành. Khoản 4: hệ thống thanh toán giao dịch quản lý doanh thu toàn hệ thống đa phương thức và **phân tích bù trừ doanh thu để phân chia chính xác cho từng tuyến, từng đơn vị vận hành** | Phân bổ theo tuyến (srs-08 UP-CLR-03, 12) |
| 19.1 | Sở Giao thông vận tải quản lý nhà nước toàn bộ AFC liên thông. **Trung tâm quản lý và điều hành giao thông thành phố tổ chức vận hành Trung tâm (phòng) thanh toán bù trừ, thực hiện thanh toán tập trung với các đơn vị vận hành** các hệ thống AFC | Vai trò `CLEARING_CENTER`, `CLEARING_OPERATOR` |
| 19.2–19.4 | Sở Thông tin và Truyền thông, Sở Khoa học và Công nghệ thẩm định thiết kế. Sở Nội vụ thẩm định tổ chức bộ máy | Chỉ nêu trong báo cáo |

QĐ 3680 (2024) giao Sở Giao thông vận tải. QĐ 3316 (2025) giao các việc về giá vé cho Sở Xây dựng (Điều 3). Trong thiết kế, `REGULATOR` là Sở Giao thông Vận tải (từ 04/11/2026, UNI-73; trước đó là Sở Xây dựng), theo QĐ 3316 là văn bản mới hơn.

## 3. Đối chiếu với note Q/A

| Câu trong note | QĐ 3680 có nói không | Kết luận |
|---|---|---|
| FMC là hệ thống Cấp 5 và do một đơn vị vận hành | Có. Điều 4 (Cấp 5) và Điều 19.1 | Dùng được trong báo cáo |
| "Điều 19": Trung tâm QL&ĐH giao thông vận hành trung tâm thanh toán bù trừ | Có. Điều 19.1 | Dùng được |
| Trung tâm QL&ĐH trực thuộc "Sở GTVT / Sở Xây dựng" | 3680 chỉ ghi Sở Giao thông vận tải | Ghi đúng tên trong từng văn bản |
| FMC là "Trung tâm thanh toán bù trừ" | Điều 3 định nghĩa FMC là "Trung tâm quản trị vé". Điều 4 gọi Cấp 5 là "Trung tâm thanh toán bù trừ FMC" | Báo cáo dùng cả hai, ghi định nghĩa Điều 3 |
| Chốt sổ theo tháng tài chính, lúc 00:00 ngày đầu tháng | **Không.** Điều 10.1 chỉ nói thu thập "theo chu kỳ" | Không viện dẫn 3680 cho mốc 00:00. Kỳ tháng của UniPass là quyết định thiết kế (Q14) |
| Báo cáo trình Sở Xây dựng, Sở Tài chính, UBND duyệt | **Không.** 3680 không có quy trình duyệt | Hai cấp duyệt là quyết định thiết kế (Q15), không viện dẫn 3680 |
| Công thức DTi | Không. Công thức nằm ở QĐ 3316 Phụ lục I mục 3.4 | Xem [can-cu-qd-3316.md](can-cu-qd-3316.md) §2.7 |
