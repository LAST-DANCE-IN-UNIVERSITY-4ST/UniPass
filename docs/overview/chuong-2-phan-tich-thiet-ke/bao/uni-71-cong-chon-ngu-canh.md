Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: Bản đặc tả màn chọn ngữ cảnh cổng, kế hoạch thực hiện, ghi chú chức năng mạng lưới (`.vibe/UNI-71/SPECS.md`, `.vibe/UNI-71/PLAN.md`, `.vibe/UNI-59/SPECS.md`)

# Chương 2 — Phân tích và thiết kế: Màn chọn ngữ cảnh cổng

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của màn chọn ngữ cảnh cổng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Chọn ngữ cảnh | Nhân viên mở trang cổng và chọn tuyến, điểm dừng, chiều và thiết bị | Nhân viên cổng | [1] |
| Đọc danh mục | Lấy ba danh sách tuyến, điểm dừng, thiết bị từ máy chủ | Nhân viên cổng | [1] [2] |
| Tóm tắt lựa chọn | Hiển thị mã và tên đã chọn, không gửi thao tác quẹt | Nhân viên cổng | [1] |
| Báo lỗi tải | Hiển thị thông báo khi không tải được danh mục | Nhân viên cổng | [1] |
| Hiển thị | Form dùng được trên máy tính và điện thoại | Nhân viên cổng | [1] |

Màn này không có nút quẹt hay cho đi, không có camera và không dùng token thiết bị [1].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Chiều lên và xuống là nhãn trên giao diện theo luồng demo, chưa gửi lên máy chủ [1] [3]. Giao diện web không tính cước [3]. Nhân viên đã đăng nhập trong khung ứng dụng mới vào được trang cổng [1]. Chức năng không có số tiền hay cự ly, nên không có ví dụ số.

## 2.3. Luồng xử lý

1. Nhân viên đã đăng nhập vào khung ứng dụng mở trang cổng. Người chưa đăng nhập không vào được [1].
2. Form gọi cùng lúc ba danh sách tuyến, điểm dừng và thiết bị rồi điền vào bốn ô chọn [4].
3. Khi bốn ô đều có giá trị, trang hiện một thẻ tóm tắt lựa chọn [4].
4. Trang không gọi lời gọi nào liên quan đến quẹt hoặc chuyến đi [4].

Nếu việc tải danh mục lỗi do mạng, trang hiện thông báo lỗi bằng ngôn ngữ đang chọn [1].

## 2.4. Dữ liệu liên quan

Chức năng không lưu dữ liệu mới. Nó chỉ đọc danh mục tuyến, điểm dừng và thiết bị đã có từ chức năng mạng lưới, và giữ lựa chọn của nhân viên trong bộ nhớ của trình duyệt [1] [2].

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: cách xác thực trang cổng bằng token thiết bị. Đặc tả đăng nhập yêu cầu token thiết bị, còn chức năng này giữ đăng nhập bằng tài khoản nhân viên theo lựa chọn của người phụ trách [1] [5].

**Kết đoạn.** Chương này gồm yêu cầu của màn chọn ngữ cảnh, quy tắc về chiều và đăng nhập, bốn bước xử lý, dữ liệu chỉ đọc và một điểm chưa chốt về xác thực thiết bị.

## Tài liệu tham chiếu

[1] Bản đặc tả màn chọn ngữ cảnh cổng, mục 1 và mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-71/SPECS.md`)
[2] Bản đặc tả chức năng "Hoàn thiện mạng lưới và dữ liệu seed", câu trả lời về danh sách chỉ đọc, duyệt ngày 02/11/2026. (`.vibe/UNI-59/SPECS.md`)
[3] Mô tả công nghệ và luồng demo, mục 2 và mục 4. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[4] Kế hoạch thực hiện màn chọn ngữ cảnh cổng. (`.vibe/UNI-71/PLAN.md`)
[5] Đặc tả yêu cầu đăng nhập, yêu cầu UP-IAM-07. (`docs/specs/kien/srs-01-dang-nhap.md`)
