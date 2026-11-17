Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: Phiếu đặc tả công việc lưu và xem tệp, mục 6 (`.vibe/UNI-86/SPECS.md`), kế hoạch triển khai (`.vibe/UNI-86/PLAN.md`), bảng ca kiểm thử và kết quả (`.vibe/UNI-86/TEST.md`)

# Chương 3 — Cài đặt và thử nghiệm việc lưu và xem ảnh, tài liệu tải lên

Chương này mô tả cách cài đặt ở máy chủ, cơ sở dữ liệu và giao diện, các lời gọi giữa giao diện và máy chủ, kết quả kiểm thử đã ghi và các giới hạn còn lại. Phần lớn ca kiểm trên màn hình và ca cần dịch vụ thật chưa có kết quả; chương nêu rõ ca nào.

## 3.1. Cách triển khai

Máy chủ. Máy chủ viết bằng Spring Boot 3.4 và Java 21 [1]. Công việc thêm bốn điểm cấp địa chỉ có chữ ký cho tệp bằng chứng sao kê, văn bản quyết định và minh chứng quyền ưu tiên (của nhân viên duyệt và của chủ hồ sơ); mỗi điểm giữ quy tắc quyền của điểm tải xuống tương ứng [1][2]. Hai điểm tải ảnh căn cước nay trả tiêu đề cho phép trình duyệt giữ ảnh riêng trong thời gian đọc từ cấu hình, mặc định 300 giây [2][3]. Kho Supabase gửi tệp theo luồng với độ dài biết trước, dùng thời gian chờ đọc 10 giây và ghi 30 giây lấy từ cấu hình, và đọc tệp truyền dần thay vì nạp vào bộ nhớ [2][3]. Kho Cloudinary đặt loại phát yêu cầu xác thực, lưu ảnh dạng ảnh và tệp khác dạng thô, và chỉ được tạo khi biến chọn kho có giá trị Cloudinary [1][3]. Khâu lưu ảnh kiểm chữ ký của mọi ảnh trước, rồi lưu song song, và xóa các ảnh đã lưu của lần nộp khi một ảnh lỗi [3]. Khâu lưu tệp bằng chứng dùng lại các byte đã đọc để băm và lưu, nên không đọc tệp hai lần [3].

Cơ sở dữ liệu. Công việc không đổi lược đồ, không thêm bảng hay cột [2].

Giao diện. Bộ nhớ đệm địa chỉ ký giữ địa chỉ tới 30 giây trước khi hết hạn, và bị bỏ khi người đăng nhập đổi [3][4]. Mỗi ảnh có khung hiện ngay với vòng quay đang tải, hiện ảnh khi xong và hiện lỗi trong khung của ảnh lỗi [3]. Hộp xem trước tài liệu lấy địa chỉ ký trước và quay về đường qua máy chủ khi lỗi [3]. Bước nén ảnh không bao giờ ném lỗi ra ngoài, và tô nền trắng trước khi mã hóa JPEG nên ảnh PNG trong suốt không bị đen [3][4]. Tệp vừa tải lên hiện ngay trong danh sách, và hai màn chi tiết chỉ làm mới phần cần thiết thay vì tải lại cả trang [3]. Phần chọn nhiều tệp, tải song song và thanh tiến trình dùng ở bốn nơi tải tệp [3].

## 3.2. Giao diện và giao tiếp

Người dùng thấy các thay đổi sau; không có ảnh chụp màn hình do người phụ trách cung cấp.

- Màn duyệt căn cước: mở hồ sơ có hai mặt thì hai ảnh hiện gần như cùng lúc, mỗi ảnh có khung đang tải; ảnh lỗi hiện thông báo "Không tải được ảnh" [2].
- Màn duyệt quyền ưu tiên và lịch sử hành khách: ảnh minh chứng hiện bằng địa chỉ ký; nếu địa chỉ lỗi thì ảnh vẫn hiện qua đường máy chủ [2].
- Xem trước bằng chứng sao kê và văn bản quyết định (ảnh, PDF, CSV): xem trước mở mà không tải tệp về máy; nút tải xuống vẫn tải tệp với đúng tên [2].
- Màn sao kê, màn duyệt, hộp thoại từ chối sao kê và từ chối kỳ: chọn nhiều tệp một lúc, mỗi tệp có thanh tiến trình riêng chạy cùng lúc, tệp xong thì hiện vào danh sách, tệp lỗi hiện thông báo trên dòng của nó [2].

