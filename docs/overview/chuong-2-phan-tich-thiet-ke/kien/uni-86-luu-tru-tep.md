Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: Phiếu đặc tả và kế hoạch công việc lưu và xem tệp (`.vibe/UNI-86/SPECS.md`, `.vibe/UNI-86/PLAN.md`), đặc tả phần bù trừ (`docs/specs/kien/srs-08-bu-tru.md` UP-CLR-29), giao diện giữa ba module (`docs/specs/architecture/03-giao-dien-module.md`)

# Chương 2 — Phân tích và thiết kế việc lưu và xem ảnh, tài liệu tải lên

Chương này nêu các yêu cầu, các quyết định của người phụ trách, thiết kế ba luồng (xem, xem bằng địa chỉ có chữ ký, tải lên), dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bốn nhóm người dùng thao tác với tệp: hành khách (chủ hồ sơ), nhân viên duyệt định danh và quyền ưu tiên, kế toán nhà vận hành, và cán bộ lập hoặc duyệt kỳ bù trừ.

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Xem nhanh | Ảnh và tài liệu mở lại gần như tức thì; các ảnh của một hồ sơ hiện cùng lúc, mỗi ảnh có khung và trạng thái đang tải ngay từ đầu | Nhân viên duyệt, kế toán, cán bộ kỳ | [1] |
| Tải lên nhanh | Chọn nhiều tệp một lần, tải song song, có thanh tiến trình thật thay cho vòng quay | Hành khách, kế toán, cán bộ kỳ | [1] |
| Giữ nghiệp vụ | Giữ quyền xem tệp, giới hạn 5 MB và 5 tệp, định dạng cho phép, kiểm chữ ký tệp và mã băm SHA-256 | Mọi tác nhân | [1][2] |
| Chọn kho lưu | Chọn Supabase hoặc Cloudinary bằng một biến cấu hình | Người triển khai | [1] |
| Giữ lược đồ | Không đổi bảng, cột hay khóa lưu trữ | Nhóm phát triển | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Các quyết định sau do người phụ trách trả lời trong phiếu đặc tả; chương này chỉ chép lại.

Mục tiêu tốc độ là "càng nhanh càng tốt", không đặt ngưỡng cứng; hiệu quả được kiểm bằng cấu trúc (một chặng, song song, tiêu đề cache, ảnh nén) và bằng số đo trước và sau do người dùng gửi [1].

Ban đầu người phụ trách giữ Supabase và không đổi sang Cloudflare R2 trong hạn 20/11/2026 [1]. Ngày 12/11/2026 hướng đổi sang Cloudinary được duyệt cùng thư viện chính thức của dịch vụ này; mọi tệp, cả ảnh lẫn tài liệu, có thể nằm ở Cloudinary; dữ liệu cũ trên Supabase không chuyển; hai lớp kho cùng tồn tại và được chọn bằng một biến cấu hình, lớp Supabase còn lại làm phương án lùi [1].

Ảnh căn cước luôn đi qua máy chủ: máy chủ kiểm quyền mỗi lần, truyền dần ảnh từ kho xuống trình duyệt, và trình duyệt giữ ảnh riêng tối đa 300 giây [1]. Bằng chứng sao kê, văn bản quyết định và minh chứng quyền ưu tiên nhận một địa chỉ có chữ ký, sau khi máy chủ đã kiểm quyền, rồi tải thẳng từ kho [1]. Ảnh thẻ cứng hiện chỉ được lưu song song; chưa có điểm nào phục vụ xem lại ảnh này qua máy chủ [2].

Tải lên vẫn đi qua máy chủ để giữ việc kiểm chữ ký tệp, cỡ tệp, số tệp và mã băm SHA-256 [1]. Trình duyệt nén mọi ảnh JPEG và PNG trước khi gửi; PDF, DOCX, XLSX, CSV giữ nguyên; mã băm trong cơ sở dữ liệu là của tệp đã nén, bản gốc không được giữ [1].

Thời gian chờ kho là 10 giây khi đọc và 30 giây khi ghi, đọc từ cấu hình [1]. Địa chỉ có chữ ký sống 300 giây với Supabase. Với Cloudinary gói Free, địa chỉ ký không hết hạn thật; thời điểm hết hạn trả về chỉ là gợi ý thời gian dùng lại cho giao diện [1][3].

Người phụ trách không thêm công việc nền giữ cho dự án gói Free hoạt động [1].

Ví dụ có số. Một kế toán mở bằng chứng của một sao kê. Máy chủ kiểm quyền theo tổ chức rồi trả địa chỉ có chữ ký kèm thời điểm hết hạn bằng giờ hiện tại cộng 300 giây [1][2]. Giao diện dùng lại địa chỉ này cho tới 30 giây trước thời điểm hết hạn; ca kiểm thử gọi hai lần liên tiếp thì lần hai không gọi máy chủ, và gọi lại sau 280 giây thì phải xin địa chỉ mới [2][3]. Tệp lớn hơn 5 MB bị từ chối; một tệp ảnh hợp lệ nhỏ được nhận và mã băm lưu trong cơ sở dữ liệu bằng mã băm của chính các byte đã gửi [4][2].

