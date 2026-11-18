Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: Bản đặc tả màn chọn ngữ cảnh cổng, mô tả luồng demo, đặc tả module Đo (`.vibe/UNI-71/SPECS.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md`, `docs/specs/bao/00-module-do.md`)

# Chương 1 — Màn chọn ngữ cảnh cổng soát vé

Chương này giải thích vì sao màn cổng soát vé cần cho nhân viên chọn tuyến, điểm dừng, chiều đi và thiết bị từ danh mục mạng lưới trước khi gắn thao tác quẹt.

## 1.1. Bài toán

Luồng demo yêu cầu nhân viên, trên máy tính, chọn tuyến, điểm lên và chiều lên hoặc xuống trước khi camera quét mã QR [1]. Máy chủ đã có ba danh sách chỉ đọc về tuyến, điểm dừng và thiết bị từ chức năng mạng lưới [2]. Trước chức năng này, trang cổng trong giao diện chỉ là một trang giữ chỗ không có nội dung [2].

Chức năng thay trang giữ chỗ bằng một form bốn ô chọn gọi ba danh sách đó. Chiều lên hoặc xuống chỉ là lựa chọn trên giao diện, chưa gửi lên máy chủ [2].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho màn cổng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Luồng cổng | Máy tính chọn tuyến, điểm, chiều lên hoặc xuống; sau đó quét mã QR | [1] |
| Cước | Giao diện không tính cước | [1] [3] |
| Xác thực cổng | Đặc tả đăng nhập yêu cầu xác thực thiết bị quẹt bằng token thiết bị, không bằng tài khoản người dùng | [4] |
| Phạm vi đã chọn | Trang cổng giữ trong khung ứng dụng và đăng nhập bằng tài khoản nhân viên; việc này lệch với yêu cầu xác thực thiết bị, người phụ trách đã chọn | [2] |
| Hiển thị | Dùng được trên cả máy tính và điện thoại | [2] |

## 1.3. Mục tiêu của chức năng

1. Nhân viên đăng nhập mở trang cổng và thấy bốn ô chọn lấy dữ liệu từ danh mục mạng (mục 2.3 và mục 3.3) [2].
2. Trang tóm tắt lựa chọn khi đủ bốn trường và không có thao tác quẹt (mục 3.3) [2].
3. Trang báo lỗi khi không tải được danh mục, và vẫn dùng được trên màn hình hẹp (mục 3.3) [2].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: form bốn ô chọn, phần tóm tắt, thông báo lỗi tải, hiển thị hai ngôn ngữ vi và en, và hai bộ kiểm thử tự động [2].

Đã thiết kế nhưng chưa xây dựng: quét mã QR, nút cho đi, ghi lần quẹt, xác thực bằng token thiết bị, vì máy chủ lúc đó chưa có lời gọi quẹt [1] [2].

Điểm này chưa được chốt: nơi lưu bản băm token thiết bị. Câu hỏi này còn mở trong đặc tả đăng nhập [4].

**Kết đoạn.** Chương này nêu bài toán thay trang giữ chỗ bằng form chọn ngữ cảnh, các quy định về luồng cổng, ba mục tiêu và phạm vi chưa gồm thao tác quẹt.

## Tài liệu tham chiếu

[1] Mô tả công nghệ và luồng demo, mục 4 (Luồng demo), bước 4 đến 7, và mục 2 về việc không tính cước trên giao diện. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[2] Bản đặc tả màn chọn ngữ cảnh cổng, mục 1 và mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-71/SPECS.md`)
[3] Quy tắc nghiệp vụ đã khóa của dự án: một công thức cước ở một máy chủ, giao diện web không tính cước. (`CLAUDE.md`)
[4] Đặc tả yêu cầu đăng nhập, yêu cầu UP-IAM-07 và câu hỏi 33, 35. (`docs/specs/kien/srs-01-dang-nhap.md`)