Bốn điểm cấp địa chỉ có chữ ký được gọi như sau; mỗi điểm trả về địa chỉ và thời điểm hết hạn [4][5].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy địa chỉ xem một tệp bằng chứng của sao kê | GET /operator-statements/{id}/evidence/{mã-tệp}/download-url | Người có quyền đọc dữ liệu kỳ bù trừ, đúng phạm vi tổ chức [4] |
| Lấy địa chỉ xem một tệp của quyết định | GET /settlement-runs/{id}/decision-evidence/{mã-tệp}/download-url | Người có quyền lập hoặc duyệt kỳ bù trừ [4] |
| Lấy địa chỉ xem minh chứng quyền ưu tiên (nhân viên duyệt) | GET /entitlements/{id}/evidence/{mã-tệp}/download-url | Nhân viên duyệt quyền ưu tiên [4] |
| Lấy địa chỉ xem minh chứng quyền ưu tiên của chính mình | GET /passengers/me/entitlements/{id}/evidence/{mã-tệp}/download-url | Chủ hồ sơ [4] |

## 3.3. Kiểm thử

Các ca sinh từ phiếu đặc tả và kế hoạch triển khai. Ca phía máy chủ chạy bằng kho giả trên PostgreSQL thật, ca đơn vị phía giao diện chạy bằng công cụ Vitest; lần chạy ghi nhận là ngày 12/11/2026 [1]. Kho giả không đo được độ trễ mạng thật, nên các ca đo thời gian và ca cần dịch vụ thật do người dùng chạy tay [1].

