Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên (thông báo gắn vào cả ba module)
Người phụ trách: Kiên
Mã Jira: UNI-81
Nguồn tham chiếu: đặc tả chức năng thông báo và các câu trả lời của người dùng (`.vibe/UNI-81/SPECS.md`); thiết kế cơ sở dữ liệu miền thông báo (`docs/database/09-dispute-notification-report.md`); thiết kế bù trừ doanh thu (`docs/database/08-revenue-clearing.md`); đặc tả bù trừ (`docs/specs/kien/srs-08-bu-tru.md`); báo cáo rà soát vòng 1 (`.vibe/UNI-81/REVIEW.md`)

> Lưu ý cho người dán: chưa kết luận khớp đặc tả. Các điểm ghi "chưa chốt" phụ thuộc câu hỏi nghiệp vụ quan trọng của báo cáo rà soát chưa có đáp án. Phiên bản này không có hình vẽ: các sơ đồ cũ viết bằng Mermaid đã được thay bằng bảng và các bước đánh số, vì chưa có hình Visual Paradigm cho chức năng này.

# Chương 2 — Phân tích và thiết kế: chức năng thông báo

Chương này nêu các yêu cầu, quy tắc, luồng xử lý, dữ liệu và những điểm chưa chốt của chức năng thông báo.

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng thông báo

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Nhận thông báo từ sự kiện nghiệp vụ | Hai mươi mã thông báo; người nhận là chủ nghiệp vụ của sự kiện | Hành khách, nhân viên | [1] |
| Xem hộp thư | Danh sách thông báo của chính mình, có phân trang và lọc chưa đọc; đếm chưa đọc; đánh dấu đã đọc một hoặc tất cả; thông báo của người khác trả về "không tìm thấy" | Mọi tài khoản đã đăng nhập | [2] |
| Xem chi tiết một thông báo | Hộp thoại có tiêu đề, nội dung đầy đủ, giờ nhận, giờ đọc, trạng thái; mở ra thì đánh dấu đã đọc | Mọi tài khoản đã đăng nhập | [3] |
| Đặt kênh và giờ yên tĩnh | Bật hoặc tắt thư điện tử; đặt giờ bắt đầu và kết thúc yên tĩnh (cùng có hoặc cùng không); nhân viên không có trang này | Hành khách | [4] |
| Nhận tín hiệu tức thời | Luồng sự kiện một chiều xác thực bằng phiên đăng nhập; khi Redis (kho tin nhắn trong bộ nhớ dùng để báo tín hiệu) mất thì trình duyệt hỏi lại mỗi 30 giây | Mọi tài khoản đã đăng nhập | [5] |
| Gửi thư điện tử | Gửi tới địa chỉ thư đăng nhập của chủ tài khoản, thử lại tối đa 3 lần | Hệ thống | [6] |
| Dọn thông báo cũ | Xóa thông báo quá 90 ngày | Hệ thống | [7] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Quy tắc ghi và gửi:

- Thông báo được ghi trong cùng giao dịch của nghiệp vụ gọi. Giao dịch bị hủy thì không có thông báo nào [8].
- Tín hiệu Redis chỉ gửi sau khi giao dịch hoàn tất, chỉ mang mã tài khoản người nhận, không mang nội dung. Redis lỗi thì chỉ ghi nhật ký và nghiệp vụ không lỗi [5].
- Thông báo kênh trong ứng dụng được coi là đã gửi ngay khi ghi. Thông báo thư điện tử bắt đầu ở trạng thái chờ gửi, kèm thời điểm dự kiến gửi [6].
- Chưa có dòng lựa chọn kênh thì bật cả hai kênh. Tắt thư điện tử thì không tạo thông báo thư. Kênh trong ứng dụng không tắt được; thử tắt trả về lỗi 422. Nhân viên luôn nhận đủ [4].
- Giờ yên tĩnh chỉ giữ thư điện tử tới hết giờ, thông báo trong ứng dụng hiện ngay. Khoảng qua nửa đêm được tính đúng: với giờ yên tĩnh từ 22:00 đến 06:00, thư phát sinh lúc 23:00 được hẹn gửi lúc 06:00 hôm sau. Múi giờ lấy từ cấu hình [4].
- Gửi thư lỗi thì thử lại: sau lần thử thứ nhất chờ 1 phút, sau lần thứ hai chờ 5 phút, lần thứ ba lỗi thì chuyển sang trạng thái thất bại kèm thông điệp lỗi [6].
- Mẫu thiếu biến thì không tạo thông báo, hệ thống ghi nhật ký mức cảnh báo, và nghiệp vụ gọi vẫn thành công [9].
- Tiền trong nội dung viết dạng `8.595đ`, tính bằng số nguyên và từ chối số âm; khoảng cách viết theo kilômét từ số nguyên mét (6.400 m thành "6,4 km"); số căn cước công dân che, chỉ còn bốn số cuối; giờ theo múi giờ Việt Nam [10].
- Giữ thông báo 90 ngày; mốc xóa là ngày hôm nay trừ 90 ngày [7].

