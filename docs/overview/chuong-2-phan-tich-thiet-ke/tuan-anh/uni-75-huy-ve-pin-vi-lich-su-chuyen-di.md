Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-75
Nguồn tham chiếu: Tài liệu phân tích yêu cầu của chức năng; đặc tả yêu cầu Bán vé; thiết kế cơ sở dữ liệu nhóm bán vé, nhóm ví, nhóm sự kiện quẹt thẻ và chuyến đi (xem danh sách cuối file)

# Chương 2 — Phân tích và thiết kế: hủy vé, mã PIN ví, lịch sử chuyến đi và giao diện mới

Chương này nêu năm yêu cầu của chức năng, quy tắc hủy vé, mã PIN ví và giới hạn số tiền nạp, hai phần làm thay cho người phụ trách module khác, một lỗi cơ sở dữ liệu có sẵn, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Hủy vé | Hành khách tự hủy vé đã mua, bấm nút và được hoàn tiền ngay | Hành khách | [1] |
| Mã PIN ví | Mỗi lần nạp ví phải nhập mã PIN; có màn đặt và đổi PIN; số tiền nạp được kiểm chặt | Hành khách | [1] |
| Lịch sử chuyến đi | Liệt kê chuyến đi thật của hành khách, thay cho khung "đang phát triển" | Hành khách | [1] |
| Lập lịch phân bổ | Màn hình gọi các lệnh chạy phân bổ doanh thu đã có | Cán bộ có quyền chạy bù trừ | [1] |
| Giao diện mới | Làm lại sáu màn hình hành khách theo bảy ảnh mẫu thiết kế do người phụ trách cung cấp | Hành khách | [1] |

Bảng 2.1. Yêu cầu của chức năng

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

**Hủy vé và hoàn tiền.** Đặc tả Bán vé từng đặt việc hoàn tiền theo ngưỡng, cần hai người duyệt, ra ngoài phạm vi vì chưa có xác thực nhiều bước [2]. Yêu cầu hủy vé đụng vào quyết định này, vì vé đã mua là vé đã trả tiền. Người phụ trách chọn hướng đơn giản hơn để kịp hạn 20/11: hành khách tự hủy vé của mình, hệ thống hoàn 100% số tiền đã trả ngay, không qua duyệt [1]. Quyết định được ghi vào đặc tả Bán vé và nhật ký thay đổi thiết kế ngày 05/11/2026 [2][3].

Điều kiện được hủy gồm bốn ý [1]:

- vé ở trạng thái đã phát hành và chưa quẹt lần nào, vì với vé đã dùng chưa có công thức hoàn theo tỷ lệ nào được chốt;
- vé chưa đi vào vòng phân bổ doanh thu, tức trạng thái phân bổ là "không cần" hoặc "đang chờ", để không làm lệch số liệu đã phân bổ của module khác;
- chỉ chủ tài khoản tự hủy; việc chăm sóc khách hàng hủy hộ không làm trong chức năng này;
- chống hủy hai lần bằng cơ chế khóa chống gửi trùng đã có [4].

Cách hoàn tiền dùng các giá trị đã có sẵn trong thiết kế dữ liệu, không thêm giá trị mới. Loại thanh toán có sẵn giá trị hoàn tiền, và loại dòng sổ cái cũng có sẵn giá trị hoàn tiền [5]. Một lần hủy ghi một dòng sổ cái hoàn tiền ở chiều ghi có, ghi một dòng thanh toán hoàn tiền ở chiều chi ra với trạng thái thành công, rồi đổi trạng thái vé thành đã hủy. Mọi bước chạy trong một giao dịch, lỗi ở bước nào thì cả giao dịch quay lui [1].

Ví dụ: vé đã phát hành, chưa quẹt, chưa phân bổ, đã trả P đồng. Sau khi hủy, ví nhận lại đúng P đồng và vé chuyển sang đã hủy. Nếu vé đã quẹt lần đầu, hệ thống từ chối với mã 409, vì chưa có công thức hoàn cho trường hợp này [1]. Chức năng này không dùng số tiền khóa nào của dự án.

