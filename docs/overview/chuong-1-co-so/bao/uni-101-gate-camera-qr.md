Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: Bản đặc tả chức năng quét QR bằng camera tại cổng, mô tả luồng demo, đặc tả module Đo (`.vibe/UNI-101/SPECS.md`, `docs/specs/architecture/02-cong-nghe-va-demo.md`, `docs/specs/bao/00-module-do.md`)

# Chương 1 — Quét mã QR bằng camera tại cổng soát vé

Chương này giải thích vì sao trang cổng cần đọc mã QR bằng camera thay cho việc dán chuỗi, quy định áp dụng và phạm vi của chức năng.

## 1.1. Bài toán

Luồng demo mô tả camera của máy tính nhìn vào mã QR trên điện thoại hành khách, và chỉ khi camera hỏng mới dùng ô dán chuỗi [1]. Sau chức năng quẹt thẻ, trang cổng dùng ô dán làm cách nhập chính thức và chưa có camera [2]. Như vậy hành khách phải sao chép chuỗi mã cho nhân viên, và buổi bảo vệ lệch khỏi kịch bản demo [1] [2].

Chức năng đưa camera làm cách lấy mã chính trên trang cổng. Mã đọc được vẫn gửi qua cùng lời gọi quẹt của nhân viên. Ô dán được ẩn mặc định, chỉ hiện khi nhân viên bấm nút dán mã hoặc khi camera lỗi [2].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho quét mã QR tại cổng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Màn cổng | Chọn tuyến, điểm, chiều; quét mã QR; ô dán chuỗi khi camera lỗi | [3] |
| Điều kiện camera | Camera cần đủ sáng; điện thoại cách ống kính khoảng một gang tay | [1] |
| Mã QR của hành khách | Đổi mỗi 30 giây | [4] |
| Ô dán | Chỉ dùng khi camera hỏng trong buổi bảo vệ; gọi cùng lời gọi quẹt | [1] |
| Cước | Giao diện web không tính cước | [4] [2] |

## 1.3. Mục tiêu của chức năng

1. Trang cổng hiện khung camera mặc định và ẩn ô dán (mục 3.3) [2].
2. Khi camera đọc được mã hợp lệ, trang tự gửi quẹt một lần (mục 3.3) [2].
3. Hai lần đọc liên tiếp khi lần đầu còn đang gửi chỉ tạo một lần gửi (mục 3.3) [2].
4. Camera lỗi thì trang tự chuyển sang ô dán (mục 3.3) [2].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: khung camera đọc mã, tự gửi quẹt, chặn gửi kép, chuyển sang ô dán khi lỗi, nút đổi giữa camera và ô dán [2].

Không thuộc chức năng: thay đổi máy chủ hoặc lời gọi quẹt, lọc thiết bị theo điểm dừng, thẻ NFC, đầu đọc phần cứng, và việc thay đổi chu kỳ 30 giây của mã [2].

Thư viện đọc mã là một thư viện JavaScript nhỏ do người phụ trách duyệt thêm vào danh sách thư viện được dùng; hai lựa chọn khác bị loại [2].

**Kết đoạn.** Chương này nêu bài toán thay ô dán bằng camera, các quy định về màn cổng và mã QR, bốn mục tiêu và phạm vi chỉ ở giao diện.

## Tài liệu tham chiếu

[1] Mô tả công nghệ và luồng demo, mục 4 (luồng demo, đoạn về camera và ô dán chuỗi). (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[2] Bản đặc tả chức năng "Quét mã QR bằng camera tại cổng", mục 1 đến mục 5 (câu trả lời duyệt ngày 04/11/2026). (`.vibe/UNI-101/SPECS.md`)
[3] Đặc tả module Đo, mục 6 (màn hình). (`docs/specs/bao/00-module-do.md`)
[4] Quy tắc nghiệp vụ đã khóa của dự án: mã QR của thẻ ảo đổi mỗi 30 giây, giao diện web không tính cước. (`CLAUDE.md`)
