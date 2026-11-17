Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND Phụ lục I mục 3.4, Đặc tả Bán vé (UP-SALE-06, 07), Đặc tả Bù trừ (UP-CLR-03 đến 05, 09 đến 11), thiết kế cơ sở dữ liệu nhóm Bán vé mục 4.6 và nhóm Doanh thu mục 1, 4.3, 4.4, bảng câu hỏi nghiệp vụ (`docs/database/can-cu-qd-3316.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/specs/kien/srs-08-bu-tru.md`, `.vibe/UNI-32/SPECS.md`)

# Chương 1 — Hồ sơ thẻ cứng và phân bổ doanh thu vé thời gian

Phần này nói vì sao hệ thống nhận hồ sơ xin thẻ cứng và chia doanh thu của vé thời gian cho từng tuyến, các quy tắc chia theo công thức của thành phố, mục tiêu và phạm vi đã làm.

## 1.1. Bài toán

Người không dùng điện thoại thông minh, hoặc không muốn cài ứng dụng, vẫn cần đi xe buýt và metro. Họ đăng ký một thẻ chip vật lý bằng số căn cước công dân, số điện thoại và ảnh, rồi nhận thẻ tại quầy 1 Kim Mã hoặc nhận giao tận nơi [2][4].

Vé ngày, vé tuần, vé tháng liên thông cho hành khách trả một lần nhưng đi cả buýt và metro của nhiều nhà vận hành. Doanh thu của vé phải được chia lại cho các tuyến đã đi theo công thức của quyết định phương án vé liên thông [1]. Vé kéo dài qua nhiều tháng còn phải chia giá theo số ngày hiệu lực của từng tháng, vì mỗi tháng thuộc một kỳ bù trừ khác nhau [3][5].

Chức năng này làm bốn việc: nhận hồ sơ xin thẻ cứng; đọc danh sách vé thời gian đã kích hoạt cần chia; chia giá vé cho từng tháng và từng tuyến; lưu kết quả để bộ phận bù trừ đọc [3][6].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy tắc phân bổ và hồ sơ thẻ cứng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Công thức chia doanh thu | Doanh thu tuyến i bằng (số lần lên xe trên tuyến i nhân giá mở cửa, cộng tổng cự ly trên tuyến i nhân giá 1 km) chia tổng cùng loại trên mọi tuyến đã đi, nhân giá vé cần phân bổ; giá mở cửa và giá 1 km theo phương thức của tuyến | [1] |
| Loại vé cần phân bổ | Vé ngày, vé tuần, vé tháng liên tuyến, vé tháng đa phương thức, vé dài hạn | [1] |
| Số nguyên | Trọng số dùng số nguyên theo đơn vị một phần nghìn đồng (milli-VND) | [3] |
| Tổng khớp | Tổng các dòng của một cửa sổ bằng phần giá của cửa sổ đó | [3] |
| Một cửa sổ mỗi tháng | Vé có một cửa sổ phân bổ cho mỗi tháng dương lịch mà thời hạn vé chạm tới; phần giá của cửa sổ bằng giá đã trả nhân số ngày hiệu lực rơi vào tháng đó, chia số ngày hiệu lực của sản phẩm | [3] |
| Chỉ chuyến trong cửa sổ | Chỉ dùng chuyến của chính vé đó có ngày hoạt động trong cửa sổ | [3] |
| Cửa sổ không có chuyến | Tổng trọng số bằng 0 thì ghi vào quỹ chưa chia và không sinh dòng theo tuyến | [3] |
| Hồ sơ thẻ cứng | Nhận số căn cước, số điện thoại, ba ảnh, đối tượng, địa chỉ; giao tận nơi bắt buộc có địa chỉ | [2][4] |

Hai ca kiểm tra đã chốt: vé 300.000 đồng với trọng số 651.200 và 250.800 chia ra 216.585 và 83.415, tổng 300.000 [3][8]; vé tháng 500.000 đồng kích hoạt ngày 15/10, hiệu lực 30 ngày, chia thành 283.333 đồng cho tháng 10 và 216.667 đồng cho tháng 11, tổng 500.000 [3].

## 1.3. Mục tiêu của chức năng

1. Nhận hồ sơ thẻ cứng không cần đăng nhập, từ chối khi giao tận nơi mà thiếu địa chỉ (mục 2.2 và 3.3) [2][6].
2. Chia một số tiền theo trọng số nguyên, tổng các phần bằng số tiền, ra đúng 216.585 và 83.415 ở ca đã chốt (mục 2.2 và 3.3) [3][8].
3. Chia giá vé theo số ngày từng tháng, ra đúng 283.333 và 216.667 ở ca đã chốt (mục 2.2 và 3.3) [3].
4. Tính và lưu phân bổ cho từng cửa sổ, không ghi trùng, và để bộ phận bù trừ đọc được (mục 2.3 và 3.3) [3].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: nhận hồ sơ thẻ cứng, lưu ảnh cục bộ, băm số căn cước, đọc vé thời gian đã kích hoạt, hàm chia theo trọng số và theo ngày, tính và lưu phân bổ, hai thao tác đọc và đánh dấu cho bộ phận bù trừ [6].

Đã thiết kế nhưng chưa xây dựng: duyệt, sản xuất, giao thẻ cứng; lịch chạy tự động của tiến trình phân bổ (hiện gọi bằng tay); phần đo chuyến đi cung cấp dữ liệu chuyến thật; dòng tiền mặt thu hộ, đã bị bỏ khỏi phạm vi bắt buộc theo quyết định ngày 30/10/2026 [6][7].

Điểm này chưa được chốt: giao diện lấy chuyến của vé trong cửa sổ là đề xuất của phía Thu vì phần đo chuyến đi chưa có mã. Spec không nêu cách người phụ trách phần đo xác nhận lại.

**Kết đoạn.** Phần này nêu nhu cầu thẻ cứng và nhu cầu chia doanh thu vé thời gian, tám quy tắc kèm hai ca số đã chốt, bốn mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của Ủy ban nhân dân Thành phố Hà Nội, Phụ lục I mục 3.4 (chia doanh thu vé liên thông). Bản đọc lại ở mục 2.7. (docs/database/can-cu-qd-3316.md)
[2] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-06 và UP-SALE-07. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[3] Đặc tả yêu cầu phần Bù trừ, yêu cầu UP-CLR-03 đến UP-CLR-05 và UP-CLR-09 đến UP-CLR-11, cùng bảng ca kiểm tra. (docs/specs/kien/srs-08-bu-tru.md)
[4] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, mục 4.6 (hồ sơ thẻ vật lý). (docs/database/06-ticket-sales.md)
[5] Thiết kế cơ sở dữ liệu nhóm 08, Phân bổ doanh thu, vé miễn phí và bù trừ, mục 1, 4.3 và 4.4. (docs/database/08-revenue-clearing.md)
[6] Bảng câu hỏi nghiệp vụ của chức năng, các câu trả lời ngày 02/11/2026. (.vibe/UNI-32/SPECS.md)
[7] Đánh giá và phạm vi cơ sở dữ liệu, quyết định bỏ dòng tiền mặt thu hộ ngày 30/10/2026. (docs/database/00-danh-gia-va-pham-vi.md)
[8] Quy tắc nghiệp vụ đã chốt của dự án, bảng số bắt buộc. (CLAUDE.md)