**Mã PIN ví.** Trước chức năng này, thiết kế dữ liệu không có bảng hay cột nào cho mã PIN. Đây là thay đổi thiết kế mới và đã được người phụ trách duyệt [1]. Mỗi tài khoản giao thông có tối đa một bản ghi PIN, gồm mã băm của PIN, thời điểm đặt, số lần sai liên tiếp và thời điểm hết khóa [1]. Mã băm dùng cùng cơ chế băm với mật khẩu đăng nhập đã có [1]. PIN gồm 6 chữ số. Sai 5 lần liên tiếp thì ví bị khóa 15 phút, theo hành vi của ví điện tử MoMo mà người phụ trách yêu cầu làm theo [1].

PIN chỉ áp cho hành động nạp tiền. Ba nút chuyển tiền, rút tiền và quét mã trong ảnh mẫu không có phần xử lý ở máy chủ trong phạm vi P0, nên hiện thành "sắp ra mắt" và không gọi lệnh thật [1].

Số tiền mỗi lần nạp từ 10.000đ đến 20.000.000đ và là bội số của 1.000đ [1]. Các ngưỡng này do người phụ trách chấp nhận theo đề xuất, chưa có nguồn khóa nào cho các con số [1]. Kiểm tra số tiền chạy ở cả máy chủ và trình duyệt. Trình duyệt chỉ cho gõ số vào ô nhập và có thêm một bước kiểm bội số [1].

Ví dụ theo các ca kiểm thử: PIN đúng và 50.000đ được chấp nhận. 9.000đ (dưới mức tối thiểu), 10.500đ (không là bội số của 1.000đ) và 20.000.001đ (vượt mức tối đa) đều bị từ chối với mã 400 [1].

Bản đầu chỉ kiểm định dạng 6 chữ số của PIN mà không bắt buộc có giá trị. Khi thân yêu cầu thiếu hẳn trường PIN, bước kiểm định dạng cho qua, bước băm PIN gặp giá trị rỗng và máy chủ trả lỗi 500 thay vì thông báo thiếu PIN với mã 400. Vòng rà soát thứ nhất xác nhận lỗi này ở mức Major, và nó được sửa bằng cách bắt buộc có giá trị ở hai trường PIN [6].

## 2.3. Luồng xử lý

Luồng hủy vé:

1. Hành khách bấm "Hủy vé" ở vé đã phát hành. Màn hình hiện hộp xác nhận ghi rõ số tiền hoàn [1].
2. Trình duyệt gửi lệnh hủy kèm khóa chống gửi trùng riêng cho từng vé [1].
3. Máy chủ kiểm tra theo thứ tự: vé thuộc về người gọi; vé ở trạng thái đã phát hành; trạng thái phân bổ là "không cần" hoặc "đang chờ" [1]. Vé của người khác trả mã 404 để không lộ vé của người khác [1]. Vé đã quẹt trả mã 409, vé đã vào phân bổ trả mã 409 [1].
4. Nếu đạt, máy chủ ghi sổ cái, ghi thanh toán hoàn tiền và đổi trạng thái vé trong một giao dịch [1].
5. Gọi lại với đúng khóa cũ trả lại kết quả cũ. Gọi với khóa khác khi vé đã hủy trả mã 409 [1].

Luồng nạp ví có PIN:

1. Nếu chưa đặt PIN, hành khách phải đặt PIN trước khi nạp. Máy chủ từ chối lệnh nạp khi chưa có PIN, mã 409 [1].
2. Hành khách nhập số tiền hợp lệ, rồi nhập PIN 6 số trong hộp thoại riêng, sau đó trình duyệt mới gọi lệnh nạp [1].
3. Nếu PIN sai, máy chủ trả mã 400 và tăng số lần sai. Số lần sai phải được ghi lại dù giao dịch ngoài bị quay lui [1].
4. Nếu PIN đúng, tiền được cộng và số lần sai được đặt lại về 0 [1].

Luồng xem lịch sử chuyến đi: hành khách mở màn lịch sử. Máy chủ trả từng trang chuyến đi của chính hành khách, chuyến mới nhất trước, gồm tên tuyến, ga, giờ và cước. Hệ thống đọc cước đã tính sẵn, không tính lại [1].

## 2.4. Dữ liệu liên quan