Công việc không đụng tới tiền, đơn giá hay phân bổ doanh thu, nên không có số liệu bắt buộc của dự án để trích [1].

## 2.3. Luồng xử lý

Mối nối giữa nghiệp vụ và kho là một giao diện kho lưu chung. Mọi dịch vụ nghiệp vụ gọi qua giao diện này, nên đổi kho không đụng tới logic nghiệp vụ [3]. Hai bản cài là kho Supabase và kho Cloudinary; biến cấu hình chọn bản nào được tạo lúc khởi động [3]. Trong cấu hình mẫu và Docker, giá trị mặc định là Cloudinary; trong mã Java, khi biến hoàn toàn vắng mặt thì lớp Supabase được bật, để kiểm thử và chạy ngoài Docker không đòi khóa Cloudinary [1][2].

Luồng 1, xem ảnh căn cước:

1. Người xem mở hồ sơ; trình duyệt gửi yêu cầu kèm phiên đăng nhập [3].
2. Máy chủ kiểm quyền: nhân viên duyệt định danh hoặc chủ hồ sơ [1].
3. Máy chủ lấy ảnh từ kho và truyền dần xuống trình duyệt, kèm tiêu đề cho phép trình duyệt giữ ảnh riêng 300 giây [1][3].

Luồng 2, xem bằng chứng sao kê, văn bản quyết định hoặc minh chứng quyền ưu tiên:

1. Trình duyệt xin địa chỉ xem; máy chủ kiểm quyền như điểm tải xuống tương ứng [3].
2. Máy chủ trả địa chỉ và thời điểm hết hạn [3].
3. Trình duyệt tải thẳng từ kho; ảnh hiện bằng thẻ ảnh, PDF và CSV được tải rồi hiện [3].
4. Nếu địa chỉ có chữ ký lỗi, giao diện quay về đường qua máy chủ [3].

Bốn điểm xem mới giữ nguyên quy tắc quyền của điểm tải xuống tương ứng: sao kê theo tổ chức của người xem [4], văn bản quyết định (tệp chưa gắn vào quyết định chỉ người tải lên thấy [2]), minh chứng quyền ưu tiên cho nhân viên duyệt, và cho chủ hồ sơ [3].

Luồng 3, tải lên:

1. Trình duyệt nén ảnh rồi gửi bằng một yêu cầu cho biết phần trăm đã gửi [3].
2. Máy chủ kiểm quyền, chữ ký tệp, cỡ, số tệp; tính mã băm [1][3].
3. Máy chủ lưu song song các ảnh của một lần nộp; kiểm chữ ký của mọi ảnh được làm trước khi lưu ảnh nào [2][3].
4. Nếu một ảnh lỗi khi lưu, máy chủ xóa các ảnh đã lưu của lần nộp đó, và cả khóa của ảnh lỗi, vì khóa được sinh trước khi ghi [2][3].

Trên kho Cloudinary, mọi tệp đặt loại phát yêu cầu xác thực; JPEG và PNG lưu dạng ảnh, tệp khác lưu dạng tài nguyên thô; loại tệp suy ra từ đuôi của khóa lưu trữ nên không cần thêm cột [3]. Địa chỉ ký được sinh cục bộ bằng khóa bí mật của tài khoản, không gọi dịch vụ [3].

Giao diện tải lên dùng một thành phần chung gửi nhiều tệp song song, với một thanh tiến trình cho mỗi tệp (phần trăm đã gửi, rồi trạng thái đang lưu vào kho) và một nơi giữ giới hạn 5 tệp, 5 MB [3][4]. Hộp chọn tệp của trình duyệt không đặt được số tệp tối đa, nên trang nhận các tệp đầu vừa giới hạn và báo một thông báo gộp cho phần bị bỏ [3].

## 2.4. Dữ liệu liên quan

Công việc không thêm và không đổi bảng, cột hay khóa lưu trữ; không có mục nào phải ghi vào nhật ký thay đổi thiết kế [1]. Các dữ kiện sau chỉ được đọc như trước.

- Hồ sơ định danh giữ khóa lưu trữ và mã băm của ảnh mặt trước và mặt sau căn cước [1].
- Minh chứng quyền ưu tiên giữ khóa lưu trữ của từng tệp [1].
- Bằng chứng đính kèm giữ khóa lưu trữ; một bảng chung cho tệp của sao kê và tệp của người duyệt kỳ, và đúng một trong hai bên (sao kê hoặc kỳ) được đặt cho mỗi dòng [1].
- Yêu cầu thẻ cứng giữ khóa của ba ảnh: hai mặt căn cước và chân dung [1].

Một hồ sơ hoặc một sao kê có nhiều tệp, mỗi tệp thuộc một hồ sơ hoặc một sao kê [1][4].