Quy tắc người nhận:

- Người nhận là chủ nghiệp vụ của sự kiện, không đoán thêm người khác. Không xác định được chủ thì không gửi và ghi nhật ký [11].
- Thông báo trừ cước chuyến đi chỉ gửi khi hành khách quét ra khỏi chuyến trả bằng ví; số tiền là cước đã ghi trên chuyến, không tính lại. Vé kỳ hạn, tiền mặt và chuyến không quét ra thì không báo [12].
- Thông báo kích hoạt vé chỉ gửi ở lần quét hợp lệ đầu tiên của vé kỳ hạn mới phát hành; mua xong dùng thông báo mua vé [13].
- Thông báo cần duyệt gửi cho người có vai trò và loại tổ chức đúng với bước duyệt, trừ người lập kỳ và trừ người đã ký ở phiên bản này [11] [14].
- Mọi bước của kỳ bù trừ (tính, tính lại, trình duyệt, mỗi lần ký, từ chối kể cả tự động, nhà vận hành xác nhận hoặc từ chối sao kê) đều báo các bên liên quan; không báo hai lần và không báo người vừa thao tác [15].
- Khi hệ thống tự từ chối kỳ vì dữ liệu đầu vào đổi, thông báo vẫn được lưu dù yêu cầu trả về lỗi xung đột [15] [16].
- Hộp thư chỉ của chủ tài khoản; mã tin của nhà cung cấp thư và thông điệp lỗi không lộ ra phản hồi [2].

Ví dụ có số. Thông báo trừ cước của chuyến metro tuyến 2A từ ga 1 đến ga 2 nêu số tiền 8.595 đồng, đúng cước đã ghi trên chuyến, hệ thống không tính lại [12] [17].

## 2.3. Luồng xử lý

Luồng ghi thông báo và đẩy tín hiệu:

1. Một nghiệp vụ (ví dụ duyệt hồ sơ) ghi dữ liệu của mình, rồi gọi giao diện thông báo trong cùng giao dịch [8].
2. Hệ thống đọc mẫu và lựa chọn kênh của người nhận, rồi điền biến vào mẫu [4] [9].
3. Nếu mẫu thiếu biến thì hệ thống ghi nhật ký cảnh báo và không tạo thông báo. Nếu đủ biến thì hệ thống ghi thông báo: kênh trong ứng dụng ở trạng thái đã gửi, thư điện tử ở trạng thái chờ gửi [6] [9].
4. Giao dịch hoàn tất hoặc bị hủy cùng nghiệp vụ [8].
5. Sau khi hoàn tất, hệ thống đẩy qua Redis một tín hiệu chỉ có mã người nhận; trình duyệt của người đó nhận tín hiệu qua luồng sự kiện và hỏi lại danh sách cùng số chưa đọc [5].

Luồng gửi thư điện tử và dọn dẹp:

1. Cứ 10 giây, bộ quét lấy các thông báo thư đã đến hạn gửi [18].
2. Với mỗi thông báo, hệ thống gửi thư tới địa chỉ đăng nhập của chủ tài khoản [6].
3. Nếu gửi được, thông báo chuyển sang đã gửi và ghi giờ gửi. Nếu lỗi, hệ thống hẹn gửi lại sau 1 phút hoặc 5 phút, và sau lần lỗi thứ ba đánh dấu thất bại [6].
4. Mỗi ngày nghiệp vụ, hệ thống xóa thông báo có ngày nghiệp vụ trước mốc hôm nay trừ 90 ngày [7].

Vòng đời một thông báo (Bảng 2.2).

Bảng 2.2. Trạng thái của một thông báo

| Trạng thái | Khi nào vào | Chuyển tiếp |
|---|---|---|
| Đã gửi | Thông báo trong ứng dụng vừa được ghi; hoặc thư gửi được | Sang đã đọc khi người nhận đọc |
| Chờ gửi | Thông báo thư vừa được ghi, có thể hẹn tới hết giờ yên tĩnh | Sang đã gửi khi gửi được; ở lại chờ gửi (hẹn lại sau 1 phút rồi 5 phút) khi lỗi lần 1 và 2; sang thất bại khi lỗi lần 3 |
| Thất bại | Thư lỗi lần thứ ba | Kết thúc, kèm thông điệp lỗi |
| Đã đọc | Người nhận đọc | Kết thúc |

Nguồn của Bảng 2.2: [6] [19].

