Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-30
Nguồn tham chiếu: Đặc tả Bán vé, thiết kế cơ sở dữ liệu nhóm Bán vé và nhóm Tài khoản và ví, bảng câu hỏi nghiệp vụ và kế hoạch triển khai của chức năng (`.vibe/UNI-30/SPECS.md`, `.vibe/UNI-30/PLAN.md`)

# Chương 2 — Phân tích và thiết kế đơn vé, thanh toán, phát hành vé

Phần này nêu yêu cầu, quy tắc, thứ tự xử lý khi tạo đơn và khi thanh toán, dữ liệu lưu và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân là hành khách có tài khoản đi lại, đăng nhập và có quyền mua vé [4].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-SALE-01 | Lưu đơn, dòng đơn, vé và thanh toán | Hành khách | [1] |
| UP-SALE-02 | Giá dòng đơn chốt lúc đặt | Hành khách | [1] |
| UP-SALE-03 | Giá ưu tiên bằng 50% giá thường | Hành khách ưu tiên | [1] |
| UP-SALE-05 | Gửi lại cùng khóa không tạo thêm đơn và không trừ tiền lần hai | Hành khách | [1] |
| Thanh toán | Chỉ thanh toán bằng ví trong đợt này; thanh toán xong đơn thành đã thanh toán rồi đã phát vé | Hành khách | [4] |
| Giới hạn đơn | Mỗi dòng một vé, tối đa 3 dòng mỗi đơn, mỗi sản phẩm một dòng | Hành khách | [4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Mỗi dòng đơn ghi sản phẩm, hạng giá áp dụng, số lượng, đơn giá và thành tiền. Thành tiền của dòng bằng số lượng nhân đơn giá. Tổng đơn bằng tổng các dòng trừ giảm giá; giảm giá bằng 0 vì chưa có chương trình khuyến mãi [2][4].

Đơn giá lấy theo sản phẩm, hạng khách và ngày đặt, và được lưu cùng dòng giá làm bằng chứng nguồn [2]. Thanh toán dùng tổng đã lưu trên đơn, không tính lại theo giá hiện hành. Vì vậy đổi bảng giá sau khi đặt không làm đổi đơn cũ [1][4].

Số tiền tính bằng số nguyên đồng. Nếu phép nhân hoặc cộng tràn số thì hệ thống báo lỗi, không làm tròn [4].

Ví dụ lấy từ kiểm thử. Hành khách ưu tiên có ví 600.000 đồng mua một vé tháng: đơn giá 250.000 đồng, tổng đơn 250.000 đồng; sau thanh toán số dư là 350.000 đồng. Hành khách thường mua cùng sản phẩm với đơn giá 500.000 đồng. Với đơn hai dòng, vé ngày 50.000 đồng và vé tuần 200.000 đồng, tạm tính là 250.000 đồng [7].

## 2.3. Luồng xử lý

Tạo đơn:

1. Hệ thống kiểm tài khoản đi lại tồn tại, thuộc người gọi và đang hoạt động [4].
2. Hệ thống bọc phần còn lại trong dịch vụ khóa chống gửi trùng; khóa là bắt buộc, tối đa 70 ký tự [4].
3. Với mỗi dòng, hệ thống tìm sản phẩm, kiểm đó là vé thời gian bán được và lấy giá theo hạng khách [4].
4. Hệ thống tính thành tiền dòng và tổng đơn [4].
5. Hệ thống ghi đơn ở trạng thái chờ thanh toán cùng các dòng với giá đã chốt, chưa trừ tiền [4].

Thanh toán:

1. Hệ thống tìm đơn; nếu không có thì trả 404. Hệ thống kiểm người gọi là chủ tài khoản mua; nếu không thì trả 403. Hệ thống kiểm phương thức là ví [4].
2. Hệ thống khóa dòng đơn; nếu đơn không còn chờ thanh toán thì trả 409 [4].
3. Hệ thống ghi dòng thanh toán thành công rồi dòng ghi nợ vào sổ cái gắn mã đơn. Nếu số dư thiếu thì trả 422 và cả giao dịch hoàn tác, không để lại dòng nào [4].
4. Đơn chuyển sang đã thanh toán, hệ thống phát vé, rồi đơn chuyển sang đã phát vé [4].

Gửi lại cùng khóa ở cả hai luồng trả kết quả lần đầu [1]. Hai khóa khác nhau thanh toán cùng một đơn được tuần tự hóa bằng khóa dòng đơn: chỉ một lệnh thành công [5].

## 2.4. Dữ liệu liên quan

Một đơn có một hoặc nhiều dòng, mỗi dòng thuộc một đơn [2]. Một dòng đơn phát N vé, mỗi vé thuộc đúng dòng đã sinh ra nó [2]. Một đơn có thể có nhiều lần thử thanh toán, mỗi lần là một dòng thanh toán gắn với đơn [2]. Vé thời gian phát ra ở trạng thái đã phát, chưa có ngày hiệu lực, vì cả ba sản phẩm bán ra bắt đầu hạn ở lần quẹt đầu [2][3].

Mã đơn có dạng TO-năm-tháng-sáu chữ số, mã vé có dạng TK-năm-tháng-bảy chữ số; khi số thứ tự dài hơn độ rộng thì mã dài ra, không cắt [2][4]. Hai sequence của PostgreSQL cấp số thứ tự, và đây là bản di chuyển duy nhất của chức năng. Không có bảng hay cột nào bị đổi hoặc bỏ [5].

Dòng sổ cái ghi nợ gắn mã đơn thay vì mã thanh toán, theo thiết kế sổ cái; mã sổ cái được ghi lại trên dòng thanh toán [5][6]. Mã vé được sinh trong ứng dụng trước khi ghi cơ sở dữ liệu, nằm cùng giao dịch với việc đổi trạng thái đơn [2]. Cột khóa của đơn lưu SHA-256 của khóa đã ghép, vì cột giới hạn 80 ký tự [5].

## 2.5. Điểm chưa chốt

Một số quyết định thiết kế của kế hoạch (đơn tạo thẳng ở trạng thái chờ thanh toán bỏ qua trạng thái nháp, tuần tự hóa bằng khóa dòng, cách lưu khóa) chờ người phụ trách xác nhận [5]. Hành khách ưu tiên hiện được xác định qua một hàm giả của kiểm thử; mã quyền lợi của dòng đơn để trống đến khi phần xác minh đối tượng cung cấp hàm trả mã [4][5]. Chưa có hoàn tiền; trước khi làm, cần xử lý lỗi cột hướng thanh toán dài 2 ký tự không chứa được giá trị hoàn tiền [5].

## 2.6. Cập nhật ngày 07/12/2026: điều kiện mua vé ngày, tuần, tháng và bảng giá

Điều kiện mua. Vé ngày, vé tuần và vé tháng chỉ được tạo đơn khi hành khách đã xác thực danh tính và đã có ảnh khuôn mặt; thiếu một trong hai thì hệ thống từ chối với lỗi 422 và không tạo đơn. Vé lượt không đi qua đơn nên không chịu điều kiện này [8]. Căn cứ là quy định của đơn vị vận hành vé; số hiệu văn bản và điều khoản chưa có, người phụ trách sẽ bổ sung [8].

Thế nào là đã xác thực. Mức xác thực là xác thực điện tử bằng căn cước hoặc xác thực tại quầy, hoặc bản căn cước mới nhất đã được duyệt. Căn cước còn chờ duyệt không tính [8].

Thế nào là có ảnh khuôn mặt. Hai nguồn được tính. Một là ảnh mặt trước của căn cước đã được duyệt: ảnh chụp tại chỗ đã được nhân viên kiểm nên không đòi thêm ảnh riêng [8]. Hai là ảnh nằm trên hồ sơ ưu tiên đã được duyệt và còn hiệu lực, nghĩa là ngày hết hạn để trống hoặc chưa qua ngày hôm nay theo giờ Việt Nam [8]. Ảnh nằm trên hồ sơ còn chờ duyệt, hoặc trên hồ sơ đã hết hạn từ hôm qua, không tính; hồ sơ hết hạn đúng hôm nay vẫn tính [8].

Ví dụ kiểm thử. Căn cước đã duyệt không có ảnh, ảnh mặt trên hồ sơ ưu tiên đã duyệt hết hạn hôm qua: đơn bị từ chối. Cùng dữ liệu nhưng hết hạn đúng hôm nay: đơn được tạo [8][9].

Bảng giá cho màn mua vé. Hệ thống trả một lần giá chuẩn, giá ưu tiên và giá hành khách phải trả hôm nay cho từng vé thời hạn, bằng một truy vấn giá cho cả danh sách [8]. Giá lấy từ bảng giá đã nạp: ví dụ vé tháng 500.000 đồng, giá ưu tiên 250.000 đồng [9].

## 2.7. Lưu ý cho hành khách — đối chiếu hệ thống vé điện tử Hà Nội

Nội dung dưới đây ghi vào tài liệu thiết kế ngày 07/12/2026 để copy lên màn mua vé và hướng dẫn CSKH [10].

1. **Vé định kỳ (tháng, tuần, ngày)** mua hoặc gia hạn trực tuyến tại Hà Nội: thông lệ TRAMOC là **không** hoàn trả, rút tiền hay chuyển đổi loại vé; cần hiển thị rõ **trước** khi khách xác nhận thanh toán.
2. **Vé lượt qua ví:** mỗi chuyến buýt điện tử tạm giữ cước đến cuối tuyến khi lên xe và hoàn phần thừa khi xuống đúng cự ly — cùng nguyên tắc với mô tả công khai của TRAMOC [10].
3. **Mua vé trước khi có miễn giảm:** trên kênh trực tuyến HN, khách đã mua gói vé rồi mới được duyệt ưu tiên/miễn phí **thường không** được hoàn chênh lệch tự động; cần hướng dẫn liên hệ Trung tâm QL và Điều hành GT (1 Kim Mã, Giảng Võ; 0798.39.1998) cho trường hợp đặc biệt. **UniPass** (UNI-90) trong phạm vi demo **có** hoàn chênh lệch khi duyệt hồ sơ sau khi đã mua vé tháng — phải nói rõ đây là tính năng demo, không đồng nhất TRAMOC [10].
4. **Thứ tự khuyến nghị:** xác thực CCCD, nộp hồ sơ ưu tiên/miễn phí và chờ khoảng **2–5 ngày làm việc**, rồi mới mua vé ưu tiên hoặc vé liên thông [11].

**Kết đoạn.** Phần này nêu sáu yêu cầu, các quy tắc kèm ví dụ 250.000 đồng, luồng tạo đơn và thanh toán, dữ liệu lưu và các điểm chưa chốt của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-01, 02, 03, 05 và mục 1.5. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, Đơn hàng và Thanh toán, mục 3, 4.2 đến 4.5, mục 5. (docs/database/06-ticket-sales.md)
[3] Tài liệu công nghệ và demo, mục 3 và mục 4. (docs/specs/architecture/02-cong-nghe-va-demo.md)
[4] Bảng câu hỏi nghiệp vụ của chức năng đơn vé, các câu trả lời ngày 30/10/2026. (.vibe/UNI-30/SPECS.md)
[5] Kế hoạch triển khai của chức năng, các bước và các quyết định thiết kế. (.vibe/UNI-30/PLAN.md)
[6] Thiết kế cơ sở dữ liệu nhóm 05, Tài khoản giao thông và sổ cái. (docs/database/05-account-wallet.md)
[7] Báo cáo chạy kiểm thử của chức năng đơn vé, ngày 30/10/2026. (.vibe/UNI-30/TEST.md)
[8] Bản đặc tả mục 4.15 của nhiệm vụ UNI-97, các câu trả lời của người phụ trách ngày 07/12/2026 về điều kiện vé dài hạn và hiệu lực ảnh khuôn mặt (`.vibe/UNI-97/SPECS.md`).
[9] Bản ghi kiểm thử mục 4.15 của nhiệm vụ UNI-97, các ca vé dài hạn và bảng giá, ngày 07/12/2026 (`.vibe/UNI-97/TEST.md`).
[10] Thiết kế cơ sở dữ liệu nhóm 06, mục 1.1 Lưu ý thực tế hệ thống vé điện tử Hà Nội (TRAMOC), ghi ngày 07/12/2026. (`docs/database/06-ticket-sales.md`)
[11] Thiết kế cơ sở dữ liệu nhóm 03, quy tắc nghiệp vụ mục 5 thời gian xét duyệt. (`docs/database/03-passenger-identity-entitlement.md`)
