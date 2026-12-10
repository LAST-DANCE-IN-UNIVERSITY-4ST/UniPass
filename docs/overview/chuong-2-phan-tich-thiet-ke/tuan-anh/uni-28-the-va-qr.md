Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, thiết kế cơ sở dữ liệu phần tài khoản và ví, bảng giao diện giữa các module (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`, `docs/specs/architecture/03-giao-dien-module.md`)

# Chương 2 — Phân tích và thiết kế thẻ và mã QR 30 giây

Phần này nêu yêu cầu, vòng đời của thẻ, cấu trúc và thời hạn của mã QR, giao diện, các giá trị cấu hình, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng thẻ và mã QR

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-WAL-02 | Mỗi tài khoản có tối đa một thẻ ảo hoặc thẻ vật lý đang hoạt động | Hành khách, nhân viên quầy | [1] |
| UP-WAL-03 | Đổi loại thẻ: khóa thẻ cũ rồi kích hoạt thẻ mới trong một giao dịch | Hành khách, nhân viên quầy | [1][2] |
| UP-WAL-04 | Căn cước dùng soát vé miễn phí không tính vào giới hạn một thẻ | Hành khách | [1] |
| Mã QR | Cấp mã đổi mỗi 30 giây và tra từ mã ra tài khoản và thẻ | Hành khách, hệ thống quẹt thẻ của Bảo | [1][2] |
| Tự phục vụ | Hành khách tự kích hoạt, khóa và lấy mã QR của thẻ mình | Hành khách | [3] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Vòng đời của thẻ. Kích hoạt thêm một dòng đã gắn tài khoản, đang hoạt động, không hết hạn; tài khoản phải tồn tại và đang hoạt động [3]. Khóa chuyển thẻ đang hoạt động sang trạng thái khóa hoặc báo mất, kèm giờ khóa và lý do bắt buộc [3]. Đổi loại khóa thẻ đang dùng (nếu có) rồi kích hoạt thẻ mới; thẻ mới lỗi thì thẻ cũ vẫn hoạt động [2][3]. Thẻ đã khóa không dùng lại: thẻ ảo được cấp dòng mới, thẻ vật lý cùng mã bị từ chối [3].

Mã nhận dạng của thẻ vật lý và căn cước chỉ được lưu dưới dạng băm có khóa (HMAC), kèm 4 ký tự cuối để hiển thị [2][3].

Mã QR có bốn phần cách nhau bằng dấu chấm: tiền tố phiên bản, mã thẻ, thời điểm cấp tính bằng giây và chữ ký số Ed25519 ký trên ba phần đầu [3]. Mã QR không chứa bí mật; chữ ký ngăn làm giả [3]. Mỗi lần cấp tạo mã mới có hạn 30 giây. Mã cũ không bị thu hồi, mỗi mã dùng được đến hết 30 giây của nó [3]. Thiết bị ở cổng kiểm chữ ký bằng khóa công khai nên khóa ký không rời máy chủ [2].

Bảng 2.2. Tuổi của mã QR và kết quả

| Tuổi mã QR | Kết quả |
|---|---|
| Từ 0 đến 29 giây | Dùng được |
| Từ 30 giây trở lên | Từ chối, lỗi 422 |
| Thời điểm cấp ở tương lai | Từ chối, lỗi 422; máy chủ không có dung sai lệch đồng hồ |

Căn cứ của bảng 2.2: mã dùng được trong 30 giây, đúng 30 giây là hết hạn, và thời điểm ở tương lai bị từ chối [3].

Hàm tra mã kiểm chữ ký trước khi kiểm tuổi, để người gửi mã giả không biết mã đó là "hết hạn" hay "sai". Chuỗi sai định dạng hoặc sai chữ ký trả lỗi 400 [3][4].

Ví dụ có số, dùng dữ liệu của kiểm thử. Mã QR cấp lúc thời điểm t. Ở t cộng 29 giây, hàm tra tìm ra thẻ. Ở t cộng 30 giây và t cộng 31 giây, mã bị từ chối vì hết hạn. Ở t trừ 1 giây, mã bị từ chối vì thời điểm cấp ở tương lai [4].

## 2.3. Luồng xử lý

Luồng một hành khách dùng thẻ ảo gồm các bước sau [3].

1. Hành khách đăng nhập và yêu cầu kích hoạt thẻ ảo. Hệ thống kiểm người gọi là chủ tài khoản, tài khoản đang hoạt động và chưa có thẻ ảo hay thẻ vật lý đang dùng. Vi phạm thì trả lỗi 409 [3].
2. Hệ thống thêm dòng thẻ, lưu mã băm có khóa và nhãn phiên bản khóa ký.
3. Khi cần quẹt, ứng dụng của hành khách yêu cầu mã QR. Hệ thống cấp mã mới có hạn 30 giây; ứng dụng gọi lại mỗi 30 giây.
4. Thiết bị hoặc hệ thống của Bảo đưa mã vào hàm tra. Hàm kiểm định dạng, chữ ký, rồi tuổi mã, rồi trạng thái thẻ.
5. Hàm trả tài khoản, thẻ và loại thẻ. Nếu thẻ đã khóa, mất hoặc hết hạn thì trả lỗi 422; nếu không có thẻ thì trả lỗi 404.

## 2.4. Dữ liệu liên quan

Mỗi thẻ lưu loại thẻ, tài khoản đang gắn, mã băm có khóa, 4 ký tự cuối, nhãn khóa ký, trạng thái, giờ cấp, giờ hết hạn, giờ khóa và lý do khóa [2]. Một tài khoản có nhiều thẻ trong lịch sử, nhưng chỉ mục duy nhất của cơ sở dữ liệu cho phép tối đa một thẻ ảo hoặc thẻ vật lý đang hoạt động trên mỗi tài khoản; căn cước không bị tính vào chỉ mục này [2]. Cặp loại thẻ và mã băm là duy nhất [2].

Việc kích hoạt, khóa và các lần tra bị từ chối được ghi vào nhật ký nghiệp vụ; mã QR đầy đủ, mã thẻ và chữ ký không vào nhật ký [3][4].

## 2.5. Giá trị cấu hình

Chức năng cần bốn giá trị cấu hình: khóa riêng ký mã QR, khóa công khai tương ứng, bí mật dài ít nhất 32 ký tự để băm mã thẻ, và nhãn phiên bản khóa. Không có giá trị mặc định; thiếu hoặc sai thì ứng dụng không khởi động [3][5]. Khóa công khai là giá trị thứ tư vì JDK không tính được khóa công khai từ khóa riêng nếu không thêm thư viện [5]. Công cụ chuẩn bị môi trường sinh các giá trị này vào tệp cấu hình của người chạy mà không in giá trị [5].

## 2.6. Điểm chưa chốt

Nhiệm vụ gốc nhắc một câu hỏi chặn không tìm thấy trong tài liệu. Người phụ trách chọn coi câu đó đã được bao phủ bởi cách kích hoạt thẻ, cách ký và cách tra mã QR; nếu là câu khác thì phải sửa đặc tả [3].

Mã QR bị chụp lại dùng được trong 30 giây đó. Đề xuất là cổng của module Đo nhớ mã đã quẹt [6].

Thiết bị ở cổng cần khóa công khai nhưng chưa có lời gọi công khai trả khóa này [6].

Kích hoạt và khóa thẻ vật lý, căn cước của nhân viên quầy chưa có lời gọi qua HTTP vì chưa có quyền riêng cho nhân viên [3][6].

## 2.7. Cập nhật ngày 07/12/2026: mở mã QR không kiểm số dư

Người phụ trách quyết định bỏ hai điều kiện trước đây khi mở thẻ ảo: căn cước đã được duyệt và số dư tối thiểu [7]. Thẻ ảo mở được khi tài khoản giao thông đang hoạt động, kể cả khi số dư bằng 0 [7]. Lý do: mã QR được mở trước khi hành khách chọn tuyến, trong khi mức tiền tối thiểu phụ thuộc phương tiện (xe buýt tạm giữ cước đến cuối tuyến, tàu điện từ 8.000 đồng khi vào ga), nên không có một mức chung để kiểm lúc mở [7]. Mỗi lần quẹt vẫn kiểm số dư theo phương tiện, và quy tắc một thẻ đang dùng không đổi [7][1]. Tài khoản bị khóa vẫn bị từ chối với lỗi 422, và mở lần hai khi đã có thẻ đang dùng vẫn bị từ chối với lỗi 409 [7][8]. Điều kiện "căn cước đã duyệt" của yêu cầu UP-WAL-02 không còn áp dụng theo quyết định này; nguồn văn bản thay thế chưa có [7].

**Kết đoạn.** Mục 2.1 đến 2.6 nêu yêu cầu của thẻ và mã QR, vòng đời thẻ và thời hạn mã QR cùng ví dụ có số, năm bước của luồng thẻ ảo, dữ liệu liên quan, bốn giá trị cấu hình và bốn điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-02, UP-WAL-03, UP-WAL-04 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.3 (`docs/database/05-account-wallet.md`).
[3] Bản đặc tả nhiệm vụ thẻ và mã QR đã được duyệt ngày 28/10/2026, mục 1 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-28/SPECS.md`).
[4] Bản ghi kiểm thử của nhiệm vụ thẻ và mã QR, các ca về cấp mã, tra mã và nhật ký, kết quả ngày 28/10/2026 (`.vibe/UNI-28/TEST.md`).
[5] Kế hoạch triển khai nhiệm vụ thẻ và mã QR, mục 3, quyết định về khóa và cấu hình (`.vibe/UNI-28/PLAN.md`).
[6] Bản đặc tả nhiệm vụ thẻ và mã QR, mục 6, các đề xuất bổ sung (`.vibe/UNI-28/SPECS.md`).
[7] Bản đặc tả mục 4.15 của nhiệm vụ UNI-97, các câu trả lời của người phụ trách ngày 07/12/2026 về việc mở mã QR không kiểm số dư (`.vibe/UNI-97/SPECS.md`).
[8] Bản ghi kiểm thử mục 4.15 của nhiệm vụ UNI-97, ba ca mở mã QR, ngày 07/12/2026 (`.vibe/UNI-97/TEST.md`).
