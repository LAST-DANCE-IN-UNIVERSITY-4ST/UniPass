Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: Bản đặc tả chức năng quẹt thẻ và chuyến đi, thiết kế cơ sở dữ liệu nhóm sự kiện AFC và chuyến đi, đặc tả yêu cầu phần chuyến đi và phần hành khách (`.vibe/UNI-100/SPECS.md`, `docs/database/07-afc-events-rides.md`, `docs/specs/bao/srs-07-chuyen-di.md`, `docs/specs/bao/srs-03-hanh-khach.md`)

# Chương 1 — Quẹt thẻ, chuyến đi và cảnh báo gian lận

Chương này giải thích khoảng trống giữa module Thu và đường demo mà chức năng quẹt thẻ lấp, các quy định áp dụng, và phạm vi đã xây dựng.

## 1.1. Bài toán

Trước chức năng này, module Thu đã có ví với tạm giữ và hoàn cước, mã QR đổi mỗi 30 giây và vòng đời vé tháng, còn module Đo đã có mạng lưới tuyến và điểm dừng mẫu [1]. Hệ thống chưa có lời gọi nhận lần quẹt của nhân viên cổng và chưa ghi lần quẹt và chuyến vào cơ sở dữ liệu. Phần mã của phân bổ DTi đọc chuyến qua một bản truy vấn giả, nên số lần lên và cự ly của vé tháng không có dữ liệu thật [1].

Chức năng này nối các phần trên: nhận lần quẹt, ghép lần quẹt lên và xuống thành chuyến, chọn người trả cước, gọi ví của module Thu, cung cấp dữ liệu chuyến cho phân bổ DTi và báo cảnh báo khi hai lần quẹt không thể đi kịp [1].

Nếu không có luồng quẹt, ví và vé tháng không chạy trọn vòng với các số đã khóa của dự án: buýt 6 km cước 5.700 đồng và metro ga 1 đến ga 2 cước 8.595 đồng [2].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho quẹt thẻ và chuyến đi

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Ghép chuyến | Một chuyến có một lần quẹt lên và không hoặc một lần quẹt xuống | [3] |
| Gửi lại | Gửi lại cùng thiết bị, cùng số thứ tự, cùng ngày vận hành không tạo thêm lần quẹt và không trừ tiền lần nữa | [3] |
| Vé thời gian | Quẹt lên chỉ kiểm tra hạn; quẹt xuống không trừ ví; chuyến vẫn được lưu để chia DTi | [3] |
| Buýt điện tử | Tạm giữ cước đến cuối tuyến khi lên; hoàn phần thừa khi xuống; quên quẹt xuống thì không hoàn | [3] |
| Miễn cước Vành đai 1 | Điểm lên trong Vành đai 1, buýt trợ giá, từ 01/07/2026 đến 30/06/2027, không phải buýt du lịch thì cước bằng 0 | [3] |
| Ưu đãi người cao tuổi | Bắt đầu khi đủ 60 tuổi, không phải sau sinh nhật 61; cấp bằng việc chạy hằng ngày theo ngày sinh | [4] |
| Cảnh báo gian lận | Hai lần quẹt không đủ thời gian đi giữa hai điểm thì có một cảnh báo; máy không ghi số tiền | [5] |

## 1.3. Mục tiêu của chức năng

1. Máy chủ nhận lần quẹt của nhân viên cổng, lưu lần quẹt và chuyến, và không tạo trùng khi gửi lại (mục 2.3 và mục 3.3) [1] [3].
2. Buýt dùng ví được tạm giữ và hoàn cước đúng số: chuyến 6 km cước 5.700 đồng (mục 2.2 và mục 3.3) [2].
3. Metro dùng ví ga 1 đến ga 2 bị trừ ròng 8.595 đồng (mục 2.2 và mục 3.3) [2].
4. Vé thời gian không trừ ví khi quẹt xuống, và điểm lên trong Vành đai 1 có cước bằng 0 (mục 3.3) [3].
5. Có cảnh báo khi hai lần quẹt gần nhau hơn thời gian tối thiểu (mục 3.3) [1].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: nhận lần quẹt, ghép chuyến, chọn người trả cước, gọi ví, bản truy vấn chuyến thật cho phân bổ DTi, cấp ưu đãi theo ngày sinh, cảnh báo gian lận theo thời gian tối thiểu, màn thẻ QR, màn quẹt tại cổng, danh sách cảnh báo và cập nhật ngày sinh [1].

Đã thiết kế nhưng chưa xây dựng: việc chuyển chuyến mở quá hạn thành chuyến "suy ra điểm xuống" cho buýt dùng ví quên xuống; quy tắc giữ nguyên số đã tạm giữ vẫn đúng khi việc này được xây dựng [1] [6].

Không thuộc chức năng: tiền mặt trên xe, vé lượt bán tại quầy, thẻ NFC, và thay đổi cấu trúc dữ liệu, trừ hai bản di chuyển bổ sung sau rà soát [1].

**Kết đoạn.** Chương này nêu khoảng trống giữa module Thu và đường demo, bảy quy định áp dụng, năm mục tiêu và phạm vi, trong đó việc suy ra điểm xuống cho chuyến quên xuống chưa xây dựng.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Module Đo full luồng (nối Thu)", mục 1 và mục 2, duyệt ngày 02/11/2026. (`.vibe/UNI-100/SPECS.md`)
[2] Quy tắc nghiệp vụ đã khóa của dự án, mục "Locked business rules" và "Mandatory figures". (`CLAUDE.md`)
[3] Đặc tả yêu cầu phần quẹt thẻ và chuyến đi, mục 3 (UP-RIDE-01 đến UP-RIDE-07). (`docs/specs/bao/srs-07-chuyen-di.md`)
[4] Đặc tả yêu cầu phần hành khách, mục 1.5 và mục 3 (UP-PAX-03). (`docs/specs/bao/srs-03-hanh-khach.md`)
[5] Đặc tả yêu cầu phần cảnh báo gian lận, mục 1.1 và mục 3 (UP-AI-03). (`docs/specs/bao/srs-10b-canh-bao-gian-lan.md`)
[6] Thiết kế cơ sở dữ liệu nhóm 07, mục "Nhật ký thay đổi thiết kế", dòng ngày 03/11/2026. (`docs/database/07-afc-events-rides.md`)
