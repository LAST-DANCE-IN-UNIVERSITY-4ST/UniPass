Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: Đặc tả nhiệm vụ trang chính sách [.vibe/UNI-49/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-49/PLAN.md]; Quyết định 3316/QĐ-UBND [docs/database/can-cu-qd-3316.md]; Quy tắc nghiệp vụ đã khóa của dự án [CLAUDE.md]

# Chương 2 — Phân tích và thiết kế trang chính sách và quy định

Chương này nêu các yêu cầu của người đọc, quy tắc hiển thị kèm các số ví dụ, cách trang mở thẻ theo địa chỉ, dữ liệu nội dung và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Người đọc là hành khách, nhân viên hoặc khách chưa đăng nhập. Trang không phân biệt người xem và không cần đăng nhập, nên cả ba nhóm thấy cùng nội dung [1].

Bảng 2.1. Yêu cầu chức năng của trang chính sách

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Mở trang | Mở từ liên kết "Chính sách và quy định" dưới form đăng nhập hoặc ở bước đầu của form đăng ký | Khách, hành khách, nhân viên | [1] |
| Đọc bốn thẻ | Liên thông, giá vé, miễn giảm, quy định; mỗi khối có dòng nguồn văn bản; trang có dòng "Cập nhật 29/10/2026" | Khách, hành khách, nhân viên | [1] |
| Đổi ngôn ngữ | Đổi giữa tiếng Việt và tiếng Anh; số hiệu văn bản giữ nguyên | Khách, hành khách, nhân viên | [1] |
| Chân trang | Hiện thông tin liên hệ gồm số điện thoại 0123456789 và email fmc@unipass.vn do người phụ trách cung cấp, không ghi địa chỉ và không có mạng xã hội; có các liên kết, danh sách văn bản áp dụng trỏ tới thẻ quy định, và nút lên đầu trang | Khách, hành khách, nhân viên | [1][2] |

Yêu cầu về hệ thống:
- Trang công khai, không qua bước kiểm tra phiên đăng nhập, dựng sẵn khi biên dịch [3].
- Chữ có đủ hai từ điển vi và en; màu chỉ lấy từ bộ màu của hệ thống thiết kế; dùng được trên màn hình rộng 360 đến 440 pixel và từ 1024 pixel trở lên [1].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Trang chỉ để đọc: không có ô đồng ý điều khoản và không ghi gì vào cơ sở dữ liệu. Bảng lưu sự đồng ý của hành khách nằm ngoài danh sách bảng của đợt này [1][4].

Trang không tính cước ở trình duyệt. Mọi số tiền là chữ trích từ văn bản nằm trong từ điển; trang không gọi máy chủ [1][5].

Các số ví dụ trên trang là số có sẵn trong Quyết định 3316/QĐ-UBND [6]. Đi metro tuyến 2A từ ga 1 đến ga 2 thanh toán điện tử là 8.595 đồng; từ ga 1 đến ga 12 là 18.625 đồng [6]. Đi xe buýt 1 km thanh toán điện tử là 3.450 đồng, bằng tiền mặt là 4.000 đồng [6]. Công thức tạo ra các số này là giá mở cửa cộng cự ly nhân giá mỗi km, trong đó xe buýt có giá mở cửa 3.000 đồng và 450 đồng mỗi km [7].

Quy tắc giữ và hoàn cước xe buýt: lên xe tạm giữ cước đến cuối tuyến, xuống xe hoàn phần chênh lệch, quên quẹt xuống thì không hoàn [4][5].

Người cao tuổi được miễn vé từ đủ 60 tuổi [8].

Nhân viên chỉ có một phiên đăng nhập; hành khách giữ phiên tối đa 30 ngày và không giới hạn số phiên [9].

## 2.3. Luồng xử lý

Cách trang mở thẻ theo địa chỉ [1]:
1. Khi trang được tải, và mỗi lần phần sau dấu thăng của địa chỉ đổi, trang đọc phần đó.
2. Nếu phần đó là tên một thẻ (liên thông, giá vé, miễn giảm, quy định), trang mở thẻ ấy và cuộn tới vùng thẻ.
3. Các liên kết văn bản ở chân trang là liên kết thường trỏ tới thẻ quy định, nên khi đang ở trang chính sách, trình duyệt báo sự kiện đổi địa chỉ và trang đổi thẻ.

