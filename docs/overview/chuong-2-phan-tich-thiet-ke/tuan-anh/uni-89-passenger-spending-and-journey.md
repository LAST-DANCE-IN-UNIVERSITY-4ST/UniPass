Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh; Đo (Bảo) cho phần quét AFC
Người phụ trách: Tuấn Anh; Bảo — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: `.vibe/UNI-89/SPECS.md` §4.8–4.10, `PLAN.md`

# Chương 2 — Phân tích và thiết kế: tính năng phía hành khách (UNI-89)

## 2.1 Thống kê chi tiêu (C4)

Một endpoint mới `GET /wallets/{transitAccountId}/spending-summary` nhận khoảng ngày, loại phương tiện và tuyến tùy chọn. Backend cộng tiền một lần và trả: tổng của kỳ, tổng của kỳ liền trước cùng độ dài, chuỗi theo ngày (kỳ không quá 31 ngày) hoặc theo tháng, và chi tiêu theo tuyến.

| Quy tắc | Nội dung |
|---|---|
| Chuyến được tính | `COMPLETED` hoặc `EXIT_INFERRED`, trả bằng ví, theo `BusinessDate` |
| Không tính | Chuyến đang mở, vé thời gian, miễn phí, hủy, tranh chấp, lỗi cước |
| Mua vé | Dòng sổ cái `TICKET_PURCHASE`, ngày theo giờ Việt Nam lúc ghi sổ |
| Tiền hoàn | Hiện riêng, không trừ vào tổng |
| Lọc phương tiện hoặc tuyến | Loại tiền mua vé và tiền hoàn khỏi tổng |
| Làm tròn | Không có; không tính trung bình tiền |

Danh sách chuyến của màn thống kê dùng `GET /rides/mine` với bộ lọc mới `routeId` để khớp tuyến đang lọc.

## 2.2 Sao kê ví

Danh sách gom theo ngày (giờ Việt Nam), mỗi dòng có biểu tượng theo loại, số tiền có dấu và nhãn trạng thái; "Xem thêm" thay cho phân trang. Bấm một dòng mở trang bill riêng `/wallet/transactions/{id}` (trạng thái, số tiền lớn, hành trình, đã giữ / đã hoàn / thực trả, mã giao dịch, số dư sau, chia sẻ, tải biên lai). Backend chưa có API lấy một dòng, nên trang nhận dòng từ bộ nhớ phiên khi bấm từ danh sách; mở thẳng bằng đường dẫn thì tìm trong 1.000 dòng gần nhất.

## 2.3 Hành trình mô phỏng (C1b)

Hệ thống không có vị trí xe thật. Với chuyến đang mở, biểu tượng bus hoặc tàu chạy thẳng từ điểm lên qua từng trạm đến cuối tuyến, mỗi chặng một khoảng giây cấu hình được (mặc định 5 giây để demo nhanh). Khi quẹt xuống, biểu tượng đứng ở điểm xuống. Màn luôn ghi "Vị trí ước tính, không phải vị trí xe thật".

## 2.4 Màn quét AFC mô phỏng

- Số thứ tự thiết bị lấy từ đồng hồ và luôn tăng, để tải lại trang không phát lại số cũ (server coi cùng thiết bị, cùng số, cùng ngày là một lần quẹt). Sau một lần quẹt lỗi, số được giữ để gửi lại không bị tính hai lần, nhưng chỉ dùng lại khi cùng mã QR, cùng chiều, cùng thiết bị, tuyến và điểm; khác thì cấp số mới.
- Chiều quẹt do nhân viên bật bằng công tắc "Máy vào / Máy ra" như cổng thật; màn không tự đổi chiều nên hai khách liên tiếp không bị nhầm.
- Cấu hình tuyến và điểm đặt máy lưu trong trình duyệt. Màn giữa lớn: sẵn sàng, thành công, cảnh báo, từ chối; kèm số tiền server trả; tự về "Sẵn sàng" sau 4 giây; có âm báo.

## 2.5 Ghi nhận lượt quẹt bị từ chối

