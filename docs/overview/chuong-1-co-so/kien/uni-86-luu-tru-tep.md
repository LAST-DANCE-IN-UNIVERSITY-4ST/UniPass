Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: Phiếu đặc tả công việc lưu và xem tệp (`.vibe/UNI-86/SPECS.md`), thiết kế dữ liệu miền định danh (`docs/database/03-passenger-identity-entitlement.md`), miền bán vé (`docs/database/06-ticket-sales.md`), miền bù trừ doanh thu (`docs/database/08-revenue-clearing.md` §4.14), đặc tả phần bù trừ (`docs/specs/kien/srs-08-bu-tru.md` UP-CLR-29)

# Chương 1 — Cơ sở và khảo sát việc lưu và xem ảnh, tài liệu tải lên

Chương này nêu vì sao việc tải lên và xem tệp của hệ thống bị coi là chậm, các nguyên nhân tìm được, các hướng đã cân nhắc và phạm vi của công việc.

## 1.1. Bài toán

Hệ thống nhận bốn nhóm tệp. Nhóm thứ nhất là ảnh hai mặt căn cước công dân và ảnh chân dung, nộp khi xác minh danh tính và khi xin thẻ cứng. Nhóm thứ hai là ảnh minh chứng đối tượng ưu tiên. Nhóm thứ ba là tệp bằng chứng mà kế toán nhà vận hành đính kèm khi từ chối sao kê. Nhóm thứ tư là văn bản kèm quyết định phê duyệt hoặc từ chối một kỳ bù trừ [1].

Theo thiết kế dữ liệu, tệp thật không nằm trong cơ sở dữ liệu. Các bảng chỉ giữ khóa lưu trữ của tệp và mã băm để chống sửa [2][3][4]. Tệp nằm trong một kho đối tượng bên ngoài, ban đầu là Supabase Storage [5].

Người dùng báo rằng tải lên, xem và thao tác với tài liệu mất vài giây, có khi lâu hơn, và đề nghị tìm cách đưa độ trễ xuống gần như tức thì. Người phụ trách chọn mục tiêu "càng nhanh càng tốt" và không đặt ngưỡng bằng số; kết quả được so bằng số đo trước và sau khi sửa [6].

Khảo sát mã nguồn tìm ra mười một nguyên nhân, được nêu bằng lời thường trong bảng dưới đây [1].

Bảng 1.1. Nguyên nhân làm chậm việc lưu và xem tệp

| Nguyên nhân | Nơi xảy ra | Điều xảy ra | Căn cứ |
|---|---|---|---|
| 1 | Đọc tệp ở máy chủ | Máy chủ tải toàn bộ tệp từ kho vào bộ nhớ rồi mới gửi cho trình duyệt. Hai chặng nối tiếp, tệp không chảy dần về trình duyệt | [1] |
| 2 | Các điểm tải xuống | Phản hồi không có tiêu đề cache, nên mở lại cùng một ảnh là tải lại từ đầu | [1] |
| 3 | Màn xem ảnh | Ảnh được tải lần lượt từng tấm trong một vòng lặp. Hai mặt căn cước phải xếp hàng, tổng thời gian bằng tổng các ảnh | [1] |
| 4 | Xem trước tài liệu | Giao diện tải cả tệp thành một khối dữ liệu rồi mới hiện | [1] |
| 5 | Lưu một tệp | Máy chủ đọc tệp vào bộ nhớ trước khi gửi lên kho, và còn đọc tệp hai lần: một lần để băm, một lần để lưu | [1] |
| 6 | Lưu nhiều ảnh của một lần nộp | Ba ảnh của yêu cầu thẻ cứng hoặc hai ảnh căn cước được lưu nối tiếp, trong lúc giữ kết nối cơ sở dữ liệu | [1] |
| 7 | Giao diện tải lên | Chỉ form xác minh căn cước nén ảnh trước khi gửi. Các form khác gửi nguyên ảnh gốc, có thể vài MB | [1] |
| 8 | Giới hạn thời gian | Máy chủ chờ kho 30 giây khi đọc và 120 giây khi ghi trước khi báo lỗi | [1] |
| 9 | Hạ tầng | Vùng đặt của kho và nơi chạy máy chủ ảnh hưởng độ trễ mạng; hai thông tin này chưa được nêu | [1] |
| 10 | Gói miễn phí của kho | Dự án gói Free bị tạm dừng sau một tuần không hoạt động và chỉ có mạng phân phối nội dung (CDN) cơ bản | [1][7] |
| 11 | Sau khi tải lên | Giao diện tải lại cả trang, kể cả mọi dòng của kỳ bù trừ và toàn bộ mạng tuyến, rồi mới hiện tệp vừa lên | [1] |