Luồng của người đọc: khách ở màn đăng nhập hoặc đăng ký bấm liên kết, mở trang ở thẻ đầu tiên, chuyển thẻ khi cần, và quay lại đăng nhập bằng liên kết ở đầu trang [1].

Không có sơ đồ nào được vẽ cho trang này, nên các bước trên được viết thẳng từ đặc tả.

## 2.4. Dữ liệu liên quan

Trang không đọc và không ghi cơ sở dữ liệu [1]. Nội dung gồm 4 thẻ và 12 khối; mỗi khối giữ một tiêu đề, danh sách câu và một nguồn, và khối vé lượt có thêm bảng ví dụ giá [3]. Phần chữ nằm trong hai từ điển vi và en, còn tệp nội dung chỉ giữ các khóa tham chiếu, nên sửa một quy định chỉ cần sửa chữ trong từ điển [3].

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: khối miễn cước xe buýt trong Vành đai 1. Đặc tả nhiệm vụ viết rằng lên xe buýt tại điểm dừng trong Vành đai 1 thì được miễn cước từ 01/07/2026 đến 30/06/2027, trừ xe buýt du lịch [1]. Quy tắc đã khóa của dự án, cập nhật ngày 16/11/2026, đòi cả điểm lên xe và điểm xuống xe cùng nằm trong Vành đai 1, theo Nghị quyết 68/2026/NQ-HĐND, Điều 8 khoản 1 [10]. Người phụ trách cần quyết định có sửa chữ trên trang hay không.

Điểm này chưa được chốt: tên cơ quan duyệt cấp hai của chia doanh thu. Đặc tả nhiệm vụ nêu Sở Xây dựng, còn quy tắc đã khóa của dự án ghi Sở Giao thông Vận tải từ ngày 04/11/2026 [1][10]. Người phụ trách cần quyết định tên hiển thị trên trang và ở liên kết ngoài của chân trang.

**Kết đoạn.** Mục 2.1 đến 2.5 nêu yêu cầu của người đọc, các quy tắc kèm bốn số ví dụ giá, cách trang mở thẻ theo địa chỉ, cấu trúc nội dung và hai điểm chưa chốt về Vành đai 1 và tên cơ quan duyệt.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ trang chính sách, mục 1 (nội dung nhóm A đến E) và mục 4 (câu hỏi đã duyệt ngày 29/10/2026). (.vibe/UNI-49/SPECS.md)
[2] Đặc tả nhiệm vụ trang chính sách, mục 4, câu hỏi về cột liên hệ, liên kết, mạng xã hội và địa chỉ, kèm câu trả lời. (.vibe/UNI-49/SPECS.md)
[3] Kế hoạch cài đặt trang chính sách, mục về thành phần, dữ liệu nội dung và trang. (.vibe/UNI-49/PLAN.md)
[4] Đánh giá và phạm vi cơ sở dữ liệu, mục 1 (tạm giữ và hoàn cước) và mục 3 (danh sách bảng). (docs/database/00-danh-gia-va-pham-vi.md)
[5] Đặc tả nhiệm vụ trang chính sách, mục 4, câu hỏi về nguồn số tiền trên trang và câu trả lời, và mục 1.2 (giao diện không tự tính cước). (.vibe/UNI-49/SPECS.md)
[6] Quyết định 3316/QĐ-UBND, bảng giá lượt xe buýt và metro tuyến 2A điện tử. (docs/database/can-cu-qd-3316.md, mục 2.3 và 4.1)
[7] Quyết định 3316/QĐ-UBND, công thức vé lượt. (docs/database/can-cu-qd-3316.md, mục 2.3)
[8] Quyết định 3316/QĐ-UBND, đối tượng miễn vé. (docs/database/can-cu-qd-3316.md, mục 2.5)
[9] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-23 và UP-IAM-24. (docs/specs/kien/srs-01-dang-nhap.md)
[10] Quy tắc nghiệp vụ đã khóa của dự án UniPass, mục Locked business rules (Vành đai 1, cơ quan duyệt cấp hai). (CLAUDE.md)