## 2.5. Điểm chưa chốt

Bảng sau gom các điểm đang chờ người quyết hoặc chưa kiểm chứng.

| Điểm | Ghi chú | Người quyết |
|---|---|---|
| Minh chứng quyền ưu tiên nhận địa chỉ ký không hết hạn thật trên Cloudinary | Ai có đường dẫn xem được tới khi tệp bị xóa, nên ảnh căn cước vẫn đi qua máy chủ. Câu hỏi: giấy tờ minh chứng có là dữ liệu cá nhân cần đi qua máy chủ không. Người dùng chưa trả lời; đề xuất là chấp nhận ở phạm vi demo [1][5] | Người phụ trách và Bảo |
| Ảnh căn cước chưa có giá trị nhận diện phiên bản (ETag) | Quyết định ban đầu có nhắc ETag nhưng mã chỉ có tiêu đề giữ riêng; hết hạn thì tải lại cả ảnh. Đề xuất là bỏ khỏi đặc tả [1][5] | Người phụ trách |
| Thư viện HTTP của ba lời gọi dịch vụ ngoài | Thêm thư viện Cloudinary kéo theo Apache HttpClient 5; các lời gọi tới dịch vụ gợi ý AI, nhận dạng giấy tờ bằng Gemini và ZaloPay có thể chuyển sang thư viện này. Phương án: giữ nguyên rồi kiểm tay, hoặc ép dùng thư viện của JDK; đề xuất là ép [1][5] | Người phụ trách |
| PDF bị chặn phát trên gói Free của Cloudinary | Chủ tài khoản phải bật mục phát PDF và ZIP trong phần bảo mật [1][6] | Chủ tài khoản |
| Số tệp kiểm ở máy chủ trước khi lưu | Hai yêu cầu gửi đồng thời có thể cùng qua; giao diện đã chặn việc chọn quá giới hạn [3] | Chưa có người quyết |
| Dự án Supabase gói Free tạm dừng sau một tuần không dùng | Chưa có biện pháp trong mã; lần gọi đầu sau thời gian nghỉ có thể chờ lâu [1][7] | Người triển khai |
| Mạng Docker kẹt 15 đến 17 giây mỗi lần gửi tệp | Nguyên nhân chưa kiểm chứng; đổi kho chưa chắc khắc phục [1] | Người phụ trách (đo ngoài và trong Docker) |
| Kho được nêu trong tài liệu thiết kế | Thiết kế dữ liệu và đặc tả phần bù trừ nêu Supabase Storage là nơi lưu; quyết định ngày 12/11/2026 đặt Cloudinary làm mặc định. Hai văn bản này chưa được sửa theo quyết định [4][1] | Người phụ trách |

**Kết đoạn.** Chương này nêu năm yêu cầu, các quy tắc và quyết định kèm ví dụ có số, ba luồng xử lý, dữ liệu liên quan và tám điểm chưa chốt.

## Tài liệu tham chiếu

[1] Phiếu đặc tả công việc lưu và xem ảnh, tài liệu tải lên, mục 4 (bảng câu hỏi và các câu trả lời của người phụ trách, 12/11/2026), mục 2 (ngoài phạm vi) và mục 3 (dữ liệu). (`.vibe/UNI-86/SPECS.md`)

[2] Phiếu đặc tả công việc lưu và xem ảnh, tài liệu tải lên, mục 6 (đối chiếu spec), và bảng ca kiểm thử của công việc này, các ca về quyền xem sao kê, tệp quyết định, ảnh căn cước, kiểm chữ ký, kích thước 5 MB và bộ nhớ đệm địa chỉ ký. (`.vibe/UNI-86/SPECS.md`, `.vibe/UNI-86/TEST.md`)

[3] Kế hoạch triển khai công việc lưu và xem tệp, các mục về kho lưu, điểm cấp địa chỉ ký, giao diện tải lên và kho Cloudinary. (`.vibe/UNI-86/PLAN.md`)

[4] Đặc tả yêu cầu phần Chia doanh thu và duyệt, yêu cầu UP-CLR-29 (bằng chứng đính kèm khi từ chối sao kê), sửa 04/11/2026. (`docs/specs/kien/srs-08-bu-tru.md`)

[5] Báo cáo đánh giá vòng 1 của công việc lưu và xem tệp, các phát hiện cần người quyết về minh chứng quyền ưu tiên, thư viện HTTP và ETag. (`.vibe/UNI-86/REVIEW.md`)

[6] Cloudinary, tài liệu "Developer onboarding FAQ: account security", trích trong phiếu đặc tả; phiếu không ghi ngày truy cập. (https://cloudinary.com/documentation/developer_onboarding_faq_account_security)

[7] Supabase, trang bảng giá, dòng "Free projects are paused after 1 week of inactivity", trích trong phiếu đặc tả; phiếu không ghi ngày truy cập. (https://supabase.com/pricing)
