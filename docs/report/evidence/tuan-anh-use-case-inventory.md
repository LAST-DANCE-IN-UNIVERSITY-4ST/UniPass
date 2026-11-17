# Danh sách chức năng của Tuấn Anh (Thu và Đo) để gen use case

Nguồn: `docs/api/openapi.json` và controller ở HEAD fefaade (code là chuẩn), `CLAUDE.md` (Tuấn Anh giữ Thu và, từ 16/11/2026, Đo), `docs/report/00-phan-cong.md`. Chưa ghi gì vào Doc. Tên use case là động từ của hành khách hoặc nhân viên (người làm trước).

## Module Thu

| Nhóm | Use case | Tác nhân chính | Ghi chú |
|---|---|---|---|
| T1 Ví và nạp tiền | Xem tài khoản đi lại của tôi (ví mở lần đầu dùng) | Hành khách | transit-accounts/mine |
| | Xem số dư ví | Hành khách | wallets/{id}/balance |
| | Đặt hoặc đổi mã PIN ví | Hành khách | wallets/{id}/pin |
| | Nạp tiền vào ví qua ZaloPay | Hành khách | top-up-requests, callback (đã viết 2.3.3) |
| | Nạp tiền trực tiếp vào ví | Hành khách hoặc nhân viên vận hành | wallets/{id}/top-up, quyền WALLET:TOPUP. Chờ chủ phần quyết có là luồng chính |
| | Xem sao kê ví | Hành khách | ledger |
| | Xem thống kê chi tiêu | Hành khách | spending-summary |
| T2 Thẻ và mã QR | Kích hoạt thẻ ảo | Hành khách | fare-media/app-qr |
| | Xem mã QR thẻ ảo (đổi mỗi 30 giây) | Hành khách | fare-media/{id}/qr |
| | Xem danh sách thẻ của tôi | Hành khách | fare-media/mine |
| | Khóa hoặc báo mất thẻ | Hành khách | fare-media/{id}/block |
| | Xin cấp thẻ vật lý | Hành khách | physical-card-requests |
| T3 Giá vé | Tính giá vé lượt | Hành khách (quẹt thẻ, xem gợi ý) | đã viết ở 2.2.3. Có cổng fares/quote công khai |
| | Xem căn cứ pháp lý của giá vé | Hành khách | fares/legal-basis |
| T4 Vé thời gian | Đặt mua vé | Hành khách | ticket-orders |
| | Thanh toán đơn vé bằng ví | Hành khách | ticket-orders/{id}/payments |
| | Xem vé đã mua | Hành khách | passenger-tickets/mine |
| | Hủy vé và nhận hoàn tiền | Hành khách | passenger-tickets/{id}/cancel |
| | Xem hóa đơn hoàn tiền | Hành khách | refund-receipts/{id} (UNI-90) |
| T6 Cước chuyến đi | Giữ cước, hoàn phần thừa, trừ cước metro | không có cửa riêng | do quẹt thẻ gọi; vẽ là các use case con của Quẹt thẻ lên xe, xuống xe |
| T7 Phân bổ DTi | Chạy phân bổ doanh thu vé thời gian | Nhân viên bù trừ | settlement-runs/{id}/allocation-jobs; controller thuộc Kiên, bộ tính thuộc Tuấn Anh |

## Module Đo

| Nhóm | Use case | Tác nhân chính | Ghi chú |
|---|---|---|---|
| Đ1 Mạng lưới và lịch chạy | Xem danh sách tuyến | Hành khách | routes |
| | Xem thứ tự điểm dừng của tuyến | Hành khách | routes/{id}/stop-sequence |
| | Xem danh sách điểm dừng | Hành khách | stops |
| | Xem lịch xe buýt | Hành khách | timetables |
| | Xem lịch tàu metro | Hành khách | metro-timetables |
| | Xem danh sách thiết bị soát vé | Nhân viên | afc-devices |
| | Tìm đường và xem gợi ý hành trình | Hành khách | journeys/recommend (UNI-91) |
| Đ2 Quẹt thẻ và chuyến đi | Quẹt thẻ lên xe hoặc vào ga | Hành khách | taps |
| | Quẹt thẻ xuống xe hoặc ra ga | Hành khách | taps |
| | Đăng nhập ca xe | Tài xế | vehicle-shifts |
| | Kết thúc ca xe | Tài xế | vehicle-shifts/{id}/end |
| | Xem ca xe đang chạy | Tài xế | vehicle-shifts/active |
| | Xem lịch sử chuyến đi của tôi | Hành khách | rides/mine |

## Không thuộc Tuấn Anh (không gen)

Đăng nhập và phân quyền, thông báo, kỳ bù trừ, sao kê nhà vận hành, nhật ký hệ thống (Kiên). Hồ sơ, giấy tờ, đối tượng ưu đãi, cảnh báo gian lận, thống kê quẹt thẻ cho nhân viên (Bảo).
