Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-101
Nguồn tham chiếu: Kết quả kiểm thử, kế hoạch thực hiện và bản đặc tả của chức năng quét mã QR tại cổng (`.vibe/UNI-101/TEST.md`, `.vibe/UNI-101/PLAN.md`, `.vibe/UNI-101/SPECS.md`)

# Chương 3 — Cài đặt và thử nghiệm: Quét mã QR bằng camera tại cổng

## 3.1. Cách triển khai

Giao diện. Một thành phần quét mở camera, vẽ khung hình lên một vùng ảnh và dùng thư viện jsQR để giải mã. Thành phần này chờ 700 mili giây sau mỗi lần chấp nhận đọc [1]. Bảng điều khiển quẹt ở trang cổng nhận chuỗi mã, tự gửi quẹt một lần và chuyển sang chế độ dán khi camera báo lỗi [1] [2].

Máy chủ. Chức năng không đổi máy chủ và không đổi lời gọi quẹt [1].

Cơ sở dữ liệu. Chức năng không đổi cơ sở dữ liệu [1].

## 3.2. Giao diện và giao tiếp

Nhân viên cổng mở trang cổng, chọn ngữ cảnh và thấy khung camera. Hành khách đưa mã QR trước camera. Sau khi quét, trang hiện "Quẹt thành công" hoặc "Quẹt bị từ chối" kèm chuyến, cước và số dư do máy chủ trả về. Nếu camera lỗi, ô dán mã hiện ra. Nhân viên cũng có thể bấm nút dán mã để tự dán chuỗi, và bấm nút dùng camera để quay lại [2] [3].

Bảng 3.1. Lời gọi của trang cổng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Gửi lần quẹt với chuỗi mã QR đọc được hoặc dán | POST /taps | Nhân viên cổng có quyền quẹt tại cổng (GATE:TAP) |

## 3.3. Kiểm thử

Sáu bài kiểm thử Vitest chạy trên thành phần giao diện với camera và bộ giải mã giả, lần chạy ngày 04/11/2026, cả sáu đạt [3]. Giá trị mong đợi lấy từ câu trả lời trong bản đặc tả [1].

Bảng 3.2. Kết quả kiểm thử quét mã QR tại cổng

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Mở trang cổng đã có ngữ cảnh, chế độ mặc định | Hiện vùng camera, không hiện ô nhập mã hành khách | Câu trả lời về ô dán [1] | Đúng như mong đợi | Đạt |
| Bộ giải mã giả trả một chuỗi hợp lệ | Một lần gửi quẹt với chuỗi đó, hiện mã chuyến | Câu trả lời về tự gửi quẹt [1] | Đúng như mong đợi | Đạt |
| Bấm dán mã, dán chuỗi, bấm gửi quẹt | Gửi quẹt với chuỗi dán, như trước | Câu trả lời về ô dán [1] | Đúng như mong đợi | Đạt |
| Bộ giải mã giả đọc hai lần khi lần đầu còn đang gửi | Chỉ một lần gửi | Câu trả lời về chống quẹt kép [1] | Đúng như mong đợi | Đạt |
| Bộ giải mã giả báo lỗi camera | Tự chuyển sang ô dán, ô nhập mã hiện | Câu trả lời về ô dán [1] | Đúng như mong đợi | Đạt |
| Thời gian chờ giữa hai lần chấp nhận đọc | 700 mili giây | Câu trả lời về chống quẹt kép [1] | Đúng như mong đợi | Đạt |

Tổng: 6 đạt, 0 không đạt, 0 chưa chạy [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (camera mặc định, ẩn ô dán): đạt, theo ca chế độ mặc định [3]. Mục tiêu 2 (tự gửi quẹt một lần): đạt, theo ca bộ giải mã trả chuỗi [3]. Mục tiêu 3 (chống gửi kép): đạt, theo ca hai lần đọc khi đang gửi và ca thời gian chờ 700 mili giây [3]. Mục tiêu 4 (camera lỗi thì chuyển sang ô dán): đạt, theo ca báo lỗi camera [3]. Kết luận đối chiếu của bản đặc tả: khớp [1].

## 3.5. Giới hạn

Kiểm thử dùng camera giả. Thư viện giải mã không có ca kiểm riêng và được giả lập trong ca kiểm thử [1]. Spec không nêu kết quả chạy với camera thật. Chức năng chỉ kiểm bằng Vitest, không có kiểm thử trên trình duyệt [1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Thành phần quét camera | QrCameraScanner | frontend/src/features/gate/components/QrCameraScanner.tsx |
| Bảng điều khiển quẹt tại cổng | GateTapPanel | frontend/src/features/gate/components/GateTapPanel.tsx |
| Thư viện giải mã QR | jsqr | frontend/package.json |
| Thời gian chờ giữa hai lần đọc | SCAN_COOLDOWN_MS | frontend/src/features/gate/components/QrCameraScanner.tsx |
| Bài kiểm thử | GateTapPanel.test.tsx | frontend/tests/components/gate/GateTapPanel.test.tsx |

**Kết đoạn.** Chương này gồm cách triển khai ở giao diện, lời gọi quẹt, bảng 6 ca đạt, đối chiếu bốn mục tiêu và giới hạn của camera giả.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Quét mã QR bằng camera tại cổng", mục 4 (câu trả lời duyệt ngày 04/11/2026) và mục 6 (đối chiếu). (`.vibe/UNI-101/SPECS.md`)
[2] Kế hoạch thực hiện chức năng, mục 2 (các thành phần). (`.vibe/UNI-101/PLAN.md`)
[3] Kết quả kiểm thử của chức năng, lần chạy ngày 04/11/2026. (`.vibe/UNI-101/TEST.md`)
