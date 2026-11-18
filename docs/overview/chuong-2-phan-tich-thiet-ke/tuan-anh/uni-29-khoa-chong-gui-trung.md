Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-29
Nguồn tham chiếu: Đặc tả Nền tảng hệ thống, thiết kế cơ sở dữ liệu nhóm Hệ thống nền mục 4.3, bảng câu hỏi nghiệp vụ và kế hoạch triển khai của chức năng (`.vibe/UNI-29/SPECS.md`, `.vibe/UNI-29/PLAN.md`)

# Chương 2 — Phân tích và thiết kế khóa chống gửi trùng

Phần này liệt kê yêu cầu, quy tắc, thứ tự xử lý một lần gọi, dữ liệu được lưu và các điểm chưa chốt của khóa chống gửi trùng.

## 2.1. Tác nhân và yêu cầu

Chức năng không có người dùng trực tiếp. Người gọi là các chức năng bán vé của máy chủ (tạo đơn, thanh toán), hoặc một hệ thống ngoài không đăng nhập, ví dụ thiết bị đọc thẻ [4].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-PLT-01 | Lưu khóa cho lệnh tạo đơn và lệnh thanh toán | Chức năng bán vé | [1] |
| UP-SALE-05 | Cùng khóa, cùng nội dung: trả kết quả lần đầu, không chạy lại | Chức năng bán vé | [2] |
| Xung đột | Cùng khóa khác nội dung, hoặc lần đầu còn đang chạy: mã 409 | Chức năng bán vé | [3][4] |
| Lệnh lỗi | Lần đầu lỗi thì khóa không còn; gửi lại cùng khóa chạy lại từ đầu | Chức năng bán vé | [4] |
| Hạn khóa | Khóa hết hạn sau 7 ngày | Chức năng bán vé | [4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Khóa là một mã do ứng dụng khách tự sinh và gửi kèm lệnh. Lần đầu máy chủ xử lý lệnh và lưu kết quả cùng mã. Lần sau gặp lại mã, máy chủ trả đúng kết quả đã lưu và không xử lý lại [3].

Hai lệnh cùng khóa phải có cùng nội dung. Hệ thống so sánh dấu vân tay của lệnh (request hash): chuỗi nối các trường nghiệp vụ như tài khoản và số tiền theo thứ tự cố định, sau đó băm bằng SHA-256 thành 64 ký tự thập lục phân. Cách này không phụ thuộc vào việc ứng dụng sắp xếp các trường JSON thế nào [3][4].

Khóa quá 7 ngày kể từ lúc tạo thì coi như chưa có. Giờ hiện tại phải sau thời điểm hết hạn thì khóa mới hết hiệu lực; đúng thời điểm hết hạn khóa vẫn còn [4][5].

Ví dụ lấy từ kiểm thử. Ví A có 600.000 đồng. Lệnh thanh toán 500.000 đồng với khóa K1 được xử lý, số dư còn 100.000 đồng. Cùng người dùng gửi lại cùng lệnh với khóa K1: hệ thống trả kết quả lần đầu, số dư vẫn 100.000 đồng và chỉ có một dòng ghi nợ trong sổ cái. Gửi cùng khóa nhưng số tiền 400.000 đồng thì nhận mã 409 và không có gì thay đổi [6].

## 2.3. Khóa lưu và quyền sở hữu

Khóa lưu trong cơ sở dữ liệu ghép từ ba đoạn: loại lệnh, mã người dùng đang đăng nhập (hoặc chữ SYSTEM nếu người gọi là hệ thống), và khóa của ứng dụng khách. Vì có mã người dùng trong khóa lưu, hai người dùng gửi cùng một mã không đụng nhau và không lấy được kết quả của nhau [4].

Khóa của ứng dụng khách không được rỗng và dài tối đa 70 ký tự. Giới hạn này có nguồn từ phép cộng: loại lệnh dài nhất 12 ký tự, một dấu phân cách, mã người dùng 36 ký tự, một dấu phân cách và khóa khách 70 ký tự, tổng 120 ký tự, bằng độ dài cột lưu [3][4].

## 2.4. Luồng xử lý

Một lần gọi đi qua bốn bước, tất cả nằm trong cùng một giao dịch với phần việc của người gọi [4].

1. Hệ thống ghép khóa lưu. Nếu khóa khách rỗng hoặc quá 70 ký tự, hệ thống trả lỗi 400 và không chạy phần việc. [4]
2. Hệ thống xin một khóa tư vấn (advisory lock) của PostgreSQL gắn với giao dịch. Nếu không xin được, nghĩa là một lần gửi khác cùng khóa đang chạy, hệ thống trả mã 409 ngay. [4]
3. Hệ thống tìm dòng của khóa. Nếu dòng còn hạn và dấu vân tay khác, trả mã 409. Nếu dòng còn hạn và đã hoàn thành, trả kết quả đã lưu và đánh dấu đây là bản lặp. Nếu dòng quá 7 ngày, coi như không có. [4]
4. Hệ thống ghi dòng ở trạng thái đang xử lý, chạy phần việc của người gọi, rồi ghi trạng thái hoàn thành cùng mã phản hồi và nội dung phản hồi. [4]

Nếu phần việc lỗi, cả giao dịch hoàn tác, dòng khóa biến mất cùng các thay đổi khác. Vì vậy gửi lại cùng khóa được chạy lại từ đầu, và không có dòng nào kẹt ở trạng thái đang xử lý. Người gọi quyết định lỗi nào hoàn tác; nếu người gọi bắt lỗi rồi vẫn xác nhận giao dịch thì dòng đang xử lý còn lại, và điều này được ghi trong chú thích mã nguồn [4][5].

## 2.5. Dữ liệu liên quan

Mỗi lệnh đã xử lý để lại một dòng gồm: khóa lưu (duy nhất trong toàn hệ thống), người dùng gọi (có thể rỗng), dấu vân tay của lệnh, trạng thái, mã phản hồi, nội dung phản hồi để trả lại khi gặp bản lặp, thời điểm tạo và thời điểm hết hạn [3]. Một người dùng có nhiều dòng khóa, mỗi dòng thuộc một người dùng hoặc không thuộc ai khi người gọi là hệ thống [3]. Bảng này nằm riêng, không chia phân vùng, vì ràng buộc duy nhất của PostgreSQL chỉ bảo đảm trong từng phân vùng [3].

Trạng thái "thất bại" có trong thiết kế bảng nhưng không được ghi, vì lỗi hoàn tác cả dòng khóa [5]. Việc dọn dòng quá hạn đã thiết kế, chưa xây dựng [3].

## 2.6. Điểm chưa chốt

Nhóm chưa xác nhận sáu quyết định thiết kế của kế hoạch, trong đó có việc dùng khóa tư vấn thay cho chờ khóa chính để lần gửi thứ hai nhận 409 ngay, vì lần chờ khóa chính buộc lần gửi sau đợi lần đầu xong [5]. Hai chỗ chống trùng riêng của ví (nạp ví theo mã giao dịch cổng thanh toán, giữ cước theo chuyến đi) chưa chuyển sang bảng này; việc đó thuộc phần bán vé và Spec không nêu thời điểm [4].

**Kết đoạn.** Phần này nêu yêu cầu, quy tắc với ví dụ 500.000 đồng, khóa lưu và quyền sở hữu, bốn bước xử lý, dữ liệu lưu và các điểm chưa chốt của khóa chống gửi trùng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Nền tảng hệ thống, mục 3, yêu cầu UP-PLT-01. (docs/specs/shared/srs-11-nen-tang.md)
[2] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-05. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[3] Thiết kế cơ sở dữ liệu nhóm 11, Hệ thống nền, mục 4.3 và mục 4 của tệp tổng quan. (docs/database/11-system-audit.md, docs/database/README.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng khóa chống gửi trùng, các câu trả lời của người phụ trách ngày 29/10/2026. (.vibe/UNI-29/SPECS.md)
[5] Kế hoạch triển khai của chức năng, mục 3 (các quyết định thiết kế). (.vibe/UNI-29/PLAN.md)
[6] Báo cáo chạy kiểm thử ngày 29/10/2026, ca thứ nhất, thứ hai và thứ ba của bảng kịch bản. (.vibe/UNI-29/TEST.md)