## 2.4. Dữ liệu liên quan

Hệ thống lưu ba nhóm dữ kiện [20]:

- Mẫu thông báo: mỗi mẫu là một cặp (mã thông báo, kênh), có tiêu đề mẫu, nội dung mẫu chứa chỗ điền biến và cờ đang dùng. Một mẫu tạo ra nhiều thông báo, mỗi thông báo thuộc một mẫu.
- Thông báo đã tạo: nội dung đã điền biến, kênh, người nhận (một hành khách hoặc một nhân viên), dữ liệu kèm theo như đường dẫn và mã liên quan, trạng thái, số lần thử gửi, thời điểm hẹn gửi, giờ gửi và giờ đọc.
- Lựa chọn kênh của hành khách: mỗi hành khách có tối đa một dòng cho mỗi kênh, ghi bật hay tắt và khoảng giờ yên tĩnh. Nhân viên không có dòng này [4].

Bốn điểm khác thiết kế gốc (khóa chính và phân vùng, cột thời điểm tạo, cột đếm lần thử, ràng buộc duy nhất của mẫu) và quyết định của người dùng ở từng điểm được ghi trong nhật ký thay đổi thiết kế của tài liệu cơ sở dữ liệu. Không bảng hay cột nào bị xóa [21].

Hai mươi mã thông báo và kênh (Bảng 2.3).

Bảng 2.3. Mã thông báo, nơi phát và kênh [22]

| Nhóm | Nội dung thông báo | Phát khi | Kênh |
|---|---|---|---|
| Hành khách | Đã nhận hồ sơ định danh; đã nhận hồ sơ ưu đãi | Nộp hồ sơ | Trong ứng dụng |
| Hành khách | Kết quả duyệt định danh; kết quả duyệt ưu đãi | Duyệt hoặc từ chối hồ sơ | Trong ứng dụng, thư |
| Hành khách | Nạp ví thành công | Nạp ví thành công (trực tiếp và qua cổng thanh toán) | Trong ứng dụng |
| Hành khách | Nạp ví thất bại; mua vé; hủy vé; kích hoạt vé | Nạp ví thất bại hoặc quá hạn, mua, hủy, kích hoạt vé | Trong ứng dụng, thư |
| Hành khách | Trừ cước chuyến đi | Quét ra chuyến trả bằng ví | Trong ứng dụng |
| Nhân viên | Hồ sơ định danh được nộp; hồ sơ ưu đãi được nộp | Hành khách nộp hồ sơ | Trong ứng dụng, thư |
| Nhân viên | Sao kê sẵn sàng | Tính và tính lại kỳ | Trong ứng dụng, thư |
| Nhân viên | Kỳ được trình duyệt; một cấp đã ký; sao kê được xác nhận | Trình duyệt, ký chưa đủ, nhà vận hành xác nhận sao kê | Trong ứng dụng |
| Nhân viên | Cần duyệt; duyệt đủ; từ chối; sao kê bị nhà vận hành từ chối | Từng bước tương ứng của kỳ | Trong ứng dụng, thư |

Nguồn của Bảng 2.3: [22]. Mã thông báo khiếu nại của thiết kế gốc không dùng vì khiếu nại chưa xây dựng [1].

## 2.5. Điểm chưa chốt

Các điểm sau có trong sản phẩm nhưng chưa có đáp án của người dùng, nên không được viết thành quy tắc. Nguồn: báo cáo rà soát vòng 1 [23].

Bảng 2.4. Điểm chưa chốt của chức năng thông báo [23]

| Điểm | Hiện trạng | Ai quyết định |
|---|---|---|
| Kế toán nhà vận hành có được thấy tổng doanh thu và thực chi của cả kỳ, kể cả của tổ chức khác không | Hiện thông báo trình duyệt và duyệt đủ gửi tổng kỳ cho kế toán | Người dùng |
| Người nhận thông báo hồ sơ định danh và ưu đãi được nộp | Hiện là mọi nhân viên hoạt động có quyền duyệt tương ứng, không lọc theo tổ chức | Người dùng |
| Thế nào là "nhân viên FMC" | Hiện hiểu là nhân viên cùng tổ chức với người lập kỳ và có quyền đọc kỳ | Người dùng |
| Người duyệt cấp 2 còn lại khi một người cấp 2 đã ký | Không được báo nếu khác tổ chức với các bên liên quan | Người dùng |
| Chuyến cước 0 (miễn phí) | Hiện không báo | Người dùng |
| Trạng thái tài khoản của người duyệt và kế toán | Hai truy vấn ứng viên không lọc theo trạng thái tài khoản | Người dùng |

