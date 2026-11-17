Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-44
Nguồn tham chiếu: Đặc tả nhiệm vụ khung giao diện, mục 1 và bảng câu hỏi [.vibe/UNI-44/SPECS.md]; Bản ghi giao hàng của nhiệm vụ [.vibe/UNI-44/DELIVERY.md]; Quyết định 3680/QĐ-UBND, Điều 12 và 14 [docs/database/can-cu-qd-3680.md]; Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5 [docs/specs/kien/srs-01-dang-nhap.md]

# Chương 1 — Khung giao diện chính và điều hướng theo loại tài khoản

Chương này nêu vì sao hệ thống cần một khung giao diện chung cho nhân viên và hành khách, các quy tắc điều hướng đã được duyệt, mục tiêu cần kiểm và phạm vi đã làm.

## 1.1. Bài toán

Sau khi đăng nhập, nhân viên và hành khách cần vào hai nơi khác nhau: nhân viên vào trang tổng quan, hành khách vào trang vé [1]. Mỗi nhóm có danh mục chức năng riêng: nhân viên có 7 mục vận hành và quản trị, hành khách có 5 mục dịch vụ cá nhân [2].

Khi nhiệm vụ này bắt đầu, các trang đích ấy chưa có và tạm hiện trang không tìm thấy [8]. Đặc tả đặt ra một khung giao diện thống nhất gồm thanh tiêu đề, thanh bên, thanh điều hướng cuối màn hình trên điện thoại và trang giữ chỗ, để các màn hình nghiệp vụ làm sau chỉ cần đặt nội dung vào khung [1].

## 1.2. Căn cứ pháp lý và quy định

Quyết định 3680/QĐ-UBND ngày 16/07/2024 xác định các chủ thể của hệ thống thu soát vé tự động gồm đơn vị quản trị, các đơn vị vận hành, đơn vị cung ứng dịch vụ và hành khách [4], và yêu cầu kiểm soát truy cập theo các lớp người dùng có quyền khác nhau [5]. Khung giao diện thực hiện yêu cầu này ở phía màn hình, còn máy chủ vẫn là nơi quyết định quyền [1].

Bảng 1.1. Quy tắc của khung giao diện và nguồn của quy tắc

| Quy tắc | Nội dung | Căn cứ |
|---|---|---|
| Danh mục của nhân viên | 7 mục: tổng quan, bù trừ, sao kê đơn vị, duyệt bù trừ, quản lý nhân viên, cổng soát vé, cảnh báo gian lận | Đặc tả khung giao diện, mục 1.2 và câu trả lời về danh sách đường dẫn [1][2] |
| Danh mục của hành khách | 5 mục: vé, thẻ và mã QR, ví điện tử, lịch sử chuyến đi, hồ sơ cá nhân | Đặc tả khung giao diện, mục 1.2 và câu trả lời về danh sách đường dẫn [1][2] |
| Chưa đăng nhập | Tự động chuyển về trang đăng nhập | Đặc tả khung giao diện, mục 1.5 [1] |
| Buộc đổi mật khẩu | Tài khoản bị buộc đổi mật khẩu được chuyển về trang đổi mật khẩu | Đặc tả khung giao diện, mục 1.5 [1]; yêu cầu UP-IAM-23 và UP-IAM-27 [6] |
| Sai loại tài khoản | Nhân viên vào trang của hành khách, hoặc ngược lại, thì tự động chuyển về trang chủ của loại tài khoản mình | Đặc tả khung giao diện, mục 1.5 và câu trả lời về kiểm soát điều hướng [1][2] |
| Điện thoại | Dưới 1024 pixel dùng ngăn kéo điều hướng cho cả hai nhóm; hành khách dưới 768 pixel có thêm thanh điều hướng cuối màn hình | Câu trả lời về trải nghiệm điện thoại [2] |
| Màu | Nền trang #f6f9f8; thanh tiêu đề và thanh bên #006b45; không dùng mã màu ngoài bộ màu của hệ thống thiết kế | Đặc tả khung giao diện, mục 1.1 [1] |
| Ngôn ngữ | Mọi chữ hiển thị có bản vi và en | Đặc tả khung giao diện, mục 1.6 [1] |
| Trang chưa có nội dung | Hiện thẻ giữ chỗ có tên trang, đường dẫn phân cấp và thông báo sẽ nối ở nhiệm vụ sau, không để lỗi trang không tìm thấy | Đặc tả khung giao diện, mục 1.4 [1] |

