Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-58
Nguồn tham chiếu: Kết quả kiểm thử và kế hoạch của chức năng chốt hợp đồng (`.vibe/UNI-58/TEST.md`, `.vibe/UNI-58/PLAN.md`)

# Chương 3 — Cài đặt và thử nghiệm: Chốt hợp đồng giữa các module

## 3.1. Cách triển khai

Chức năng chỉ cập nhật tài liệu và thêm một script kiểm tra. Máy chủ, giao diện và cơ sở dữ liệu không đổi [1].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình và không có lời gọi giữa giao diện và máy chủ [1].

## 3.3. Kiểm thử

Mười ca kiểm tra tài liệu và năm hành vi hợp đồng được kiểm bằng một script Node đọc các tài liệu đích và tìm các chuỗi đã chốt. Script chạy ngày 30/10/2026 và báo 15 trên 15 mục đạt [2].

Bảng 3.1. Kết quả kiểm tra tài liệu và hợp đồng

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Đọc hợp đồng giao diện, phần truy vấn mạng | Có hai hàm theo số thứ tự điểm dừng, có hàm lấy vùng và hàm lấy nhà vận hành | Câu trả lời duyệt về chữ ký hàm [1] | Có đủ | Đạt |
| Đọc danh sách bảng cần code của nhóm mạng | Có bảng tuyến - nhà vận hành | Câu trả lời duyệt về nhà vận hành [1] | Có | Đạt |
| Đọc mục B.1 của thiết kế chuyến đi | Miễn Vành đai 1 dùng loại "quyền miễn phí" và trạng thái "được miễn", không dùng giá trị mới | Câu trả lời duyệt về trạng thái miễn phí [1] | Đúng | Đạt |
| Đọc câu hỏi về thiếu tap-out ở hai tài liệu | Vé thời gian: demo không suy luận quên xuống; buýt ví: cự ly bằng cự ly tạm giữ | Câu trả lời duyệt về cự ly [1] | Đúng | Đạt |
| Đọc phần tiền mặt và vé lượt tại quầy | Không có trong demo | Câu trả lời duyệt về thanh toán [1] | Đúng | Đạt |
| Đọc phần cảnh báo gian lận | Chưa gắn số, cấm ghi cứng | Câu trả lời duyệt về ngưỡng [1] | Đúng | Đạt |
| Đọc phần chuyến đi | Có lưu dòng giá và biến thể lộ trình | Câu trả lời duyệt về dữ liệu chuyến [1] | Có | Đạt |
| Đọc phần nhận diện và dữ liệu mẫu | Chỉ mã QR; thiết bị mặc định ngoài Vành đai 1 | Câu trả lời duyệt [1] | Đúng | Đạt |
| Đọc phần cự ly ngược, mã chuyến và truy vấn chuyến | Thứ tự ngược là lỗi; mã chuyến do module Đo tạo; có danh sách trường | Câu trả lời duyệt [1] | Đúng | Đạt |
| Đọc phần dữ liệu trễ và nhóm vé tháng | Demo không có thời gian ân hạn; nhóm vé tháng chưa xây dựng | Câu trả lời duyệt [1] | Đúng | Đạt |
| Hành vi: hợp đồng truy vấn mạng sau cập nhật | Hai hàm theo thứ tự điểm còn nguyên, thêm vùng và nhà vận hành | Câu trả lời duyệt [1] | Đúng | Đạt |
| Hành vi: miễn Vành đai 1 | Cặp "quyền miễn phí" và "được miễn" | Câu trả lời duyệt [1] | Đúng | Đạt |
| Hành vi: vé thời gian quên xuống | Không suy ra cự ly mặc định trong demo | Câu trả lời duyệt [1] | Đúng | Đạt |
| Hành vi: phạm vi P0 | Bảng tuyến - nhà vận hành nằm trong nhóm mạng | Câu trả lời duyệt [1] | Đúng | Đạt |
| Hành vi: gửi lại lần quẹt | Mã chuyến ổn định, module Đo tạo khi mở chuyến | Câu trả lời duyệt [1] | Đúng | Đạt |

Tổng: 15 đạt, 0 không đạt, 0 chưa chạy [2].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (mỗi nhóm có câu trả lời đã duyệt): đạt, theo các ca về tài liệu nguồn [2]. Mục tiêu 2 (một chữ ký, một nghĩa): đạt, theo ca đọc hợp đồng giao diện và hành vi hợp đồng truy vấn mạng [2]. Mục tiêu 3 (kiểm bằng script có kết quả ghi lại): đạt, 15 trên 15 ngày 30/10/2026 [2].

## 3.5. Giới hạn

Phép kiểm chỉ xác nhận các chuỗi đã chốt có mặt trong tài liệu, không chạy hệ thống [2]. Mã cho mạng lưới, quẹt thẻ, chuyến đi và gian lận thuộc các chức năng sau [1].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Script kiểm tra chuỗi đã chốt | check-locks.mjs | .vibe/UNI-58/check-locks.mjs |
| Giao diện truy vấn mạng lưới | NetworkQuery | server/src/main/java/vn/unipass/service/NetworkQuery.java |
| Bảng tuyến - nhà vận hành | tblRouteOperator | docs/database/02-organization-network.md |

**Kết đoạn.** Chương này gồm cách triển khai chỉ trên tài liệu, bảng 15 ca kiểm tra với kết quả 15 đạt, đối chiếu ba mục tiêu, giới hạn của phép kiểm và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Chốt câu hỏi và hợp đồng liên module", mục 4, duyệt ngày 30/10/2026. (`.vibe/UNI-58/SPECS.md`)
[2] Kết quả kiểm thử của chức năng, lần chạy script ngày 30/10/2026. (`.vibe/UNI-58/TEST.md`)