Bảng 3.1. Ca kiểm thử sinh từ đặc tả

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nhân viên duyệt quyền ưu tiên xin địa chỉ xem một tệp có thật | Mã 200, địa chỉ không rỗng, thời điểm hết hạn cách hiện tại đúng 300 giây (cấu hình của kiểm thử) | Quyết định về địa chỉ ký 300 giây [2] | Đạt; kho giả cấp địa chỉ, thời hạn 300 giây kiểm riêng ở ca đơn vị | Đạt |
| Hành khách B xin địa chỉ minh chứng của hồ sơ thuộc hành khách A | Mã 403, thông báo không đủ quyền | Giữ quyền xem của chủ hồ sơ [2] | Như mong đợi | Đạt |
| Kế toán Metro xin địa chỉ tệp của sao kê Transerco; sau đó kế toán Transerco xin cho sao kê của họ | Lần đầu mã 403; lần sau mã 200 có địa chỉ | Quyền theo tổ chức [6] | Như mong đợi | Đạt |
| Tệp quyết định chưa gắn vào quyết định: người khác xin địa chỉ, rồi người tải lên xin | Người khác nhận 404 không tìm thấy tệp; người tải lên nhận 200 | Tệp chưa gắn chỉ người tải lên thấy [1] | Như mong đợi | Đạt |
| Xin địa chỉ cho tệp không tồn tại | Mã 404, thông báo không tìm thấy tệp | Hành vi giữ nguyên [2] | Như mong đợi | Đạt |
| Nhân viên duyệt định danh và chủ hồ sơ tải ảnh căn cước qua đủ bộ lọc bảo mật | Mã 200, đúng byte đã lưu, tiêu đề chứa giữ riêng và thời gian giữ bằng giá trị cấu hình, không chứa cấm giữ | Quyết định giữ ảnh riêng 300 giây [2] | Đạt cho cả nhân viên và chủ hồ sơ, tiêu đề giữ riêng 300 giây | Đạt |
| Hành khách B tải ảnh căn cước của hồ sơ thuộc A | Mã 403 | Hành vi giữ nguyên [2] | Như mong đợi | Đạt |
| Nộp căn cước hai mặt hợp lệ; rồi nộp khi lưu mặt sau lỗi | Lần đầu lưu cả hai khóa vào hồ sơ; lần sau kho không còn khóa nào của mặt trước và trả mã 503 | Quyết định tải lên qua máy chủ, dọn khi lỗi [2] | Lần đầu đạt ở một ca của công việc khác; việc dọn khi một ảnh lỗi đạt ở ca đơn vị. Chưa có ca kịch bản cho nhánh lưu lỗi vì kho giả không có chế độ lỗi | Đạt (phủ ở mức đơn vị) |
| Nộp căn cước có một tệp sai chữ ký JPEG hoặc PNG | Mã 422, kho không nhận tệp nào | Kiểm hết trước khi lưu [2] | Tệp PDF bị từ chối ở ca kịch bản; kho không nhận tệp nào ở ca đơn vị | Đạt |
| Tải bằng chứng sao kê 5 MB cộng 1 byte; rồi một tệp PNG hợp lệ nhỏ | Tệp lớn bị từ chối mã 400; tệp nhỏ nhận mã 201, mã băm trong cơ sở dữ liệu bằng mã băm của chính byte đã gửi | Giới hạn 5 MB, lưu mã băm [6] | Các ca có sẵn của công việc đồng bộ quy trình ký duyệt phủ đúng hành vi (tệp 6 MB bị từ chối, PDF hợp lệ nhận 201, mã băm đúng) và vẫn đạt sau thay đổi | Đạt |
| Màn duyệt căn cước: mở hồ sơ có hai mặt | Hai ảnh hiện gần như cùng lúc; ảnh lỗi hiện thông báo | Quyết định xem ảnh [2] | Chưa có | Chờ người chạy |
| Màn duyệt quyền ưu tiên và lịch sử: mở ảnh minh chứng | Ảnh hiện bằng địa chỉ ký; địa chỉ lỗi thì ảnh vẫn hiện qua máy chủ | Quyết định xem ảnh [2] | Chưa có | Chờ người chạy |
| Xem trước bằng chứng ảnh, PDF, CSV; bấm tải xuống | Xem trước không tải tệp về; tải xuống đúng tên; địa chỉ lỗi thì dùng đường cũ | Quyết định xem trước tài liệu [2] | Chưa có | Chờ người chạy |
| Người dùng đo trên môi trường có Supabase thật, trước và sau khi sửa | Có bảng số đo; sau sửa không chậm hơn ở mọi mục; mở lại ảnh căn cước lần hai không tải lại từ kho | Mục tiêu đo trước và sau [2] | Chưa có | Chờ người chạy |
| Chọn ảnh 3 MB ở form căn cước, quyền ưu tiên, bằng chứng sao kê; chọn một PDF | Ảnh nhỏ đi rõ rệt khi gửi; PDF gửi nguyên cỡ | Quyết định nén ảnh [2] | Chưa có | Chờ người chạy |
| Đặt kho là Cloudinary và khóa tài khoản; tải một ảnh JPEG lên rồi xem lại | Tải lên thành công; ảnh xem được; nhật ký ghi khóa và số mili giây; tệp thấy trong thư viện với loại yêu cầu xác thực | Quyết định chọn kho [2] | Chưa có | Chờ người chạy |
| Tải một PDF làm bằng chứng sao kê, xem trước và tải xuống | PDF mở và tải về đúng tên; nếu lỗi phát PDF thì chủ tài khoản bật mục phát PDF rồi thử lại | Quyết định mọi tệp sang Cloudinary [2] | Chưa có | Chờ người chạy |
| Chạy máy chủ ngoài Docker, tải cùng một ảnh, so thời gian với chạy trong Docker | Có hai con số ghi lại | Quyết định kiểm nguyên nhân trước [2] | Chưa có | Chờ người chạy |
| Sau khi dựng lại máy chủ: thử nạp tiền qua ZaloPay, quét căn cước bằng Gemini, xem gợi ý vé | Ba chức năng chạy như trước | Rủi ro thư viện HTTP [5] | Chưa có | Chờ người chạy |
| Chọn 3 tệp một lúc ở bốn nơi tải; trong lúc đang tải chọn thêm tệp | Mỗi tệp có thanh tiến trình riêng chạy cùng lúc; nút chọn tệp không bị khóa; tệp lỗi hiện thông báo trên dòng của nó | Yêu cầu giao diện ngày 12/11/2026 [2] | Chưa có | Chờ người chạy |

Tóm tắt các ca sinh từ đặc tả: 10 đạt, 0 không đạt, 10 chờ người chạy [1].

Bảng 3.2. Ca kiểm thử đơn vị và hồi quy

