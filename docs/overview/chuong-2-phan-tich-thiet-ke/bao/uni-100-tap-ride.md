Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: Bản đặc tả chức năng quẹt thẻ và chuyến đi, thiết kế cơ sở dữ liệu nhóm sự kiện AFC và chuyến đi (`.vibe/UNI-100/SPECS.md`, `docs/database/07-afc-events-rides.md`)

# Chương 2 — Phân tích và thiết kế: Quẹt thẻ và chuyến đi

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng quẹt thẻ và chuyến đi

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-RIDE-01, UP-RIDE-02 | Ghép lần quẹt thành chuyến; gửi lại không tạo trùng | Nhân viên cổng, thiết bị | [1] |
| UP-RIDE-03 | Vé thời gian: quẹt xuống không trừ ví | Hành khách, nhân viên cổng | [1] |
| UP-RIDE-04, UP-RIDE-05, UP-RIDE-06 | Buýt điện tử: tạm giữ khi lên, hoàn khi xuống, quên xuống thì không hoàn | Hành khách | [1] |
| UP-RIDE-07 | Miễn cước buýt trợ giá khi lên trong Vành đai 1 | Hành khách | [1] |
| UP-PAX-03 | Cấp ưu đãi người cao tuổi theo ngày sinh bằng việc chạy hằng ngày | Hệ thống, hành khách | [2] |
| UP-AI-03 | Cảnh báo hai lần quẹt không thể đi kịp | Nhân viên giám sát | [3] |
| Truy vấn chuyến | Cung cấp cho phân bổ DTi số lần lên và cự ly của chuyến đã hoàn tất | Module Thu, module Chia & Duyệt | [4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Chọn người trả cước theo thứ tự sau [4]. Một: buýt trợ giá, điểm lên trong Vành đai 1, trong thời gian miễn thì chuyến được miễn, cước 0 [1] [4]. Hai: hành khách có quyền miễn phí còn hiệu lực thì chuyến được ưu đãi, cước 0 [4]. Ba: vé thời gian dùng được thì quẹt lên kiểm tra hạn và kích hoạt vé ở lần quẹt đầu, quẹt xuống không trừ ví, chuyến vẫn lưu để chia DTi [1] [4]. Bốn: nếu không thuộc ba trường hợp trên thì trả bằng ví [4].

Vé thời gian quên quẹt xuống: bản demo không suy luận, chuyến ở trạng thái mở và không vào DTi [4]. Buýt dùng ví quên xuống: không hoàn, số đã tạm giữ trở thành cước cuối [1] [4].

Demo chỉ nhận mã QR của ứng dụng, không nhận tiền mặt và không nhận lần quẹt muộn [4].

Cảnh báo gian lận. Ngưỡng thời gian tối thiểu giữa hai lần quẹt nằm trong cấu hình môi trường, không ghi cứng trong mã, giá trị demo là 60 giây [4]. Một chuyến chưa quẹt xuống có thời hạn mở tối đa cấu hình được, giá trị demo mặc định 2 giờ [4]. Cảnh báo chỉ báo, không ghi sổ và không đổi chuyến [4].

Ví dụ buýt 6 km. Hành khách có ví 100.000 đồng, lên ở điểm 1 và xuống ở điểm 2 cách 6 km. Cước thực là 3.000 + 450 × 6 = 5.700 đồng. Số tạm giữ khi lên tính từ điểm lên đến cuối tuyến, số hoàn là số tạm giữ trừ 5.700 đồng. Với tuyến mẫu, số tạm giữ là 9.750 đồng và số hoàn là 4.050 đồng [5] [6] [8].

Ví dụ metro. Hành khách dùng ví lên ở ga 1 và xuống ở ga 2 tuyến 2A bị trừ ròng 8.595 đồng [5].

## 2.3. Luồng xử lý

1. Nhân viên cổng quét mã QR của hành khách và gửi lần quẹt. Máy chủ chỉ nhận người đã đăng nhập có quyền quẹt tại cổng [4] [7].
2. Máy chủ kiểm tra lần quẹt này đã nhận chưa theo thiết bị, số thứ tự và ngày vận hành. Nếu đã nhận thì trả lại kết quả cũ, không tạo thêm và không trừ tiền [1] [4].
3. Với lần quẹt lên, máy chủ kiểm tra hành khách chưa có chuyến mở, chọn người trả cước theo mục 2.2, gọi ví nếu trả bằng ví, rồi ghi lần quẹt và một chuyến ở trạng thái mở [4].
4. Với lần quẹt xuống, máy chủ đóng chuyến, hoàn phần thừa cho ví nếu cần, rồi so thời gian với lần quẹt lên được chấp nhận trước đó để báo cảnh báo [4].
5. Cổng hiện kết quả cho đi hoặc từ chối kèm lý do [4].

Nếu thiếu số dư khi lên bằng ví thì lần quẹt bị từ chối [3].

## 2.4. Dữ liệu liên quan

Chức năng ghi lần quẹt, chuyến và cảnh báo gian lận. Một chuyến có một lần quẹt lên và không hoặc một lần quẹt xuống, mỗi lần quẹt thuộc một chuyến. Chuyến lưu người trả cước, trạng thái cước, số tạm giữ, cự ly và ngày vận hành [4]. Chức năng đọc quyền ưu đãi của hành khách và danh sách loại ưu đãi, và ghi quyền ưu đãi theo ngày sinh [4].

Sau rà soát ngày 03/11/2026 có hai bổ sung. Một: mỗi phương tiện nhận diện chỉ có một chuyến mở tại một thời điểm, để hai lần quẹt đồng thời không tạm giữ hai lần. Hai: loại tuyến có thêm giá trị "buýt du lịch", để tuyến du lịch không được miễn cước Vành đai 1 [4] [6].

## 2.5. Điểm chưa chốt

Việc tự chuyển chuyến mở quá hạn thành chuyến suy ra điểm xuống đã thiết kế và chưa xây dựng trong đợt demo, theo xác nhận của người phụ trách [6].

**Kết đoạn.** Chương này gồm bảy yêu cầu, thứ tự chọn người trả cước, quy tắc cảnh báo, hai ví dụ có số, năm bước xử lý, dữ liệu và một việc chưa xây dựng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần quẹt thẻ và chuyến đi, mục 3 (UP-RIDE-01 đến UP-RIDE-07). (`docs/specs/bao/srs-07-chuyen-di.md`)
[2] Đặc tả yêu cầu phần hành khách, mục 3 (UP-PAX-03). (`docs/specs/bao/srs-03-hanh-khach.md`)
[3] Đặc tả yêu cầu phần cảnh báo gian lận, mục 3 (UP-AI-03); và đặc tả phần chuyến đi, UP-RIDE-04. (`docs/specs/bao/srs-10b-canh-bao-gian-lan.md`)
[4] Bản đặc tả chức năng "Module Đo full luồng (nối Thu)", mục 1.2 và mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-100/SPECS.md`)
[5] Quy tắc nghiệp vụ đã khóa của dự án, mục "Mandatory figures" (buýt 6 km, metro ga 1 đến ga 2). (`CLAUDE.md`)
[6] Kết quả kiểm thử của chức năng, ca buýt 6 km (hoàn 4.050 đồng, cước 5.700 đồng); và thiết kế cơ sở dữ liệu nhóm 07, nhật ký thay đổi ngày 03/11/2026. (`.vibe/UNI-100/TEST.md`, `docs/database/07-afc-events-rides.md`)
[7] Bản đánh giá vòng hai của chức năng, câu trả lời về quyền gọi lời gọi quẹt, ngày 03/11/2026. (`.vibe/UNI-100/REVIEW-2.md`)
[8] Bản đặc tả chức năng "Hoàn thiện mạng lưới và dữ liệu seed", mục 4, câu trả lời về dữ liệu mẫu (số tạm giữ 9.750 đồng, số hoàn 4.050 đồng), duyệt ngày 02/11/2026. (`.vibe/UNI-59/SPECS.md`)
