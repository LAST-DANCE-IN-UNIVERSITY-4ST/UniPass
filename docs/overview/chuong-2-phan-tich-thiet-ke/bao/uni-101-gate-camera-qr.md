Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: Bản đặc tả chức năng quét QR bằng camera tại cổng (`.vibe/UNI-101/SPECS.md`, `.vibe/UNI-101/PLAN.md`)

# Chương 2 — Phân tích và thiết kế: Quét mã QR bằng camera tại cổng

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng quét mã QR tại cổng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Camera mặc định | Khi đã chọn ngữ cảnh, trang cổng hiện khung camera | Nhân viên cổng | [1] |
| Tự gửi quẹt | Khi đọc được mã, trang gửi quẹt một lần | Nhân viên cổng | [1] |
| Chống gửi kép | Hai lần đọc liên tiếp khi lần đầu còn đang gửi chỉ gửi một lần; có thời gian chờ 700 mili giây giữa hai lần chấp nhận | Nhân viên cổng | [1] |
| Ô dán | Có nút đổi giữa dán mã và dùng camera; dán mã vẫn gửi quẹt như trước | Nhân viên cổng | [1] |
| Camera lỗi | Khi không xin được quyền camera hoặc trình duyệt không hỗ trợ, trang tự chuyển sang ô dán | Nhân viên cổng | [1] |
| Không đổi máy chủ | Không đổi lời gọi quẹt và không lọc thiết bị theo điểm dừng | Nhóm phát triển | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Mã QR của hành khách đổi mỗi 30 giây, nên nhân viên cần đọc mã còn mới [2]. Giao diện chỉ hiện số tiền do máy chủ trả về, không tự tính [2] [3]. Thời gian chờ giữa hai lần chấp nhận đọc là 700 mili giây theo câu trả lời của người phụ trách [1]. Chức năng không có số tiền hay cự ly, nên không có ví dụ số.

## 2.3. Luồng xử lý

1. Nhân viên cổng chọn tuyến, điểm dừng, chiều và thiết bị, rồi bật camera [1].
2. Hành khách đưa mã QR trong màn thẻ của mình trước camera [1] [4].
3. Trang giải mã khung hình và, khi có chuỗi hợp lệ, gửi quẹt đến máy chủ một lần [1].
4. Trang hiện kết quả cho đi hoặc từ chối kèm chuyến, cước và số dư do máy chủ trả [1] [4].

Nếu camera lỗi hoặc không được cấp quyền thì trang tự mở ô dán, nhân viên không cần bấm nút trước [1] [4]. Nếu một lần gửi còn đang xử lý thì lần đọc tiếp theo bị bỏ qua [1].

## 2.4. Dữ liệu liên quan

Chức năng không ghi dữ liệu mới và không thay đổi cơ sở dữ liệu. Nội dung gửi đi là chuỗi mã QR và ngữ cảnh cổng đã dùng ở chức năng quẹt thẻ [1].

## 2.5. Điểm chưa chốt

Không có điểm chưa chốt.

**Kết đoạn.** Chương này gồm sáu yêu cầu, quy tắc về mã QR và thời gian chờ, bốn bước xử lý cùng hai nhánh lỗi, và dữ liệu không thay đổi.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Quét mã QR bằng camera tại cổng", mục 1 và mục 4 (câu trả lời duyệt ngày 04/11/2026). (`.vibe/UNI-101/SPECS.md`)
[2] Quy tắc nghiệp vụ đã khóa của dự án: mã QR của thẻ ảo đổi mỗi 30 giây. (`CLAUDE.md`)
[3] Mô tả công nghệ và luồng demo, mục 2: giao diện không tính cước. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[4] Kế hoạch thực hiện chức năng, mục về giao diện cổng. (`.vibe/UNI-101/PLAN.md`)
