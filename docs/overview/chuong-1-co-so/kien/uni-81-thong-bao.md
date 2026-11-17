Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: đặc tả chức năng thông báo và các câu trả lời của người dùng (`.vibe/UNI-81/SPECS.md`); thiết kế cơ sở dữ liệu miền khiếu nại, thông báo, báo cáo (`docs/database/09-dispute-notification-report.md`); thiết kế bù trừ doanh thu (`docs/database/08-revenue-clearing.md`); thiết kế kiểm toán hệ thống (`docs/database/11-system-audit.md`); đặc tả bù trừ (`docs/specs/kien/srs-08-bu-tru.md`); giao diện giữa các module (`docs/specs/architecture/03-giao-dien-module.md`)

> Lưu ý cho người dán: chức năng chưa được kết luận là khớp đặc tả. Các ca kiểm thử đều đạt, nhưng báo cáo rà soát vòng 1 còn các phát hiện chưa sửa và sáu câu hỏi nghiệp vụ quan trọng chưa có đáp án (xem chương 3). Điểm nào phụ thuộc chúng được ghi là "chưa chốt".

# Chương 1 — Chức năng thông báo cho hành khách và nhân viên

Chương này nêu vì sao hệ thống cần thông báo, các quy định mà chức năng dựa vào, mục tiêu cần kiểm tra và phạm vi đã xây dựng.

## 1.1. Bài toán

Hệ thống vé điện tử dựa trên tài khoản của UniPass phát sinh nhiều sự kiện mà người dùng cần biết ngay: chuyến đi vừa bị trừ tiền, ví vừa được nạp, hồ sơ định danh vừa được duyệt, kỳ bù trừ đang chờ chữ ký. Trước chức năng này, nút chuông trên thanh đầu trang chỉ là chỗ giữ chỗ chưa có nội dung [1]. Màn hình duyệt sao kê cũng ghi rõ không có thông báo đẩy và không gửi thư [2]. Người dùng phải mở từng màn hình để biết có việc đang chờ mình.

Chức năng thông báo thay đổi điều đó: khi một nghiệp vụ hoàn tất, hệ thống ghi một thông báo cho đúng người liên quan, hiện trên chuông và trang hộp thư, và gửi thêm thư điện tử cho một số loại thông báo. Người dùng quyết định đưa chức năng vào phạm vi mức P1 ngày 11/11/2026 [3]. Mức P1 là mức do người dùng đặt ra cho đợt này, chưa có định nghĩa trong tài liệu phạm vi gốc [3].

## 1.2. Căn cứ pháp lý và quy định

Chức năng này không dựa vào văn bản pháp luật. Các quy định trong bảng sau là quyết định thiết kế và quy tắc dự án.

Bảng 1.1. Quy định mà chức năng thông báo dựa vào

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Ba bảng dữ liệu thông báo | Mẫu thông báo, thông báo đã tạo và lựa chọn kênh của hành khách đã được thiết kế sẵn, nhưng trước chức năng này chưa được xây | [4] |
| Thời gian giữ | Thông báo được giữ 90 ngày | [5] |
| Người nhận kỳ bù trừ | Người duyệt một cấp phải đúng vai trò và đúng loại tổ chức của bước đó, và không phải người lập kỳ | [6] |
| Tiền | Tiền là số nguyên đồng; thông báo chỉ hiện số tiền đã có ở nghiệp vụ và không tính lại | [7] |
| Số tiền do AI | AI không ghi số tiền | [7] |
| Gọi giữa module | Module gọi nhau qua giao diện ở tầng dịch vụ, không đọc bảng dữ liệu của module khác | [8] |

## 1.3. Mục tiêu của chức năng

1. Tạo thông báo từ các sự kiện nghiệp vụ, trong cùng giao dịch với nghiệp vụ đó (mục 2.2 và 3.3) [10].
2. Gửi thông báo qua hai kênh làm thật: kênh trong ứng dụng và kênh thư điện tử, có thử lại khi gửi lỗi (mục 2.2 và 3.3) [9].
3. Cho hành khách chọn kênh và giờ yên tĩnh (mục 2.2 và 3.3) [10].
4. Chọn đúng người nhận, không đoán thêm người khác (mục 2.2 và 3.4) [10].
5. Hiển thị hộp thư, chuông và tín hiệu tức thời trên giao diện (mục 3.2 và 3.3) [11].
6. Xóa thông báo cũ hơn 90 ngày (mục 2.2 và 3.3) [5].

