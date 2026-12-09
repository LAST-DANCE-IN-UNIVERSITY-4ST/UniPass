Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-102
Nguồn tham chiếu: Bản đặc tả chức năng cập nhật miễn giảm, kế hoạch thực hiện, thiết kế cơ sở dữ liệu nhóm hành khách và đối tượng (`.vibe/UNI-102/SPECS.md`, `.vibe/UNI-102/PLAN.md`, `docs/database/03-passenger-identity-entitlement.md`)

# Chương 2 — Phân tích và thiết kế: Cập nhật đối tượng miễn giảm và ưu tiên

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng cập nhật đối tượng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Chọn đối tượng | Hành khách chọn đối tượng cần minh chứng; không chọn được người cao tuổi và trẻ em dưới 6 tuổi vì hai đối tượng này cấp tự động theo ngày sinh | Hành khách | [1] |
| Chọn trường | Với sinh viên, chọn tỉnh rồi chọn trường từ danh sách cố định ở giao diện | Hành khách | [1] |
| Nhập thông tin | Họ tên, ngày sinh, số điện thoại và một ảnh minh chứng | Hành khách | [1] |
| Xem lịch sử | Hành khách xem các hồ sơ đã nộp | Hành khách | [1] |
| Duyệt hồ sơ | Nhân viên có quyền duyệt xem danh sách chờ duyệt, xem và tải ảnh, duyệt hoặc từ chối kèm lý do | Nhân viên duyệt | [1] |
| Áp dụng sau duyệt | Hồ sơ đã duyệt có thời hạn hiệu lực, các luồng miễn vé và ưu tiên hiện có tự áp dụng | Hệ thống | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Điều kiện nộp. Hành khách phải đã xác thực bằng căn cước điện tử hoặc tại quầy. Người chỉ mới xác thực bằng thư điện tử bị từ chối [1] [2].

Hồ sơ. Mỗi hồ sơ có đúng một ảnh, định dạng JPEG hoặc PNG, tối đa 5 MB [1]. Hành khách không nộp được khi đang có hồ sơ chờ duyệt cùng loại hoặc khi đang có hồ sơ đã duyệt còn hiệu lực cùng loại. Trường hợp thứ hai trả lỗi 409, theo quyết định của người phụ trách [1] [3].

Thông tin cá nhân. Họ tên và số điện thoại được cập nhật vào hồ sơ hành khách. Ngày sinh đã có thì bị khóa và không bị ghi đè [1] [4]. Số điện thoại được mã hóa và có mã băm để tra cứu [1] [5].

Duyệt. Khi duyệt, hiệu lực bắt đầu từ ngày duyệt và kết thúc sau số tháng mặc định của loại đối tượng, 12 tháng với học sinh, sinh viên [1] [6]. Từ chối phải kèm lý do [1].

Sau khi duyệt, quyền miễn phí được ưu tiên hơn vé thời gian, và vé thời gian hơn ví [4]. Quyền ưu tiên 50% giúp chọn giá ưu tiên khi mua vé tháng [1]. Chức năng không đổi công thức cước [1].

Ví dụ hiệu lực. Hồ sơ sinh viên được duyệt ngày 05/11/2026 với thời hạn mặc định 12 tháng có hiệu lực đến 05/11/2027 [6].

## 2.3. Luồng xử lý

1. Hành khách mở trang hồ sơ, chọn đối tượng, nhập thông tin và chọn một ảnh, rồi gửi hồ sơ [1].
2. Máy chủ kiểm tra mức xác thực, loại đối tượng, tệp ảnh, hồ sơ chờ duyệt và hồ sơ đã duyệt còn hiệu lực. Nếu đạt, máy chủ lưu hồ sơ ở trạng thái chờ duyệt kèm ảnh minh chứng [1] [3].
3. Nhân viên có quyền duyệt mở trang duyệt hồ sơ và thấy danh sách chờ duyệt, xem chi tiết và tải ảnh [1].
4. Nhân viên duyệt hoặc từ chối. Nếu duyệt thì hệ thống ghi thời hạn hiệu lực, người duyệt và thời điểm duyệt. Nếu từ chối thì lý do được lưu [1].
5. Khi hành khách đi hoặc mua vé, các luồng hiện có đọc quyền ưu đãi còn hiệu lực [1].