- Bản ghi PIN của ví: mã băm, thời điểm đặt, số lần sai liên tiếp và thời điểm hết khóa. Một tài khoản giao thông có tối đa một bản ghi, mỗi bản ghi thuộc một tài khoản [1].
- Vé đã phát hành: dùng trạng thái vé và trạng thái phân bổ để quyết định có được hủy [3].
- Thanh toán và sổ cái ví: nhận thêm một dòng hoàn tiền cho mỗi lần hủy [5].
- Chuyến đi: bảng này thuộc người phụ trách module Đo và chức năng này chỉ đọc [1][7].
- Kỳ bù trừ và lịch bù trừ: thuộc người phụ trách module Chia & Duyệt, chức năng chỉ gọi các lệnh có sẵn [1].

**Lỗi cơ sở dữ liệu có sẵn.** Cột hướng của dòng thanh toán rộng 2 ký tự. Ràng buộc kiểm tra của chính cột đó lại cho phép giá trị hướng chi ra gồm 3 ký tự. Ràng buộc này không thể thỏa mãn và chưa ai gặp, vì chưa chức năng nào ghi hướng chi ra trước khi có hủy vé [3]. Người phụ trách chọn mở rộng cột. Kiểu ký tự cố định 3 ký tự đệm khoảng trắng cho giá trị ngắn, làm việc đọc lại hướng thu vào bị lỗi khi chạy thử. Vì vậy kiểu cột được chọn là chuỗi độ dài thay đổi tối đa 3 ký tự, không đệm [1][3].

## 2.5. Điểm chưa chốt

- Khóa chống hủy đôi lấy mã vé làm khóa. Cách này chưa qua vòng duyệt nghiệp vụ riêng như đơn vé, nhóm xem lại khi duyệt [1].
- Giới hạn nạp 10.000đ đến 20.000.000đ và bội số 1.000đ là ngưỡng đề xuất, không có nguồn khóa. Nhóm có thể đổi nếu có số khác [1].
- Lập lịch tự động thật bằng bộ hẹn giờ ở máy chủ chưa xây, vì giờ chạy, chạy trùng và khóa kỳ là quyết định của người phụ trách module Chia & Duyệt. Mục này ghi là đã thiết kế nhưng chưa xây dựng [1][8].
- Màn lập lịch phân bổ và lịch sử chuyến đi do người phụ trách module Thu làm thay người phụ trách module Chia & Duyệt và module Đo theo yêu cầu của người phụ trách. Chủ của bảng gốc không đổi [1][7].

**Kết đoạn.** Chương này nêu năm yêu cầu, quy tắc hủy vé và hoàn 100%, quy tắc PIN 6 số khóa 15 phút sau 5 lần sai, giới hạn số tiền nạp, ba luồng xử lý, dữ liệu liên quan cùng một lỗi cột có sẵn, và bốn điểm chưa chốt.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, phần 1 (điều đã xác nhận), phần 2 (câu hỏi 1 đến 13 và câu trả lời của người phụ trách) và phần 3 (ngoài phạm vi), cập nhật tháng 11/2026. (.vibe/UNI-75/SPECS.md)

[2] Đặc tả yêu cầu phần Bán vé, mục 5.2 (ngoài phạm vi, kèm ghi chú đổi quyết định ngày 05/11/2026). (docs/specs/tuan-anh/srs-06-ban-ve.md)

[3] Thiết kế cơ sở dữ liệu nhóm bán vé, mục 4.2, 4.4 và mục 7 (nhật ký thay đổi thiết kế, hai dòng ngày 05/11/2026). (docs/database/06-ticket-sales.md)

[4] Tổng quan chức năng khóa chống gửi trùng, chương 2. (docs/overview/chuong-2-phan-tich-thiet-ke/tuan-anh/uni-29-khoa-chong-gui-trung.md)

[5] Thiết kế cơ sở dữ liệu nhóm ví và tài khoản, mục 4.5 (sổ cái bất biến, loại dòng có hoàn tiền và đảo). (docs/database/05-account-wallet.md)

[6] Biên bản rà soát vòng 1 của chức năng, phát hiện mức Major về thiếu giá trị PIN, ngày 06/11/2026. (.vibe/UNI-75/REVIEW.md)

[7] Thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi, mục 4.3 (bảng chuyến đi). (docs/database/07-afc-events-rides.md)

[8] Quy ước dự án, mục "Out of this delivery" (các phần đã thiết kế, chưa xây dựng). (CLAUDE.md)
