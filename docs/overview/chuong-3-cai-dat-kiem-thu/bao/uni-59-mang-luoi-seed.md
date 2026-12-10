Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: Kết quả kiểm thử và kế hoạch của chức năng mạng lưới (`.vibe/UNI-59/TEST.md`, `.vibe/UNI-59/PLAN.md`)

# Chương 3 — Cài đặt và thử nghiệm: Mạng lưới tuyến và dữ liệu mẫu

## 3.1. Cách triển khai

Cơ sở dữ liệu. Một bản di chuyển mới tạo bảng tuyến - nhà vận hành. Bản di chuyển cũ không bị sửa [1].

Máy chủ. Bản truy vấn mạng thật trả cự ly theo số thứ tự điểm, mã vùng của điểm và nhà vận hành của tuyến theo ngày. Khi số thứ tự điểm đến nhỏ hơn điểm đi, lỗi nghiệp vụ được trả về [1] [2]. Một bộ nạp dữ liệu mẫu chạy khi cờ cấu hình bật. Ba danh sách chỉ đọc cho tuyến, điểm dừng và thiết bị không đòi đăng nhập [2].

Giao diện. Chức năng không có màn hình [1].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình. Nhóm công cụ tài liệu API của máy chủ hiển thị ba lời gọi dưới nhóm module Đo [2].

Bảng 3.1. Các lời gọi của chức năng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy danh sách tuyến | GET /routes | Mọi người, không cần đăng nhập |
| Lấy danh sách điểm dừng | GET /stops | Mọi người, không cần đăng nhập |
| Lấy danh sách thiết bị quẹt thẻ | GET /afc-devices | Mọi người, không cần đăng nhập |

## 3.3. Kiểm thử

Mười một ca chức năng và năm ca hành vi được chạy bằng Maven trên các lớp kiểm thử mạng. Lần chạy ngày 02/11/2026 báo 23 bài kiểm thử, 0 lỗi [3]. Các giá trị mong đợi lấy từ bảng mét của đặc tả [4].

Bảng 3.2. Kết quả kiểm thử mạng lưới

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Bật dữ liệu mẫu, đếm điểm dừng | 8 điểm, đúng mã đã chốt | Câu trả lời về dữ liệu mẫu [4] | Đúng như mong đợi | Đạt |
| Tuyến buýt mẫu | Điểm 1 ở 0 m, điểm 2 ở 6.000 m, điểm 3 ở 15.000 m, ngoài Vành đai 1; hai điểm còn lại trong Vành đai 1 | [4] | Đúng như mong đợi | Đạt |
| Thiết bị quẹt thẻ mẫu | Gắn tại điểm đầu buýt, ngoài Vành đai 1 | [4] | Đúng như mong đợi | Đạt |
| Cự ly buýt từ điểm 1 đến điểm 2 | 6.000 m | [4] | Đúng như mong đợi | Đạt |
| Cự ly từ điểm 1 đến điểm cuối | 15.000 m | [4] | Đúng như mong đợi | Đạt |
| Số thứ tự điểm đến nhỏ hơn điểm đi | Lỗi nghiệp vụ về thứ tự điểm | Câu trả lời về lỗi thứ tự [4] | Đúng như mong đợi | Đạt |
| Mã vùng của điểm đầu buýt và của điểm trong Vành đai 1 | Ngoài Vành đai 1 và trong Vành đai 1 | [4] | Đúng như mong đợi | Đạt |
| Nhà vận hành của tuyến buýt và tuyến metro trong thời gian hiệu lực | Transerco và Metro | Câu trả lời về nhà vận hành [4] | Đúng như mong đợi | Đạt |
| Cự ly metro ga 1 đến ga 2 và ga 1 đến ga 12 | 700 m và 12.500 m | [4] | Đúng như mong đợi | Đạt |
| Gọi ba danh sách chỉ đọc | Trả 200; có tuyến buýt và metro; 8 điểm; ít nhất một thiết bị | Câu trả lời về danh sách chỉ đọc [4] | Đúng như mong đợi | Đạt |
| Tìm lời gọi thêm, sửa, xóa danh mục | Không có | Câu trả lời về phạm vi [4] | Không có lời gọi nào | Đạt |
| Năm hành vi của bản truy vấn mạng (cự ly, điểm cuối, thứ tự ngược, mã vùng, nhà vận hành) | Cùng các giá trị trên | [4] | Đúng như mong đợi | Đạt |