Một lượt quẹt bị từ chối làm giao dịch của nó bị hoàn lại, nên không còn dòng nào trong `tblTapEvent`. Để nhân viên đếm và giải thích được, bảng riêng `tblTapAttempt` giữ mỗi lượt bị từ chối: thời điểm, thiết bị, tuyến, điểm, thẻ nếu đọc được, mã lỗi và thông điệp. `TapService.processTap` bọc phần xử lý cũ trong `try/catch AppException`; khi lỗi xảy ra, một thành phần ghi nhận lưu dòng bằng giao dịch riêng rồi lỗi gốc được ném tiếp như trước. Bảng không có khóa ngoại nên việc ghi không vướng ràng buộc dữ liệu (một lỗi khi ghi chỉ được ghi vào nhật ký, không che lỗi gốc), không tạo chuyến, không giữ hay hoàn tiền. Lượt từ chối trước ngày có bảng không được thống kê. Hai giới hạn: lượt gửi lại cùng một lần quẹt được đếm nhiều lần; và khi lọc theo phương tiện, lượt từ chối không xác định được tuyến (tuyến gửi lên không tồn tại) không thuộc phương tiện nào nên nhân viên Transeco hoặc Metro không thấy chúng (nhân viên FMC thấy khi không lọc).

## 2.6 Dashboard thống kê quẹt thẻ (nhân viên)

Một trang `/dashboard` có bộ lọc dùng chung (kỳ tối đa 90 ngày, phương tiện cho FMC, tuyến chọn nhiều, ga của đúng một tuyến), tám chỉ số so với kỳ trước và bốn tab.

| Khu | Nội dung |
|---|---|
| Chỉ số | Lượt quẹt lên, lượt quẹt xuống, chuyến hoàn tất, đang đi, quá hạn chưa quẹt xuống (kèm số chuyến hệ thống tự đóng), quẹt bị từ chối, tỷ lệ hoàn tất, tổng cước ghi nhận |
| Tổng quan | Lưu lượng theo giờ hoặc ngày, bản đồ nhiệt thứ × giờ, top 10 ga lên và xuống, phân bổ Bus và Metro (FMC), tuyến đông nhất, cặp ga đi - đến |
| Chuyến đi | Bảng chuyến với mã hành khách đã che; ngăn chi tiết: dòng thời gian, cước (đã giữ, đã hoàn, ghi nhận), các lần quẹt và thiết bị |
| Giao dịch quẹt | Từng lần quẹt: loại, tuyến, ga, thiết bị, kết quả, đồng bộ. Gộp hai nguồn: lượt chấp nhận (`tblTapEvent`) và lượt bị từ chối (`tblTapAttempt`), mỗi dòng có trường `source` là `EVENT` hoặc `ATTEMPT`; xuất CSV chống công thức bảng tính |
| Cần kiểm tra | Quẹt bị từ chối (từ bảng `tblTapAttempt`), chuyến quá hạn, chuyến hệ thống tự đóng, cảnh báo gian lận (chỉ khi xem toàn mạng, không lọc); chỉ xem, hiện tối đa 100 mục mới nhất |

Công thức: tỷ lệ hoàn tất = hoàn tất ÷ (hoàn tất + quá hạn + tự đóng); chuyến đang đi chưa tính. Quá hạn dùng giá trị `unipass.ride.max-open-hours` đã có trong cấu hình. Kỳ tối đa 90 ngày, không vượt hôm nay. Chỉ xuất CSV (tối đa 2.000 dòng mỗi lần; màn chưa báo khi bị cắt). Quyền xem: nhân viên Transeco và Metro bị khóa theo phương tiện của đơn vị; FMC và nhà vận hành hệ thống vé liên thông xem được cả bus và metro; tổ chức khác hiện cũng thấy toàn mạng (đã ghi nhận như một rủi ro). Các phần chưa làm, ghi là thiết kế: lưu bộ lọc, thời gian thực, báo cáo định kỳ, dự báo, xuất PDF và Excel, chuyển tuyến và chặng, gán người xử lý bất thường, chính sách tap theo tuyến (`TapPolicy`), vì cần thêm bảng hoặc dữ liệu chưa có.

**Kết đoạn.** Mọi con số tiền trên các màn đều do backend tính và trả; phía giao diện chỉ hiển thị và so sánh.
