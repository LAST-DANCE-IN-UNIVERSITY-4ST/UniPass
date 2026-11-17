Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, thiết kế cơ sở dữ liệu phần tài khoản và ví (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`)

# Chương 2 — Phân tích và thiết kế sổ cái và nạp ví

Phần này nêu yêu cầu, quy tắc ghi sổ và nạp ví, quy tắc dòng đảo và kiểm tra số dư, kiểm quyền, dữ liệu thử, luồng xử lý, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng sổ cái và nạp ví

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-WAL-01 | Nạp ví: một dòng thanh toán, một dòng sổ nạp tiền cộng vào ví và số dư mới, trong một giao dịch | Hành khách | [1] |
| UP-WAL-08 | Sổ chỉ ghi thêm; sai thì ghi dòng đảo | Hệ thống, các chức năng ghi sổ về sau | [1][2] |
| Kiểm tra số dư | Hàm so số dư với tổng sổ | Kiểm toán, các chức năng khác | [3] |
| Quyền nạp | Chỉ chủ tài khoản được nạp và xem số dư | Hành khách | [3] |
| Dữ liệu thử | Ba hành khách thử cho module Thu | Nhóm phát triển | [3] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Mọi dòng sổ đều đi qua một nơi ghi duy nhất: nạp tiền, dòng đảo, và về sau giữ cước, hoàn phần thừa, trừ cước [3]. Trong một giao dịch, nơi ghi này làm bốn việc theo thứ tự [3].

1. Tạo dòng số dư (0 đ, hạn mức 0 đ) nếu tài khoản chưa có.
2. Cộng hoặc trừ số tiền bằng một câu lệnh duy nhất và lấy lại số dư mới. Điều kiện của câu lệnh chặn số dư vượt giới hạn số nguyên và chặn số dư xuống dưới mức âm của hạn mức thấu chi.
3. Thêm dòng sổ mang số dư mới, giờ ghi theo đồng hồ và ngày nghiệp vụ theo giờ Việt Nam.
4. Gắn dòng sổ vừa ghi vào dòng số dư.

Hai lần nạp đồng thời xếp hàng ở bước 2 nên không mất tiền, và lỗi ở bước nào cũng hủy cả giao dịch, kể cả số dư [3].

Nạp ví kiểm lần lượt: người gọi đã đăng nhập; tài khoản tồn tại (nếu không, lỗi 404); người gọi là chủ tài khoản (nếu không, lỗi 403); ví đang hoạt động (nếu không, lỗi 422) [3][4]. Sau đó hệ thống thêm một dòng thanh toán đã thành công, ghi sổ, rồi gắn dòng sổ lên dòng thanh toán [3]. Số tiền nạp là số nguyên lớn hơn 0; số thực bị từ chối bằng lỗi 400; không có giới hạn tối thiểu hay tối đa vì người phụ trách muốn tránh phụ thuộc vào chính sách của bên thứ ba [3].

Quy tắc dòng đảo [3][5]:

- mọi loại dòng sổ đều đảo được, trừ chính dòng đảo;
- mỗi dòng chỉ đảo một lần; hai yêu cầu đồng thời xếp hàng nhờ khóa dòng số dư;
- dòng đảo mang cùng nguồn với dòng gốc, ngược hướng, cùng số tiền;
- đảo làm số dư xuống dưới hạn mức thì bị từ chối;
- lý do đảo được ghi vào nhật ký nghiệp vụ.

Hàm kiểm tra số dư trả số dư, tổng sổ, kết luận khớp hay lệch và chênh lệch (số dư trừ tổng sổ). Khi lệch, hệ thống ghi một dòng nhật ký mức lỗi [3][5].

Kiểm quyền nạp có hai lớp: người gọi có quyền nạp ví (vai trò hành khách hoặc nhân viên vận hành), rồi phải là chủ tài khoản. Quyền được kiểm lại ở mỗi yêu cầu, nên gỡ vai trò thì ngừng nạp được ngay. Xem số dư chỉ kiểm chủ tài khoản vì chưa có quyền đọc ví [3][5].

Ví dụ có số, dùng dữ liệu của kiểm thử. Ví nạp 100.000 đ, giữ cước 12.000 đ, hoàn phần thừa 4.200 đ. Số dư sau mỗi bước lần lượt là 100.000 đ, 88.000 đ, 92.200 đ, và tổng sổ cũng là 92.200 đ nên số dư khớp [5].

## 2.3. Luồng xử lý

Một lần nạp ví đi theo các bước sau [3].

1. Hành khách gửi số tiền nạp, và có thể kèm khóa chống nạp lặp.
2. Hệ thống kiểm đăng nhập, quyền nạp, sự tồn tại và quyền sở hữu của tài khoản, và trạng thái ví, theo thứ tự ở mục 2.2.
3. Hệ thống thêm một dòng thanh toán đã thành công cho khoản nạp. Khóa chống nạp lặp, nếu có, được ghi lại nhưng chưa chặn nạp trùng.
4. Hệ thống ghi sổ qua nơi ghi duy nhất và cập nhật số dư.
5. Hệ thống gắn dòng sổ lên dòng thanh toán rồi trả số dư mới cùng mã dòng sổ.

Nếu một bước lỗi, giao dịch bị hủy và không có dòng thanh toán, dòng sổ hay thay đổi số dư nào [3].

## 2.4. Dữ liệu liên quan

Mỗi tài khoản đi lại có tối đa một dòng số dư ghi số dư hiện tại, hạn mức thấu chi và dòng sổ cuối cùng [2][3]. Một tài khoản có nhiều dòng sổ, mỗi dòng thuộc một tài khoản. Mỗi dòng sổ có đúng một nguồn: một dòng thanh toán hoặc một chuyến đi [3]. Một dòng đảo trỏ về dòng gốc và mang cùng nguồn [3].

Mỗi lần nạp tạo một dòng thanh toán thuộc mục đích nạp ví, qua cổng thanh toán, hướng vào, trạng thái thành công, số tiền bằng số nạp [3]. Dòng thanh toán được phép sửa để gắn dòng sổ; sổ thì không [3].

Dữ liệu thử gồm ba hành khách. Hành khách thứ nhất có ví hoạt động và số dư 0 đ. Hành khách thứ hai có ví hoạt động, số dư 100.000 đ, kèm dòng thanh toán và dòng sổ khớp. Hành khách thứ ba có ví bị khóa [3]. Dữ liệu này chạy khi bật cấu hình dành cho môi trường phát triển, không nằm trong bản cập nhật cơ sở dữ liệu, và chạy lại không tạo trùng [3].

## 2.5. Điểm chưa chốt

Thứ tự lỗi 404 trước 403 làm lộ việc một mã ví có tồn tại với người lạ thử mã. Quyết định này chờ người duyệt xác nhận [5][6].

Tràn số báo lỗi số tiền không hợp lệ, và dòng đảo có ba lỗi riêng (không tìm thấy dòng, đã đảo, không đảo được). Tên và mã lỗi này do kế hoạch triển khai chọn và chờ xác nhận [6].

Xem số dư của ví hoạt động chưa nạp lần nào trả lỗi 404 vì chưa có dòng số dư; đề xuất là tạo dòng số dư lúc tạo tài khoản đi lại [3].

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu của sổ cái và nạp ví, quy tắc ghi sổ, nạp ví, dòng đảo và kiểm quyền cùng một ví dụ có số, năm bước của lần nạp, dữ liệu liên quan và ba điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-01 và UP-WAL-08 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.2 và 4.5 (`docs/database/05-account-wallet.md`).
[3] Bản đặc tả nhiệm vụ sổ cái và nạp ví đã được duyệt ngày 28/10/2026, mục 1 đến 3 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-26/SPECS.md`).
[4] Kế hoạch triển khai nhiệm vụ sổ cái và nạp ví, mục 4, quyết định về thứ tự kiểm tra (`.vibe/UNI-26/PLAN.md`).
[5] Bản ghi kiểm thử của nhiệm vụ sổ cái và nạp ví, các ca về nạp, dòng đảo, kiểm tra số dư và kiểm quyền, kết quả ngày 28/10/2026 (`.vibe/UNI-26/TEST.md`).
[6] Kế hoạch triển khai nhiệm vụ sổ cái và nạp ví, mục 4, các quyết định thiết kế chờ người duyệt xác nhận (`.vibe/UNI-26/PLAN.md`).
