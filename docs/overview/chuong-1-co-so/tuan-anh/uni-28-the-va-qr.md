Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, thiết kế cơ sở dữ liệu phần tài khoản và ví (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`, `docs/database/00-danh-gia-va-pham-vi.md`)

# Chương 1 — Một thẻ đang dùng và mã QR 30 giây

Phần này nói vì sao mỗi tài khoản chỉ có một thẻ đang dùng, vì sao thẻ ảo hiện mã QR được làm mới theo chu kỳ ngắn, vì sao giấy tờ căn cước không bị tính vào giới hạn, và phạm vi của chức năng.

## 1.1. Bài toán

Hành khách quẹt qua cổng soát vé bằng một phương tiện nhận diện: thẻ ảo hiện mã QR trên điện thoại, thẻ vật lý có chip NFC, hoặc căn cước công dân gắn chip. Mỗi phương tiện chỉ là chìa khóa trỏ về một tài khoản đi lại; tiền và vé nằm ở tài khoản, không nằm ở thẻ [1].

Hai vấn đề cần giải quyết. Một là nhiều thẻ cùng dùng được trên một tài khoản thì khó biết ai đang quẹt qua cổng, nên thiết kế chỉ cho một thẻ đang dùng trên mỗi tài khoản [1][2]. Hai là mã QR tĩnh bị chụp màn hình thì dùng lại được mãi, nên mã QR của thẻ ảo được làm mới mỗi 30 giây [1][2].

## 1.2. Căn cứ pháp lý và quy định

Chức năng này không có căn cứ pháp lý riêng. Quy định đến từ đặc tả yêu cầu và thiết kế cơ sở dữ liệu.

Bảng 1.1. Quy định về thẻ và mã QR

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Một thẻ đang dùng | Một tài khoản chỉ có một thẻ ảo hoặc một thẻ vật lý đang hoạt động tại một thời điểm | [2][3] |
| Đổi loại thẻ | Khóa thẻ cũ rồi mới kích hoạt thẻ mới | [2][3] |
| Căn cước | Căn cước dùng để soát vé miễn phí không tính vào giới hạn một thẻ | [2][3] |
| Người được dùng căn cước hoặc thẻ ảo để soát vé miễn phí | Người từ 60 tuổi trở lên và trẻ em dưới 6 tuổi | [3] |
| Mã QR của thẻ ảo | Chứa mã thẻ, thời điểm cấp và chữ ký; làm mới mỗi 30 giây; thiết bị cổng kiểm chữ ký bằng khóa công khai, không cần kết nối | [2][3] |
| Xác thực căn cước | Việc xác thực danh tính nằm ở danh mục danh tính hành khách; ở đây căn cước chỉ là phương tiện để quẹt | [3] |

Ví dụ kiểm tra đã chốt: kích hoạt thẻ thứ hai khi thẻ đầu còn hoạt động thì bị từ chối; mã QR đã quá 30 giây thì không dùng được nữa [2][4].

## 1.3. Mục tiêu của chức năng

1. Mỗi tài khoản có tối đa một thẻ ảo hoặc thẻ vật lý đang hoạt động, kể cả khi hai yêu cầu kích hoạt đến cùng lúc [4] (xem mục 3.3 chương 3).
2. Căn cước không chiếm chỗ của thẻ [4] (xem mục 3.3).
3. Đổi loại thẻ khóa thẻ cũ rồi kích hoạt thẻ mới trong một giao dịch; thẻ mới lỗi thì thẻ cũ vẫn dùng được [4] (xem mục 3.3).
4. Mã QR dùng được từ 0 đến dưới 30 giây sau khi cấp [4] (xem mục 2.2 chương 2 và mục 3.3).
5. Mã QR giả hoặc bị sửa bị từ chối [4] (xem mục 3.3).
6. Hành khách chỉ kích hoạt, khóa và lấy mã QR của thẻ chính mình [4] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: kích hoạt, khóa và đổi loại thẻ; cấp mã QR đổi mỗi 30 giây; tra từ mã QR ra tài khoản và thẻ; bốn lời gọi cho hành khách đã đăng nhập [4].

Đã thiết kế nhưng chưa xây dựng: bảng lịch sử gắn thẻ; hồ sơ đăng ký thẻ vật lý và giao thẻ; thẻ ngân hàng EMV, vé giấy và tem QR; quản lý khóa bằng dịch vụ quản lý khóa; màn hình danh sách thẻ của hành khách trên điện thoại [2][4]. Kích hoạt thẻ vật lý và căn cước của nhân viên quầy chưa có lời gọi qua HTTP vì chưa có quyền riêng cho nhân viên [4].

Điểm này chưa được chốt: nhiệm vụ gốc nhắc một câu hỏi chặn không tìm thấy trong tài liệu. Người phụ trách chọn coi câu đó đã được bao phủ bởi cách kích hoạt thẻ, cách ký và cách tra mã QR; nếu đó là câu khác thì phải sửa đặc tả [4].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán một thẻ và mã QR 30 giây, sáu quy định, sáu mục tiêu, phạm vi đã làm và điểm chưa chốt về câu hỏi chặn của nhiệm vụ gốc.

## Tài liệu tham chiếu

[1] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.3 (`docs/database/05-account-wallet.md`).
[2] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-02, UP-WAL-03, UP-WAL-04 và mục 3.1, 3.2 (`docs/specs/tuan-anh/srs-05-vi.md`).
[3] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.3, đoạn về một thẻ đang dùng và mã QR động (`docs/database/05-account-wallet.md`).
[4] Bản đặc tả nhiệm vụ thẻ và mã QR đã được duyệt ngày 28/10/2026, mục 1, 2 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-28/SPECS.md`).
