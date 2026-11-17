Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-100
Nguồn tham chiếu: Kết quả kiểm thử và kế hoạch của chức năng quẹt thẻ và chuyến đi (`.vibe/UNI-100/TEST.md`, `.vibe/UNI-100/PLAN.md`, `.vibe/UNI-100/DELIVERY.md`)

# Chương 3 — Cài đặt và thử nghiệm: Quẹt thẻ và chuyến đi

## 3.1. Cách triển khai

Cơ sở dữ liệu. Chức năng ghi vào các bảng lần quẹt, chuyến và cảnh báo gian lận đã có từ trước, và ghi quyền ưu đãi. Sau rà soát có hai bản di chuyển bổ sung: một ràng buộc một chuyến mở cho mỗi phương tiện nhận diện, và thêm loại tuyến buýt du lịch [1] [2].

Máy chủ. Một dịch vụ quẹt thẻ nhận lần quẹt, ghép chuyến, chọn người trả cước và gọi ví của module Thu. Một bản truy vấn chuyến thật thay bản giả cho phân bổ DTi, chỉ lấy chuyến đã hoàn tất. Một việc chạy hằng ngày cấp và đóng ưu đãi theo ngày sinh. Một bộ tính cảnh báo so thời gian giữa hai lần quẹt với ngưỡng cấu hình [3]. Một bộ nạp dữ liệu điền danh mục ưu đãi khi bảng còn trống [3].

Giao diện. Màn thẻ của hành khách hiển thị mã QR đổi mỗi 30 giây. Màn cổng thêm bước quẹt vào form chọn ngữ cảnh. Màn cảnh báo gian lận liệt kê cảnh báo cho nhân viên. Màn hồ sơ cho cập nhật ngày sinh [3] [4].

## 3.2. Giao diện và giao tiếp

Hành khách mở màn thẻ để lấy mã QR. Nhân viên cổng chọn ngữ cảnh, dán hoặc quét chuỗi QR và gửi lần quẹt, rồi thấy kết quả cho đi hoặc từ chối kèm lý do. Nhân viên giám sát mở danh sách cảnh báo. Hành khách cập nhật ngày sinh ở hồ sơ. Giao diện đã được duyệt ngày 02/11/2026 [4] [5].

Bảng 3.1. Các lời gọi của chức năng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Gửi lần quẹt lên hoặc xuống | POST /taps | Nhân viên cổng có quyền quẹt tại cổng (GATE:TAP) |
| Xem danh sách cảnh báo gian lận | GET /fraud-alerts | Nhân viên có quyền xem cảnh báo (FRAUD:VIEW) |
| Cập nhật ngày sinh trong hồ sơ | PATCH /passengers/me/profile | Hành khách đã đăng nhập |

Tài liệu API của ba lời gọi đã được xuất ngày 03/11/2026 [5].

## 3.3. Kiểm thử

Các ca máy chủ được chạy bằng Maven trên các lớp kiểm thử quẹt thẻ, truy vấn chuyến và miễn cước Vành đai 1, còn màn hình được duyệt bằng tay. Lần chạy ngày 02/11/2026, 9 bài kiểm thử đạt [5]. Ca vé tháng chạy thủ công ngày 03/11/2026 [6]. Giá trị mong đợi lấy từ đặc tả và các số đã khóa của dự án [6] [7].

Bảng 3.2. Kết quả kiểm thử quẹt thẻ và chuyến đi

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Buýt 6 km bằng ví 100.000 đồng, lên điểm 1, xuống điểm 2 | Tạm giữ từ điểm 1; hoàn 4.050 đồng; cước 5.700 đồng | Quy tắc đã khóa và bài buýt 6 km của spec [7] | Đúng như mong đợi | Đạt |
| Buýt chỉ quẹt lên | Không có dòng hoàn | Yêu cầu về quên quẹt xuống [8] | Đúng như mong đợi | Đạt |
| Vé thời gian, quẹt lên và xuống ở metro (chạy tay) | Số dư không đổi; chuyến hoàn tất | Yêu cầu về vé thời gian [8] | Đúng như mong đợi | Đạt |
| Buýt, lên tại điểm trong Vành đai 1 trong thời gian miễn | Cước 0, trạng thái được miễn | Yêu cầu miễn Vành đai 1 [8] | Đúng như mong đợi | Đạt |
| Gửi lại cùng số thứ tự thiết bị | Một dòng lần quẹt; không tạm giữ hai lần | Yêu cầu gửi lại [8] | Đúng như mong đợi | Đạt |
| Metro dùng ví, vào ga 1, ra ga 2 | Trừ ròng 8.595 đồng | Số đã khóa của dự án [7] | Đúng như mong đợi | Đạt |
| Vé có chuyến hoàn tất trong cửa sổ ngày | Số lần lên và cự ly của chuyến để phân bổ DTi | Câu trả lời về truy vấn chuyến [6] | Đúng như mong đợi | Đạt |
| Hai lần quẹt gần nhau hơn thời gian tối thiểu | Một cảnh báo hai lần quẹt không thể đi kịp | Câu trả lời về ngưỡng cảnh báo [6] | Đúng như mong đợi | Đạt |
| Cửa sổ miễn cước: từ 01/07/2026 đến 30/06/2027 | Miễn đúng trong cửa sổ | Yêu cầu miễn Vành đai 1 [8] | Đúng như mong đợi | Đạt |
| Trọng số chuyến cho một lần lên | Bằng giá trị của bộ tính phân bổ DTi, 8.595.000 | Bộ tính phân bổ DTi của module Thu [6] | Đúng như mong đợi | Đạt |
| Màn quẹt tại cổng | Gửi lần quẹt đến máy chủ | Duyệt giao diện ngày 02/11/2026 [6] | Đã duyệt | Đạt |