Thêm một điểm hai tài liệu chưa nhất quán: thiết kế gốc miền thông báo nói không nhúng số căn cước công dân trong nội dung, còn thông báo định danh nêu số này đã che còn bốn số cuối theo yêu cầu nội dung chi tiết của người dùng [24] [10]. Mức che chấp nhận được cần người dùng xác nhận.

**Kết đoạn.** Chương 2 gồm bảng yêu cầu, các quy tắc ghi, gửi và chọn người nhận kèm một ví dụ có số, hai luồng xử lý, bảng trạng thái, mô tả dữ liệu cùng bảng hai mươi mã thông báo và sáu điểm chưa chốt.

## Tài liệu tham chiếu

[1] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về danh sách sự kiện và người nhận, và mục ngoài phạm vi. (`.vibe/UNI-81/SPECS.md`)

[2] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về quyền và danh sách API. (`.vibe/UNI-81/SPECS.md`)

[3] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về xem chi tiết thông báo. (`.vibe/UNI-81/SPECS.md`)

[4] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về lựa chọn kênh và giờ yên tĩnh; thiết kế cơ sở dữ liệu miền thông báo, mục 4.6. (`.vibe/UNI-81/SPECS.md`, `docs/database/09-dispute-notification-report.md`)

[5] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về Redis và luồng sự kiện, và bảng hành vi về kiến trúc. (`.vibe/UNI-81/SPECS.md`)

[6] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thử lại khi gửi lỗi và địa chỉ thư nhận; thiết kế dữ liệu thông báo, mục 4.5. (`.vibe/UNI-81/SPECS.md`, `docs/database/09-dispute-notification-report.md`)

[7] Đặc tả chức năng thông báo, bảng hành vi về thời gian giữ 90 ngày; thiết kế kiểm toán hệ thống, bảng tham số. (`.vibe/UNI-81/SPECS.md`, `docs/database/11-system-audit.md`)

[8] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về nơi đặt hàng đợi gửi. (`.vibe/UNI-81/SPECS.md`)

[9] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về cách điền mẫu. (`.vibe/UNI-81/SPECS.md`)

[10] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về nội dung chi tiết và định dạng tiền. (`.vibe/UNI-81/SPECS.md`)

[11] Đặc tả chức năng thông báo, bảng hành vi về người nhận; thiết kế bù trừ doanh thu, mục 4.12 ràng buộc 1 và 2. (`.vibe/UNI-81/SPECS.md`, `docs/database/08-revenue-clearing.md`)

[12] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thời điểm gửi thông báo trừ cước. (`.vibe/UNI-81/SPECS.md`)

[13] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về thời điểm gửi thông báo kích hoạt vé. (`.vibe/UNI-81/SPECS.md`)

[14] Đặc tả bù trừ, yêu cầu về người duyệt từng cấp và người lập kỳ không tự duyệt. (`docs/specs/kien/srs-08-bu-tru.md`)

[15] Đặc tả chức năng thông báo, các câu trả lời của người dùng ngày 11/11/2026 về thông báo các bước của kỳ bù trừ. (`.vibe/UNI-81/SPECS.md`)

[16] Đặc tả bù trừ, yêu cầu về hệ thống tự từ chối kỳ khi dữ liệu đầu vào đổi. (`docs/specs/kien/srs-08-bu-tru.md`)

[17] Quy tắc nghiệp vụ đã khóa của dự án, bảng số bắt buộc: metro 2A ga 1 đến ga 2 là 8.595 đồng. (`CLAUDE.md`)

[18] Đặc tả chức năng thông báo, câu trả lời của người dùng ngày 11/11/2026 về chu kỳ quét. (`.vibe/UNI-81/SPECS.md`)

[19] Thiết kế dữ liệu thông báo, mục 4.5, các trạng thái của thông báo. (`docs/database/09-dispute-notification-report.md`)

[20] Thiết kế cơ sở dữ liệu miền thông báo, mục 4.4 đến 4.6. (`docs/database/09-dispute-notification-report.md`)

[21] Thiết kế cơ sở dữ liệu miền thông báo, mục 7 nhật ký thay đổi thiết kế. (`docs/database/09-dispute-notification-report.md`)

[22] Bản kế hoạch triển khai chức năng thông báo, mục danh sách mã thông báo và kênh; đặc tả chức năng thông báo, câu trả lời về mã nào gửi kênh nào. (`.vibe/UNI-81/PLAN.md`, `.vibe/UNI-81/SPECS.md`)

[23] Báo cáo rà soát vòng 1 chức năng thông báo, mục câu hỏi cho người dùng. (`.vibe/UNI-81/REVIEW.md`)

[24] Thiết kế cơ sở dữ liệu miền thông báo, mục 6 điểm 6 về không nhúng số căn cước. (`docs/database/09-dispute-notification-report.md`)