Nếu thiếu ảnh hoặc có hơn một ảnh, hồ sơ bị từ chối ngay khi nộp [6]. Nếu người không có quyền duyệt gọi lời gọi duyệt thì máy chủ trả lỗi 403 [6].

## 2.4. Dữ liệu liên quan

Chức năng ghi hồ sơ gán đối tượng cho hành khách gồm: trạng thái (chờ duyệt, đã duyệt, từ chối), thời hạn hiệu lực, kênh nguồn, nơi cấp giấy tờ, mã tham chiếu, người duyệt, thời điểm duyệt và lý do từ chối [4]. Mỗi hồ sơ có minh chứng gồm loại giấy tờ, vị trí lưu tệp và mã băm của tệp. Một hồ sơ có nhiều minh chứng, mỗi minh chứng thuộc một hồ sơ [4]. Bảng minh chứng được đưa vào phạm vi cần code từ ngày 05/11/2026 để người duyệt và hành khách xem lại lịch sử các lần nộp và duyệt [7].

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: vai trò nào được duyệt hồ sơ. Câu trả lời của người phụ trách trong bản đặc tả và bảng quyền trong thiết kế phân quyền chưa cùng một mô tả. Người phụ trách và người giữ phần đăng nhập và phân quyền cần xác nhận.

## 2.6. Cập nhật ngày 07/12/2026: duyệt hồ sơ người cao tuổi và sửa ngày sinh

Người từ 60 tuổi có căn cước còn chờ duyệt mở được hồ sơ miễn vé người cao tuổi ở trạng thái chờ; nhân viên duyệt hồ sơ này, đối chiếu ảnh mặt với ảnh căn cước, và hồ sơ phải có ảnh mặt [8]. Không có màn duyệt căn cước riêng, nên nhân viên duyệt đồng thời cả hồ sơ và căn cước còn chờ [8].

Sửa ngày sinh. Ngày sinh do máy đọc căn cước có thể sai, nên khi duyệt nhân viên được nhập lại ngày sinh theo thẻ; việc sửa bắt buộc có và được ghi nhật ký nêu ngày cũ và ngày mới, để trả lời khi hội đồng hỏi [8]. Chỉ ghi nhật ký khi ngày thật sự đổi [9].

Mốc tuổi. Người đủ 60 tuổi đúng ngày duyệt được chấp nhận, người thiếu một ngày bị từ chối: sinh 07/12/1966 thì duyệt ngày 07/12/2026 được, sinh 08/12/1966 thì không [9]. Khi bị từ chối vì chưa đủ tuổi, nhân viên nhận thông điệp riêng cho việc duyệt, khác với thông điệp hành khách thấy khi tự nộp hồ sơ; hồ sơ vẫn chờ, ngày sinh cũ và căn cước không đổi [9]. Hồ sơ của người chưa đủ tuổi không được giữ chờ đến sinh nhật 60; đủ tuổi thì hành khách tự mở lại [8].

Từ chối hồ sơ. Căn cước còn chờ bị từ chối cùng lý do để hành khách nộp lại; căn cước đã duyệt được giữ nguyên [8][9].

Rủi ro đã được người phụ trách chấp nhận, không phải lỗi: (1) dòng nhật ký sửa ngày sinh được ghi bằng giao dịch riêng nên vẫn còn nếu bước duyệt sau đó bị hoàn tác, vì thừa một dòng nhật ký an toàn hơn thiếu; (2) khi nhân viên không đổi ngày, ngày sinh trong hồ sơ hành khách không được đồng bộ theo căn cước; (3) hành khách nhận hai thông báo khi duyệt hoặc từ chối, một cho căn cước và một cho quyền ưu tiên; (4) ảnh mặt chép từ hồ sơ còn chờ sang hồ sơ mới có thể trở thành ảnh soát vé khi hồ sơ mới được duyệt; (5) khả năng nộp lại sau khi bị từ chối được xác nhận bằng đọc mã, chưa có ca kiểm thử chạy cả chuỗi [10].