## 1.4. Phạm vi và giới hạn

Đã xây dựng:

- Hai kênh làm thật: kênh trong ứng dụng và thư điện tử. Ba kênh còn lại (đẩy lên điện thoại, tin nhắn SMS, gọi địa chỉ web của bên thứ ba) được thiết kế nhưng chưa xây dựng [9].
- Hai mươi mã thông báo: mười mã gửi hành khách (nhận hồ sơ, kết quả duyệt định danh và ưu đãi, nạp ví thành công hoặc thất bại, mua vé, hủy vé, kích hoạt vé, trừ cước chuyến đi) và mười mã gửi nhân viên (hồ sơ được nộp và các bước của kỳ bù trừ, sao kê) [10].
- Chuông trên thanh đầu trang, trang hộp thư, hộp thoại chi tiết, trang cài đặt kênh cho hành khách và luồng tín hiệu tức thời [11].

Thiết kế nhưng chưa xây dựng:

- Khiếu nại, báo cáo và bảng hàng đợi riêng của miền kiểm toán nằm ngoài đợt này; nội dung thông báo do AI viết cũng không làm [12].
- Thông báo nạp ví quá hạn chỉ phát khi có người hỏi trạng thái, vì chưa có tác vụ nền quét đơn quá hạn [13].

Điểm này chưa được chốt: người nhận thông báo hồ sơ nộp, cách hiểu "nhân viên FMC" (FMC là Trung tâm Quản lý và Điều hành giao thông), mức xem tổng kỳ của kế toán nhà vận hành, người duyệt cấp 2 còn lại, chuyến cước 0 và trạng thái tài khoản người nhận. Các câu hỏi này được nêu ở mục 2.5.

Spec không nêu khảo sát hệ thống thông báo của các hệ thống vé khác.

**Kết đoạn.** Chương 1 nêu bài toán thông báo ở mức P1, sáu quy định dự án mà chức năng dựa vào, sáu mục tiêu cần kiểm tra và phạm vi đã xây dựng cùng phần chưa xây dựng.

## Tài liệu tham chiếu

[1] Đặc tả chức năng thông báo, bảng hành vi, mục nút chuông chưa có chức năng. (`.vibe/UNI-81/SPECS.md`)

[2] Màn hình duyệt sao kê của cán bộ bù trừ, phần ghi không có thông báo đẩy và không gửi thư. (`docs/specs/kien/man-hinh-ky-duyet-sao-ke.md`)

[3] Đặc tả chức năng thông báo, câu hỏi về mâu thuẫn phạm vi và câu trả lời của người dùng ngày 11/11/2026. (`.vibe/UNI-81/SPECS.md`)

[4] Thiết kế cơ sở dữ liệu miền khiếu nại, thông báo, báo cáo, mục 4.4 đến 4.6. (`docs/database/09-dispute-notification-report.md`)

[5] Thiết kế kiểm toán hệ thống, bảng tham số thời gian giữ thông báo 90 ngày. (`docs/database/11-system-audit.md`)

[6] Thiết kế bù trừ doanh thu, mục 4.12 ràng buộc 1 và 2, và đặc tả bù trừ, yêu cầu về người duyệt từng cấp. (`docs/database/08-revenue-clearing.md`, `docs/specs/kien/srs-08-bu-tru.md`)

[7] Quy tắc nghiệp vụ đã khóa của dự án: tiền là số nguyên đồng, AI không ghi số tiền. (`CLAUDE.md`)

[8] Giao diện giữa các module, phần quy tắc gọi qua tầng dịch vụ. (`docs/specs/architecture/03-giao-dien-module.md`)

[9] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về các kênh làm thật, và thiết kế dữ liệu thông báo mục 4.4. (`.vibe/UNI-81/SPECS.md`, `docs/database/09-dispute-notification-report.md`)

[10] Đặc tả chức năng thông báo, các câu trả lời của người dùng ngày 11/11/2026 về danh sách sự kiện, người nhận và nội dung. (`.vibe/UNI-81/SPECS.md`)

[11] Đặc tả chức năng thông báo, các câu trả lời của người dùng ngày 11/11/2026 về màn hình, chi tiết thông báo và tín hiệu tức thời. (`.vibe/UNI-81/SPECS.md`)

[12] Đặc tả chức năng thông báo, mục ngoài phạm vi. (`.vibe/UNI-81/SPECS.md`)

[13] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thông báo nạp ví thất bại hoặc quá hạn. (`.vibe/UNI-81/SPECS.md`)