| Nhóm | Ca | Kết quả |
|---|---|---|
| Đơn vị phía máy chủ: kho Supabase 9 ca, lưu ảnh song song 3 ca, kho Cloudinary 8 ca, cấu hình chọn kho 2 ca | Thời gian chờ, độ dài biết trước, tiêu đề cache, địa chỉ ký đúng 300 giây, lỗi kho thành lỗi dịch vụ không sẵn sàng, lưu song song, dọn khi lỗi, kiểm chữ ký trước, loại tệp ảnh và thô, chọn kho theo cấu hình | 22 ca đạt trên 22 [1] |
| Đơn vị phía giao diện: bộ nhớ đệm địa chỉ ký 4 ca, nén ảnh 4 ca, tải nhiều tệp 3 ca | Dùng lại địa chỉ trước hạn 30 giây, bỏ bộ nhớ đệm khi đổi người đăng nhập, nén ảnh, giới hạn 5 tệp và 5 MB, tải song song, tiến trình | 11 ca đạt trên 11 [1] |
| Hồi quy phía máy chủ trên PostgreSQL thật: sao kê 47, duyệt kỳ 33, quyền ưu tiên 14, định danh 15, định danh đơn vị 8, thẻ cứng | Giữ nguyên quyền xem, 5 MB, 5 tệp, định dạng, chữ ký tệp, mã băm | 117 ca đạt trên 118; một ca của yêu cầu thẻ cứng hỏng từ trước công việc này (xem mục 3.5) [1] |
| Toàn bộ giao diện | Chạy toàn bộ Vitest | 422 ca đạt, 7 ca hỏng trên 429, đều ở phần không đụng tới (xem mục 3.5) [1] |
| Kiểm tra kiểu, eslint, tài nguyên ngôn ngữ, mã màu thiết kế, dựng bản sản phẩm | Chạy một lần sau khi các ca đạt | Đạt; kiểm mã màu thiết kế báo 500 vi phạm, bằng mức trước công việc [1][7] |

Sau đánh giá vòng 1 có năm chỗ sửa mã; số ca sau sửa giữ 22 ca phía máy chủ và 11 ca phía giao diện [1][5]:

- Bộ nhớ đệm địa chỉ ký bị bỏ khi người đăng nhập đổi, để người sau không nhận địa chỉ đã cấp cho người trước mà không qua kiểm quyền; thêm một ca kiểm thử [5].
- Lỗi bất ngờ của kho Cloudinary được đổi thành lỗi dịch vụ kho không sẵn sàng, và nhật ký chỉ ghi khóa, không ghi địa chỉ ký [5].
- Khâu lưu nhiều ảnh sinh khóa trước khi ghi, nên khi lỗi xóa cả khóa của ảnh lỗi [5].
- Mô tả giao diện lập trình của hai điểm ảnh căn cước nêu đúng quyền và việc giữ ảnh riêng [5].
- Bước nén ảnh tô nền trắng trước khi mã hóa JPEG [5].

## 3.4. Kết quả đối chiếu với đặc tả

Phiếu đặc tả kết luận rằng chưa đủ bằng chứng để nói khớp đặc tả, vì các ca màn hình và ca cần dịch vụ thật chưa chạy và ba điểm cần người quyết chưa có trả lời [2].

1. Xem nhanh, mở lại gần như tức thì: chưa kết luận. Các ca về cấu trúc (đọc truyền dần, dùng lại địa chỉ ký, tiêu đề giữ ảnh riêng) đạt; các ca xem trên màn hình và ca đo thời gian chờ người chạy [1][2].
2. Tải lên nhanh, nhiều tệp, thanh tiến trình: chưa kết luận. Các ca đơn vị về tải song song và giới hạn đạt; ca trên màn hình chờ người chạy [1].
3. Giữ quyền xem, 5 MB, 5 tệp, định dạng, chữ ký tệp, mã băm: đạt, theo mười ca đầu của bảng 3.1 và 117 ca hồi quy trên 118 [1].
4. Chọn kho bằng biến cấu hình: đạt ở mức đơn vị; chưa kiểm với Cloudinary thật [1][2].
5. Không đổi lược đồ: đạt, vì công việc không thêm bảng hay cột [2].

## 3.5. Giới hạn