## 2.7. Lưu ý thời gian duyệt và mua vé (tham chiếu TRAMOC)

Trên hệ thống Thẻ vé giao thông Hà Nội, xét duyệt đối tượng ưu tiên hoặc miễn phí thường mất khoảng **2–5 ngày làm việc** sau khi khách xác thực CCCD gắn chip trên app hoặc website [11]. Khách nên **đăng ký và chờ duyệt trước** khi mua vé ưu tiên hoặc vé liên thông. Nếu khách đã mua vé định kỳ trước khi có kết quả duyệt, kênh trực tuyến HN **thường không** tự hoàn chênh lệch; trường hợp cụ thể liên hệ Trung tâm QL và Điều hành GT — 1 Kim Mã, Giảng Võ; SĐT 0798.39.1998 [11]. Trong UniPass, khi duyệt sau khi đã mua vé tháng, phần hoàn chênh lệch do UNI-90 vẫn chạy — màn nộp hồ sơ cần nêu rõ khác biệt này so với TRAMOC [11].

**Kết đoạn.** Chương này gồm sáu yêu cầu, quy tắc nộp, duyệt và hiệu lực kèm một ví dụ có số, năm bước xử lý, dữ liệu hồ sơ và minh chứng, và một điểm chưa chốt về vai trò duyệt.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Cập nhật miễn giảm (hồ sơ) và duyệt", mục 1 và mục 4 (câu trả lời duyệt ngày 05/11/2026). (`.vibe/UNI-102/SPECS.md`)
[2] Kết quả kiểm thử của chức năng, ca nộp hồ sơ khi mới xác thực bằng thư điện tử. (`.vibe/UNI-102/TEST.md`)
[3] Bản đánh giá vòng một của chức năng và câu trả lời về gia hạn khi còn hồ sơ đã duyệt hiệu lực. (`.vibe/UNI-102/REVIEW.md`)
[4] Thiết kế cơ sở dữ liệu nhóm 03, mục 4.5, mục 4.6 và mục 6.1. (`docs/database/03-passenger-identity-entitlement.md`)
[5] Đặc tả yêu cầu phần hành khách, yêu cầu UP-PAX-07. (`docs/specs/bao/srs-03-hanh-khach.md`)
[6] Kết quả kiểm thử của chức năng, các ca duyệt, từ chối, thiếu ảnh và gọi duyệt không có quyền. (`.vibe/UNI-102/TEST.md`)
[7] Thiết kế cơ sở dữ liệu nhóm 03, mục "Nhật ký thay đổi thiết kế", dòng ngày 05/11/2026. (`docs/database/03-passenger-identity-entitlement.md`)
[8] Bản đặc tả mục 4.15 của nhiệm vụ UNI-97, các câu trả lời của người phụ trách ngày 07/12/2026 về hồ sơ người cao tuổi và sửa ngày sinh (`.vibe/UNI-97/SPECS.md`).
[9] Bản ghi kiểm thử mục 4.15 của nhiệm vụ UNI-97, các ca duyệt, từ chối và mốc 60 tuổi, ngày 07/12/2026 (`.vibe/UNI-97/TEST.md`).
[10] Bản đánh giá vòng một mục 4.15 của nhiệm vụ UNI-97 và phần "Sau khi sửa", các rủi ro đã chấp nhận (`.vibe/UNI-97/REVIEW.md`).
[11] Thiết kế cơ sở dữ liệu nhóm 06 mục 1.1 và nhóm 03 quy tắc §6 mục 5, ghi ngày 07/12/2026. (`docs/database/06-ticket-sales.md`, `docs/database/03-passenger-identity-entitlement.md`)
