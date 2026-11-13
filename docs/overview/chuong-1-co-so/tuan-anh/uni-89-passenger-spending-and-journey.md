Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh; phần quẹt thẻ và chuyến đi thuộc Đo (Bảo), làm trong cùng task theo yêu cầu của người dùng
Người phụ trách: Tuấn Anh (thống kê chi tiêu, sao kê ví); Bảo (màn quét AFC, hành trình mô phỏng) — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: `.vibe/UNI-89/SPECS.md`, `docs/de-xuat-flow-tap-in-tap-out.md`, `docs/specs/bao/srs-07-chuyen-di.md`, `docs/database/05-account-wallet.md`, `docs/database/07-afc-events-rides.md`

# Chương 1 — Cơ sở: tính năng phía hành khách (UNI-89)

## 1.1 Bối cảnh

Hành khách UniPass dùng một tài khoản, một ví và một thẻ QR trên xe buýt và metro. Sau khi quẹt thẻ, hành khách cần ba điều: biết chuyến đi đang diễn ra thế nào, biết mình đã chi bao nhiêu, và xem lại từng giao dịch như một biên lai. UNI-89 rà soát toàn bộ phần hành khách, kiểm tra lại luồng quẹt thẻ theo tài liệu đã chốt và bổ sung những chỗ còn thiếu ở mức đủ dùng, không xây hệ thống phức tạp.

## 1.2 Cơ sở nghiệp vụ

- Tiền là số nguyên đồng. Cước bus bằng 3.000 đồng cộng 450 đồng mỗi km; metro 8.000 đồng cộng 850 đồng mỗi km. Công thức nằm ở một nơi là backend Spring Boot; màn hình chỉ hiển thị số backend trả về.
- Xe buýt trả bằng ví giữ tiền khi lên xe đến cuối tuyến, hoàn phần dư khi xuống xe. Không quẹt xuống thì không hoàn và khoản giữ thành cước (`docs/database/07-afc-events-rides.md` §6 điểm 8).
- Quẹt lên lần hai khi chuyến trước còn mở sẽ đóng chuyến trước ở trạng thái `EXIT_INFERRED` với cước bằng số đã giữ.
- Chi tiêu của hành khách trong một kỳ gồm cước các chuyến đã xong trả bằng ví và tiền mua vé; tiền hoàn hiện riêng, không trừ vào tổng (SPECS Q12 b, Q15 a).
- Một số tính năng gợi ý từ trao đổi tham khảo (tìm hành trình bus kết hợp metro, tra soát giao dịch, cảnh báo số dư thấp) được ghi là thiết kế, chưa xây trong đợt này.

## 1.3 Phạm vi UNI-89

| Mã | Nội dung |
|---|---|
| C1, C2 | Khối "đang trên chuyến" và biên lai sau quẹt xuống: kiểm thử, thêm số tiền tạm giữ |
| C1b | Hành trình mô phỏng trên bản đồ, có nhãn "vị trí ước tính" |
| C3 | Chi tiết chuyến có timeline: kiểm thử, thêm ghi chú chuyến không quẹt xuống |
| C4 | Thống kê chi tiêu theo ngày, tháng, tuyến, loại phương tiện |
| S1–S4 | Sao kê ví gom theo ngày và trang bill chi tiết giao dịch |
| D1–D6 | Dashboard thống kê quẹt thẻ và chuyến đi cho nhân viên Transeco, Metro và Trung tâm quản trị vé (FMC) |
| G1–G4 | Màn quét AFC mô phỏng cho nhân viên: số thứ tự thiết bị, công tắc máy vào/máy ra, màn trạng thái lớn |

## 1.4 Dashboard cho nhân viên

Nhân viên cần biết: có bao nhiêu lượt quẹt, bao nhiêu chuyến đã xong, bao nhiêu chuyến đáng kiểm tra và cước ghi nhận là bao nhiêu. Nguyên tắc: số chuyến đếm theo chuyến, không lấy lượt quẹt lên trừ lượt quẹt xuống, vì khách có thể quẹt lại, mất kết nối hoặc quẹt xuống muộn. Một chuyến là một dòng chuyến đi; chưa có khái niệm chuyển tuyến và chặng. Cước tổng là "cước ghi nhận", không phải doanh thu ròng. Nhân viên Transeco chỉ thấy xe buýt, nhân viên Metro chỉ thấy metro; nhân viên Trung tâm quản trị vé (FMC) và nhà vận hành hệ thống vé liên thông thấy cả hai. Lượt quẹt bị từ chối được ghi riêng vào bảng `tblTapAttempt` (thêm vào nhóm P0 ngày 13/11/2026), không đổi bảng `tblTapEvent` và không tạo giao dịch tiền.

**Kết đoạn.** Chương này nêu cơ sở nghiệp vụ và phạm vi của UNI-89; phần thiết kế và cài đặt ở chương 2 và 3.