- Chưa kiểm với Cloudinary thật. Không có tài khoản trong lúc làm; định dạng địa chỉ ký, việc phát PDF và việc ghi đè loại yêu cầu xác thực cho tệp thô cần thử thật (hai ca chờ người chạy ở bảng 3.1) [1].
- Chưa có số đo độ trễ thật. Hai ca đo chờ người dùng đo trước và sau, và so chạy trong Docker với ngoài Docker [1].
- Chưa chứng minh được nguyên nhân kẹt 15 đến 17 giây. Nhật ký chỉ ra lỗi mạng; nếu đúng thì đổi kho không khắc phục [2].
- Một ca cũ của yêu cầu thẻ cứng hỏng. Ca hỏng từ trước công việc này: mã gốc đã lưu ảnh qua kho, còn ca đọc tệp từ thư mục đĩa. Lớp kiểm thử này không có kho giả nên chạy nó ghi ảnh lên kho thật theo cấu hình môi trường [1].
- Bảy ca giao diện hỏng ở phần không đụng tới: menu, 16 tài khoản demo, gợi ý chuyến, form quyền ưu tiên, hộp thư thông báo. Ca form quyền ưu tiên hỏng cả khi gỡ thay đổi của công việc [1].
- Chưa chạy lại toàn bộ kiểm thử phía máy chủ; chỉ chạy sáu lớp liên quan và các ca đơn vị của công việc [1].
- Ba quyết định đang chờ người: minh chứng quyền ưu tiên nhận địa chỉ không hết hạn thật trên Cloudinary; thư viện HTTP của ba lời gọi dịch vụ ngoài; ảnh căn cước chưa có giá trị nhận diện phiên bản. Chưa xử lý [2][5].
- Chưa có ca cho hai đường tải lên đồng thời vượt giới hạn 5 tệp; rủi ro đã nêu ở chương 2 [2].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Giao diện kho lưu chung, thêm hàm cấp địa chỉ ký | `EvidenceStorage.createSignedUrl` | `server/src/main/java/vn/unipass/service/EvidenceStorage.java` |
| Bản ghi trả địa chỉ và thời điểm hết hạn | `EvidenceUrlResponse` (`url`, `expiresAt`) | `server/src/main/java/vn/unipass/dto/response/storage/EvidenceUrlResponse.java` |
| Kho Supabase | `SupabaseEvidenceStorage`, `StreamedStorageResource` | `server/src/main/java/vn/unipass/service/impl/SupabaseEvidenceStorage.java` |
| Kho Cloudinary và cấu hình | `CloudinaryEvidenceStorage`, `CloudinaryConfig`, `CloudinaryProperties` | `server/src/main/java/vn/unipass/service/impl/CloudinaryEvidenceStorage.java`, `server/src/main/java/vn/unipass/config/` |
| Lưu nhiều ảnh song song, dọn khi lỗi | `LocalPhotoStorageService.storeAll` | `server/src/main/java/vn/unipass/service/impl/LocalPhotoStorageService.java` |
| Lưu tệp bằng chứng, đọc một lần | `EvidenceFileStore` | `server/src/main/java/vn/unipass/service/impl/EvidenceFileStore.java` |
| Điểm cấp địa chỉ ký của sao kê, quyết định, quyền ưu tiên | `OperatorStatementController`, `SettlementRunController`, `EntitlementReviewController`, `PassengerEntitlementController` (đường `.../download-url`) | `server/src/main/java/vn/unipass/controller/` |
| Tiêu đề giữ ảnh căn cước riêng | `IdentityReviewController`, `PassengerIdentityController`, `FileCacheProperties` | `server/src/main/java/vn/unipass/controller/` |
| Mã lỗi kho không sẵn sàng, không tìm thấy tệp | `EVIDENCE_STORAGE_UNAVAILABLE`, `EVIDENCE_NOT_FOUND` | `server/src/main/java/vn/unipass/exception/ErrorCode.java` |
| Biến chọn kho | `STORAGE_PROVIDER` (mặc định `cloudinary`) | `.env.example`, `scripts/init-env.mjs`, `docker-compose.yml` |
| Biến thời gian chờ và địa chỉ ký của Supabase | `SUPABASE_READ_TIMEOUT_SECONDS`, `SUPABASE_WRITE_TIMEOUT_SECONDS`, `SUPABASE_SIGNED_URL_TTL_SECONDS` | `.env.example` |
| Biến thời gian giữ ảnh riêng | `FILE_CACHE_PRIVATE_MAX_AGE_SECONDS` | `.env.example` |
| Biến của Cloudinary | `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, `CLOUDINARY_SIGNED_URL_TTL_SECONDS`, `CLOUDINARY_TIMEOUT_SECONDS` | `.env.example` |
| Thư viện Cloudinary và hai thư viện HTTP được ghim | `cloudinary-http5` 2.6.0, `httpclient5` 5.6.4, `httpcore5` 5.4.3 | `server/pom.xml` |
| Bộ nhớ đệm địa chỉ ký ở giao diện | `fetchEvidenceUrl` | `frontend/src/lib/storage/evidenceUrl.ts` |
| Khung ảnh đang tải, nguồn ảnh | `EvidenceImageFrame`, `useEvidenceImageSources` | `frontend/src/components/review/` |
| Hộp xem trước tài liệu | `FilePreviewModal` | `frontend/src/features/clearing/components/FilePreviewModal.tsx` |
| Nén ảnh | `compressImageForUpload` | `frontend/src/lib/images/compressImage.ts` |
| Danh sách tệp, tải nhiều tệp, tiến trình, giới hạn | `useEvidenceList`, `useEvidenceUploads`, `EvidenceUploadProgress`, `apiFormRequestWithProgress`, `evidenceLimits` | `frontend/src/` |
| Ca kiểm thử phía máy chủ | `SupabaseEvidenceStorageTest`, `LocalPhotoStorageServiceTest`, `CloudinaryEvidenceStorageTest`, `CloudinaryConfigTest` | `server/src/test/java/vn/unipass/` |
| Ca kiểm thử kịch bản | `OperatorStatementScenarioTest`, `SettlementApprovalScenarioTest`, `EntitlementApplicationScenarioTest`, `IdentityVerificationScenarioTest` | `server/src/test/java/vn/unipass/` |
| Ca kiểm thử phía giao diện | `evidenceUrl.test.ts`, `compressImage.test.ts`, `useEvidenceUploads.test.ts` | `frontend/tests/unit/` |

**Kết đoạn.** Chương này nêu cách cài đặt ở máy chủ, cơ sở dữ liệu và giao diện, các màn hình và bốn lời gọi cấp địa chỉ ký, hai bảng kết quả kiểm thử (mười ca đạt, mười ca chờ người chạy, 22 và 11 ca đơn vị đạt), đối chiếu năm mục tiêu, các giới hạn và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bảng ca kiểm thử và kết quả của công việc lưu và xem tệp, phần ca sinh từ đặc tả và phần chạy kiểm thử đơn vị, ghi nhận ngày 12/11/2026. (`.vibe/UNI-86/TEST.md`)

[2] Phiếu đặc tả công việc lưu và xem ảnh, tài liệu tải lên, mục 4 (các quyết định của người phụ trách, 12/11/2026) và mục 6 (đối chiếu spec). (`.vibe/UNI-86/SPECS.md`)

[3] Kế hoạch triển khai công việc lưu và xem tệp, các mục về tệp sẽ chạm tới, kho Supabase, kho Cloudinary, lưu song song và giao diện. (`.vibe/UNI-86/PLAN.md`)

[4] Kế hoạch triển khai công việc lưu và xem tệp, bảng điểm cấp địa chỉ ký và bảng tài liệu giao diện lập trình. (`.vibe/UNI-86/PLAN.md`)

[5] Báo cáo đánh giá vòng 1 của công việc lưu và xem tệp, các phát hiện và việc sửa mã sau đánh giá. (`.vibe/UNI-86/REVIEW.md`)

[6] Đặc tả yêu cầu phần Chia doanh thu và duyệt, yêu cầu UP-CLR-29 (bằng chứng đính kèm khi từ chối sao kê), sửa 04/11/2026. (`docs/specs/kien/srs-08-bu-tru.md`)

[7] Biên bản giao nộp công việc lưu và xem tệp, mục kết quả kiểm tra kiểu, eslint, tài nguyên ngôn ngữ, mã màu thiết kế và dựng bản sản phẩm. (`.vibe/UNI-86/DELIVERY.md`)