Tổng: 16 đạt, 0 không đạt, 0 chưa chạy [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (bảng tuyến - nhà vận hành và dữ liệu mẫu đúng số lượng): đạt, theo ca đếm điểm, tuyến buýt mẫu và thiết bị mẫu [3]. Mục tiêu 2 (bản truy vấn mạng cho các module khác): đạt, theo các ca cự ly, thứ tự ngược, mã vùng và nhà vận hành [3]. Mục tiêu 3 (danh sách chỉ đọc, không thao tác quản trị): đạt, theo ca gọi danh sách và ca tìm lời gọi thêm, sửa, xóa [3].

## 3.5. Giới hạn

Kết quả ghi nhận ngày 02/11/2026. Về sau bộ dữ liệu mẫu được thay đổi theo nhật ký thiết kế, và bản ghi kiểm thử không có lần chạy sau ngày đó [3] [5]. Việc tạo biến thể lộ trình mới khi đổi điểm dừng và màn hình quản trị mạng lưới chưa xây dựng [4].

Cập nhật 07/12/2026 (UNI-97, câu hỏi Q92 đến Q96). Bảng tuyến chỉ nhận mã phương tiện có trong bảng phương tiện: bản di chuyển `V55__route_mode_fk.sql` thêm khóa ngoại `FK_tblRoute_Mode` từ cột mã phương tiện của tuyến đến bảng phương tiện, chặn xóa phương tiện đang có tuyến, và thêm chỉ mục `IX_tblRoute_Mode`. Không đổi cột hay bảng nào, và bản di chuyển `V03` giữ nguyên. Thiết kế đã có quan hệ này từ trước, nhưng `V03` chưa tạo (`docs/database/02-organization-network.md`, mục 5 và nhật ký thiết kế ngày 07/12/2026). Chỉ bảng tuyến được thêm; ba bảng chuyến đi, phương tiện và dòng phân bổ vé tháng cũng thiếu khóa này và còn để mở (`.vibe/UNI-97/SPECS.md`, G-FK2). Kết quả kiểm thử của thay đổi này nằm ở `.vibe/UNI-97/TEST.md` (T-FK1 đến T-FK6, đạt); ngày chạy 07/12/2026 không nằm trong bảng 16 ca ở mục 3.3.

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bản truy vấn mạng thật | NetworkQueryImpl | server/src/main/java/vn/unipass/service/impl/NetworkQueryImpl.java |
| Giao diện truy vấn mạng | NetworkQuery | server/src/main/java/vn/unipass/service/NetworkQuery.java |
| Ba danh sách chỉ đọc | NetworkCatalogController | server/src/main/java/vn/unipass/controller/NetworkCatalogController.java |
| Bảng tuyến - nhà vận hành (di chuyển) | tblRouteOperator, V22__route_operator.sql | server/src/main/resources/db/migration/V22__route_operator.sql |
| Bộ nạp dữ liệu mẫu tại thời điểm chạy kiểm thử | NetworkDemoSeeder (đã thay đổi) | Không còn trong cây mã; bộ nạp hiện tại là RealNetworkSeeder tại server/src/main/java/vn/unipass/database/RealNetworkSeeder.java |
| Cờ cấu hình nạp dữ liệu mẫu | SEED_NETWORK_DEMO | Tệp cấu hình môi trường |
| Lớp kiểm thử | NetworkQueryImplTest, NetworkCatalogScenarioTest | server/src/test/java/vn/unipass |

**Kết đoạn.** Chương này gồm cách triển khai ở cơ sở dữ liệu và máy chủ, ba lời gọi chỉ đọc, bảng kết quả 16 đạt, đối chiếu ba mục tiêu, giới hạn về thay đổi sau ngày chạy và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch thực hiện chức năng, mục 1 và mục 3. (`.vibe/UNI-59/PLAN.md`)
[2] Kế hoạch thực hiện chức năng, mục 2 và mục 4 (các hàm và lời gọi chỉ đọc). (`.vibe/UNI-59/PLAN.md`)
[3] Kết quả kiểm thử chức năng, lần chạy ngày 02/11/2026. (`.vibe/UNI-59/TEST.md`)
[4] Bản đặc tả chức năng "Hoàn thiện mạng lưới và dữ liệu seed", mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-59/SPECS.md`)
[5] Thiết kế cơ sở dữ liệu nhóm 02, mục "Nhật ký thay đổi thiết kế", dòng ngày 10/11/2026. (`docs/database/02-organization-network.md`)