## 1.3. Mục tiêu của chức năng

1. Nhân viên và hành khách mỗi nhóm thấy đúng danh mục của mình (7 mục và 5 mục) [1][2]. Kết quả ở mục 3.3 và 3.4.
2. Người chưa đăng nhập, người bị buộc đổi mật khẩu và người vào sai trang được chuyển đến đúng nơi [1]. Kết quả ở mục 3.3 và 3.4.
3. Khung dùng được trên máy tính và điện thoại: thanh bên thu gọn được, ngăn kéo trên điện thoại, thanh điều hướng cuối màn hình cho hành khách [2]. Kết quả ở mục 3.3 và 3.4.
4. Chữ hiển thị đủ hai ngôn ngữ và màu đúng bộ màu [1]. Kết quả ở mục 3.3 và 3.4.

## 1.4. Phạm vi và giới hạn

Đã xây dựng:
- Khung gồm thanh tiêu đề, thanh bên, ngăn kéo và thanh điều hướng cuối màn hình, kèm kiểm soát truy cập theo phiên và loại tài khoản [1][3].
- Trang hồ sơ cá nhân và trang đổi mật khẩu đặt trong khung, cả hai nhóm cùng dùng [3].
- Trang giữ chỗ cho các chức năng chưa có nội dung nghiệp vụ [1][3].

Đã thiết kế nhưng chưa xây dựng:
- Nội dung nghiệp vụ của từng màn hình con, như nạp ví, quẹt ở cổng soát vé, chia doanh thu ở màn hình bù trừ. Các trang này chỉ là trang giữ chỗ [7].
- Chức năng của nút chuông thông báo trên thanh tiêu đề. Spec không nêu phần này.

Điểm này chưa được chốt: ba mục trong danh mục có tên khác nhau giữa các phần của đặc tả (trang vé, trang bù trừ, trang thẻ và mã QR). Người phụ trách cần chọn một tên, như nêu ở mục 2.5.

**Kết đoạn.** Mục 1.1 đến 1.4 nêu nhu cầu một khung giao diện chung sau đăng nhập, chín quy tắc ở Bảng 1.1, bốn mục tiêu cần kiểm, phạm vi đã xây dựng và một điểm chưa chốt về tên mục.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ khung giao diện (bảng điều khiển với thanh bên và thanh tiêu đề cho nhân viên và hành khách), mục 1 (mục 1.1 đến 1.7). (.vibe/UNI-44/SPECS.md)
[2] Đặc tả nhiệm vụ khung giao diện, mục 4, bảng câu hỏi: danh sách đường dẫn, kiểm soát điều hướng, trải nghiệm trên điện thoại, kèm câu trả lời của người phụ trách. (.vibe/UNI-44/SPECS.md)
[3] Bản ghi giao hàng của nhiệm vụ khung giao diện, mục 1 (tóm tắt các thành phần đã làm). (.vibe/UNI-44/DELIVERY.md)
[4] Quyết định 3680/QĐ-UBND ngày 16/07/2024 của UBND thành phố Hà Nội, Quy định về hệ thống thu soát vé tự động liên thông, Điều 14 (chủ thể). (docs/database/can-cu-qd-3680.md, mục 2)
[5] Quyết định 3680/QĐ-UBND ngày 16/07/2024, Điều 12 khoản 12.4 (kiểm soát truy cập, phân quyền theo vai trò). (docs/database/can-cu-qd-3680.md, mục 2)
[6] Đặc tả yêu cầu Đăng nhập và phân quyền (UP-SRS-01), bản 0.5, 23/10/2026, mục 3, yêu cầu UP-IAM-23 và UP-IAM-27. (docs/specs/kien/srs-01-dang-nhap.md)
[7] Đặc tả nhiệm vụ khung giao diện, mục 2 (ngoài phạm vi). (.vibe/UNI-44/SPECS.md)
[8] Đặc tả nhiệm vụ giao diện đăng nhập, bản 3, mục 1.4 (nơi đến sau đăng nhập, hai trang chưa có). (.vibe/UNI-14/SPECS.md)