Tổng: 11 đạt, 0 không đạt, 0 chưa chạy [6].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (nhận lần quẹt, không tạo trùng): đạt, theo ca gửi lại và ca quẹt buýt [6]. Mục tiêu 2 (buýt 6 km đúng số): đạt, hoàn 4.050 đồng và cước 5.700 đồng [6]. Mục tiêu 3 (metro ga 1 đến ga 2): đạt, trừ ròng 8.595 đồng [6]. Mục tiêu 4 (vé thời gian, Vành đai 1): đạt, theo ca vé tháng chạy tay và ca miễn cước [6]. Mục tiêu 5 (cảnh báo gian lận): đạt, theo ca hai lần quẹt gần nhau [6].

## 3.5. Giới hạn

Việc chuyển chuyến mở quá hạn thành chuyến suy ra điểm xuống cho buýt dùng ví quên xuống đã thiết kế, chưa xây dựng [9]. Ca vé tháng chạy thủ công, chưa có ca tự động [6]. Ca miễn cước Vành đai 1 kiểm trên bộ tính, ca truy vấn chuyến với cửa sổ rỗng chỉ kiểm trong phạm vi demo, theo xác nhận của người phụ trách [10].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Dịch vụ quẹt thẻ | TapServiceImpl | server/src/main/java/vn/unipass/service/impl/TapServiceImpl.java |
| Lời gọi quẹt | TapController | server/src/main/java/vn/unipass/controller/TapController.java |
| Bản truy vấn chuyến thật | RideQueryImpl | server/src/main/java/vn/unipass/service/impl/RideQueryImpl.java |
| Bộ tính miễn cước Vành đai 1 | Ring1WaiverCalculator | server/src/main/java/vn/unipass/service/calculator/Ring1WaiverCalculator.java |
| Bộ tính cảnh báo thời gian tối thiểu | FraudTravelAlertServiceImpl, FraudTravelTimeCalculator | server/src/main/java/vn/unipass/service/impl |
| Bộ nạp danh mục ưu đãi | EntitlementCatalogSeeder | server/src/main/java/vn/unipass/database/EntitlementCatalogSeeder.java |
| Ngưỡng thời gian tối thiểu | UNIPASS_FRAUD_MIN_TRAVEL_SECONDS | Cấu hình môi trường |
| Thời hạn mở tối đa của chuyến | UNIPASS_RIDE_MAX_OPEN_HOURS | Cấu hình môi trường |
| Màn quẹt tại cổng | GateTapPanel | frontend/src/features/gate |
| Lớp kiểm thử | TapRideScenarioTest, RideQueryScenarioTest, Ring1WaiverCalculatorTest | server/src/test/java/vn/unipass |

**Kết đoạn.** Chương này gồm cách triển khai ở ba tầng, ba lời gọi, bảng 11 ca đạt, đối chiếu năm mục tiêu, giới hạn về việc suy ra điểm xuống và ca chạy tay, và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Module Đo full luồng (nối Thu)", mục 3 (dữ liệu). (`.vibe/UNI-100/SPECS.md`)
[2] Gói giao hàng của chức năng, mục 7 (thay đổi thiết kế cần báo nhóm). (`.vibe/UNI-100/DELIVERY.md`)
[3] Kế hoạch thực hiện chức năng, mục "Backend functions" và "Files (production)". (`.vibe/UNI-100/PLAN.md`)
[4] Kế hoạch thực hiện chức năng, mục "Frontend". (`.vibe/UNI-100/PLAN.md`)
[5] Gói giao hàng của chức năng, mục 6 (kết quả kiểm thử, lần chạy 02/11/2026) và mục 1. (`.vibe/UNI-100/DELIVERY.md`)
[6] Kết quả kiểm thử của chức năng, các ca đã chạy ngày 02/11/2026 và ngày 03/11/2026. (`.vibe/UNI-100/TEST.md`)
[7] Quy tắc nghiệp vụ đã khóa của dự án, mục "Mandatory figures". (`CLAUDE.md`)
[8] Đặc tả yêu cầu phần quẹt thẻ và chuyến đi, mục 3 (UP-RIDE-02 đến UP-RIDE-07). (`docs/specs/bao/srs-07-chuyen-di.md`)
[9] Thiết kế cơ sở dữ liệu nhóm 07, mục "Nhật ký thay đổi thiết kế", dòng ngày 03/11/2026. (`docs/database/07-afc-events-rides.md`)
[10] Bản đánh giá vòng hai của chức năng, mục 1 (tiêu chí 1). (`.vibe/UNI-100/REVIEW-2.md`)
