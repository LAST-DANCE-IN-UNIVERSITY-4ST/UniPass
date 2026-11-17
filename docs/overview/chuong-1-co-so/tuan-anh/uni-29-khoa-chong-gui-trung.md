Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: Đặc tả Nền tảng hệ thống (UP-PLT-01), Đặc tả Bán vé (UP-SALE-05), thiết kế cơ sở dữ liệu nhóm Hệ thống nền mục 4.3, bảng câu hỏi nghiệp vụ của chức năng (`.vibe/UNI-29/SPECS.md`)

# Chương 1 — Khóa chống gửi trùng cho lệnh tạo đơn và thanh toán

Phần này mô tả sự cố trừ tiền hai lần khi ứng dụng gửi lại một lệnh, quy tắc của hệ thống để chặn sự cố đó, các mục tiêu của chức năng và phạm vi đã làm.

## 1.1. Bài toán

Ứng dụng của hành khách gửi lệnh thanh toán lên máy chủ qua mạng điện thoại. Khi mạng chậm hoặc ngắt giữa chừng, ứng dụng không biết lệnh đã được xử lý hay chưa, nên gửi lại. Người dùng cũng có thể bấm nút thanh toán hai lần liên tiếp. Nếu máy chủ coi mỗi lần gửi là một lệnh mới thì ví bị trừ tiền hai lần, hoặc một hành khách có hai đơn vé giống nhau [3].

Chức năng này giải quyết sự cố đó bằng một khóa chống gửi trùng (idempotency key): ứng dụng gắn một mã vào mỗi lệnh, và máy chủ nhận ra lệnh đã xử lý khi gặp lại mã đó. Yêu cầu của hệ thống là lệnh tạo đơn và lệnh thanh toán đều có khóa này, và gửi lại cùng khóa thì không tạo thêm đơn, không trừ tiền lần nữa [1][2].

## 1.2. Căn cứ pháp lý và quy định

Chức năng không dựa vào văn bản pháp luật. Căn cứ là hai yêu cầu của đặc tả và các quyết định thiết kế đã được người phụ trách trả lời.

Bảng 1.1. Quy tắc của khóa chống gửi trùng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Lưu khóa | Hệ thống lưu khóa cho lệnh tạo đơn và lệnh thanh toán | [1] |
| Gửi lại cùng khóa | Không tạo thêm đơn, không trừ tiền lần nữa; trả lại kết quả của lần đầu | [2][3] |
| Cùng khóa, khác nội dung | Bị từ chối bằng mã 409 (xung đột) | [3] |
| Lần đầu còn đang chạy | Lần gửi thứ hai nhận mã 409 ngay, không chờ | [4] |
| Lần đầu lỗi (ví dụ thiếu số dư) | Khóa không còn; gửi lại cùng khóa thì xử lý lại từ đầu | [4] |
| Thời hạn khóa | 7 ngày; khóa quá hạn coi như chưa có | [4] |
| Độ dài khóa của ứng dụng | Tối đa 70 ký tự, để khóa lưu không vượt 120 ký tự của cột lưu | [3][4] |
| Hai người dùng cùng mã | Hai lệnh độc lập, không nhận kết quả của nhau | [4] |

Ca kiểm tra đã chốt trong đặc tả: gọi thanh toán hai lần cùng khóa thì chỉ trừ tiền một lần [2].

## 1.3. Mục tiêu của chức năng

1. Gửi lại cùng khóa và cùng nội dung thì nhận kết quả lần đầu và không trừ tiền lần nữa (mục 2.2 và 3.3).
2. Cùng khóa nhưng nội dung khác, hoặc lần đầu còn đang chạy, thì bị từ chối ngay bằng mã 409 (mục 2.2 và 3.3).
3. Lệnh lỗi không để lại dấu vết, nên gửi lại cùng khóa được xử lý lại (mục 2.4 và 3.3).
4. Hai người dùng cùng mã không nhìn thấy kết quả của nhau (mục 2.3 và 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: dịch vụ khóa chống gửi trùng dùng chung cho các chức năng bán vé, chạy trong một giao dịch (transaction) cùng phần việc của người gọi [4].

Đã thiết kế nhưng chưa xây dựng: tiến trình dọn các dòng khóa quá hạn [3]; việc nối dịch vụ vào lệnh tạo đơn và thanh toán vé thật, vì hai lệnh đó thuộc phần bán vé chưa làm [4].

Điểm này chưa được chốt: hai chỗ chống trùng riêng của ví (nạp ví theo mã giao dịch của cổng thanh toán, giữ cước theo chuyến đi) có chuyển sang dịch vụ này hay không. Spec không nêu phần này.

**Kết đoạn.** Phần này nêu sự cố trừ tiền hai lần, tám quy tắc của khóa chống gửi trùng, bốn mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Nền tảng hệ thống, mục 3, yêu cầu UP-PLT-01. (docs/specs/shared/srs-11-nen-tang.md)
[2] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-05 và bảng ca kiểm tra mục 4. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[3] Thiết kế cơ sở dữ liệu nhóm 11, Hệ thống nền, mục 4.3 (bảng khóa chống gửi trùng). (docs/database/11-system-audit.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng khóa chống gửi trùng, các câu trả lời của người phụ trách ngày 29/10/2026. (.vibe/UNI-29/SPECS.md)