Ngày 12/11/2026, sau khi đổi sang kho đặt ở vùng châu Á, người dùng báo vẫn chậm. Nhật ký của máy chủ cho thấy mỗi lần gửi một tệp có nội dung lên kho mất 15 đến 17 giây dù tệp chỉ khoảng 20 KB, trong khi lệnh xóa không có nội dung chỉ mất 0,15 đến 0,4 giây [6]. Sự chênh lệch này gợi ý một lỗi mạng giữa môi trường Docker và Internet hơn là lỗi của kho. Người dùng chọn kiểm tra điều đó trước, bằng cách chạy máy chủ ngoài Docker và gửi cùng một ảnh; kết quả đo chưa có [6].

## 1.2. Căn cứ pháp lý và quy định

Các quy tắc của phần lưu tệp mà công việc này giữ nguyên được gom trong bảng dưới đây; không quy tắc nào bị đổi [6].

Bảng 1.2. Quy tắc về tệp được giữ nguyên

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Nơi lưu tệp | Tệp thật nằm ngoài cơ sở dữ liệu; bảng chỉ giữ khóa lưu trữ và mã băm để chống sửa | [2][3][4] |
| Tệp bằng chứng khi từ chối sao kê | Định dạng PDF, PNG hoặc JPG, tối đa 5 MB mỗi tệp và 5 tệp mỗi sao kê; giới hạn đọc từ cấu hình | [5] |
| Mã băm | Hệ thống lưu mã băm SHA-256 của tệp vào cơ sở dữ liệu | [5] |
| Quyền xem tệp bằng chứng | Người có quyền đọc dữ liệu kỳ bù trừ, đúng phạm vi tổ chức của mình, xem và tải được tệp; kế toán Metro không tải được tệp của sao kê Transerco | [5] |
| Dữ liệu cá nhân | Số căn cước công dân là dữ liệu cá nhân theo Nghị định 13/2023/NĐ-CP, nên ảnh căn cước được xử lý như dữ liệu cá nhân | [3][8] |

## 1.3. Mục tiêu của chức năng

1. Ảnh và tài liệu hiện nhanh, mở lại gần như tức thì; các ảnh của một hồ sơ hiện cùng lúc (xem mục 3.3 của chương 3) [6].
2. Tải lên nhanh và ổn định: chọn được nhiều tệp một lần, tải song song, có thanh tiến trình thật (xem mục 3.3) [6].
3. Giữ nguyên quyền xem, giới hạn 5 MB và 5 tệp, định dạng cho phép, kiểm chữ ký tệp và mã băm SHA-256 (xem mục 3.3) [5][6].
4. Chọn được kho lưu giữa Supabase và Cloudinary bằng một biến cấu hình (xem mục 2.3 của chương 2) [6].
5. Không đổi bảng, cột hay khóa lưu trữ trong cơ sở dữ liệu (xem mục 2.4) [6].

## 1.4. Phạm vi và giới hạn

Đã xây dựng:

- Cấp địa chỉ tải có chữ ký cho bốn loại tệp: bằng chứng sao kê, văn bản quyết định, minh chứng quyền ưu tiên của nhân viên duyệt và của chủ hồ sơ [6].
- Ảnh căn cước đi qua máy chủ, truyền dần, được trình duyệt giữ riêng 300 giây [6].
- Lưu song song các ảnh của một lần nộp; nén ảnh JPEG và PNG ở trình duyệt; chọn nhiều tệp, tải song song, thanh tiến trình [6].
- Hai lớp kho (Supabase, Cloudinary) chọn bằng biến cấu hình [6].

Đã thiết kế nhưng chưa xây dựng:

- Thao tác nền giữ cho dự án gói Free không bị tạm dừng; người dùng quyết định chưa làm [6].
- Chuyển dữ liệu đã lưu trên Supabase sang Cloudinary; người dùng quyết định không chuyển [6].
- Ảnh thu nhỏ và biến đổi ảnh cho danh sách; người dùng quyết định bỏ [6].

Điểm này chưa được chốt: giấy tờ minh chứng quyền ưu tiên (hộ nghèo, giấy tờ chứng minh tuổi) có phải dữ liệu cá nhân cần đi qua máy chủ như ảnh căn cước hay không. Người dùng chưa trả lời [6].

Điểm này chưa được chốt: ảnh căn cước có cần thêm giá trị nhận diện phiên bản (ETag) để trình duyệt hỏi lại khi hết hạn giữ hay không. Người dùng chưa trả lời [6].

Công việc không đụng tới tiền, đơn giá hay phân bổ doanh thu, nên không áp dụng các số liệu bắt buộc của dự án [6].

## 1.5. Các hướng đã cân nhắc

Các hướng thay thế và nhận xét tương ứng nằm trong bảng dưới đây. Nhận xét lấy từ phiếu đặc tả, không phải kết quả đo [6].

Bảng 1.3. Các hướng đã cân nhắc

| Hướng | Nhận xét | Căn cứ |
|---|---|---|
| Trình duyệt tải thẳng lên kho rồi báo máy chủ | Máy chủ không còn kiểm chữ ký tệp, cỡ và mã băm trước khi lưu, nên bị loại | [6] |
| Dùng Redis nhận tệp rồi đẩy lên kho chạy nền | Mất tệp nếu Redis hoặc máy chủ dừng trước khi đẩy xong, trong khi ảnh căn cước và bằng chứng quyết toán cần bền; Redis mới được duyệt làm kênh tín hiệu thông báo | [6] |
| Thay Supabase bằng Cloudflare R2 | R2 miễn phí 10 GB, không tính phí băng thông; chưa được duyệt, cần đổi hạ tầng, nên hoãn | [6][9] |
| Giữ Supabase, tối ưu cách dùng, thêm Cloudinary làm kho chọn được | Hướng đã chọn | [6] |

Cloudinary là dịch vụ lưu và phát ảnh; tệp không phải ảnh được lưu dạng tài nguyên thô. Gói Free cho 25 credit mỗi tháng, mỗi credit tương ứng 1 GB lưu trữ hoặc 1 GB băng thông [10]. Gói Free chặn mặc định việc phát PDF và ZIP, nên chủ tài khoản phải bật mục cho phép phát hai loại này trong phần bảo mật [11]. Loại phát yêu cầu xác thực chỉ cho truy cập qua địa chỉ có chữ ký; trên gói Free chữ ký này không có hạn dùng thật, còn địa chỉ có thời hạn bằng token cần gói cao hơn [12]. Thư viện Java chính thức là bản 2.6.0, phát hành ngày 28/10/2026 [13].

**Kết đoạn.** Chương này nêu bài toán tải và xem tệp chậm, mười một nguyên nhân tìm được, các quy tắc về tệp được giữ nguyên, năm mục tiêu, phạm vi đã làm và chưa làm, và các hướng thay thế đã cân nhắc.

## Tài liệu tham chiếu

[1] Phiếu đặc tả công việc lưu và xem ảnh, tài liệu tải lên, mục 1.1 "Nguyên nhân chậm tìm được trong mã", 12/11/2026. (`.vibe/UNI-86/SPECS.md`)

[2] Thiết kế dữ liệu miền doanh thu và bù trừ, mục 4.14 "Bằng chứng đính kèm khi từ chối sao kê", 30/10/2026. (`docs/database/08-revenue-clearing.md`)

[3] Thiết kế dữ liệu miền hành khách, định danh và đối tượng ưu tiên, mục 4.2 "Giấy tờ định danh" và bảng rủi ro về dữ liệu cá nhân. (`docs/database/03-passenger-identity-entitlement.md`)

[4] Thiết kế dữ liệu miền bán vé, mục 4.6 "Đăng ký thẻ vật lý". (`docs/database/06-ticket-sales.md`)

[5] Đặc tả yêu cầu phần Chia doanh thu và duyệt, yêu cầu UP-CLR-29 (bằng chứng đính kèm khi từ chối sao kê), sửa 04/11/2026, và kiểm tra tương ứng ở mục 4. (`docs/specs/kien/srs-08-bu-tru.md`)

[6] Phiếu đặc tả công việc lưu và xem ảnh, tài liệu tải lên, mục 4 (bảng câu hỏi và các câu trả lời của người phụ trách, 12/11/2026) và mục 2 (ngoài phạm vi). (`.vibe/UNI-86/SPECS.md`)

[7] Supabase, trang bảng giá, dòng "Free projects are paused after 1 week of inactivity", trích trong phiếu đặc tả (câu hỏi về dự án gói Free); phiếu không ghi ngày truy cập. (https://supabase.com/pricing)

[8] Danh mục văn bản căn cứ của dự án, văn bản số 19: Nghị định 13/2023/NĐ-CP ngày 17/04/2023 về bảo vệ dữ liệu cá nhân. (`docs/database/van-ban-can-cu.md`)

[9] Cloudflare, bảng giá R2, trích trong phiếu đặc tả (câu hỏi về kho miễn phí); phiếu không ghi ngày truy cập. (https://developers.cloudflare.com/r2/pricing/)

[10] Cloudinary, tài liệu "Billing and plans", trích trong phiếu đặc tả (câu hỏi duyệt dịch vụ Cloudinary); phiếu không ghi ngày truy cập. (https://cloudinary.com/documentation/billing_and_plans)

[11] Cloudinary, tài liệu "Developer onboarding FAQ: account security", trích trong phiếu đặc tả (câu hỏi về tài liệu PDF, Word, Excel); phiếu không ghi ngày truy cập. (https://cloudinary.com/documentation/developer_onboarding_faq_account_security)

[12] Cloudinary, tài liệu "Control access to media", trích trong phiếu đặc tả (câu hỏi về quyền xem ảnh căn cước); phiếu không ghi ngày truy cập. (https://cloudinary.com/documentation/control_access_to_media)

[13] Kế hoạch triển khai công việc lưu và xem tệp, mục về thư viện Cloudinary: bản 2.6.0 là bản mới nhất trên Maven Central ngày 28/10/2026. (`.vibe/UNI-86/PLAN.md`)
