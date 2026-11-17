Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-84
Nguồn tham chiếu: Kế hoạch và kết quả kiểm thử của chức năng, chạy ngày 12/11/2026 (.vibe/UNI-84/TEST.md); Bản đặc tả của chức năng (.vibe/UNI-84/SPECS.md); Kết quả rà soát vòng 1 (.vibe/UNI-84/REVIEW.md)

# Chương 3 — Cài đặt và thử nghiệm: quãng đường và hành khách của dòng vé lượt

Chương này mô tả cách triển khai ở máy chủ và giao diện, kết quả kiểm thử ngày 12/11/2026, các giới hạn đã biết và bảng tham chiếu mã nguồn.

## 3.1. Cách triển khai

Máy chủ viết bằng Spring Boot 3.4 và Java 21. Chức năng không thêm lời gọi mới giữa giao diện và máy chủ và không đổi cấu trúc cơ sở dữ liệu [1].

Ở tầng truy cập dữ liệu, một truy vấn mới nhóm các chuyến theo tổ chức, tuyến và ngày vận hành. Truy vấn trả số chuyến, tổng quãng đường, mã tuyến, tên tuyến và danh sách tên người đi [1]. Bộ lọc chuyến được tách thành một hằng số dùng chung cho tổng cước và truy vấn mới, nên số km và số tiền của một dòng nói về cùng một tập chuyến [1]. Truy vấn lấy tổng quãng đường không đặt giá trị mặc định 0, để phân biệt 0 m thật với không có số liệu [1].

Ở tầng dịch vụ, nhánh vé lượt của bước bổ sung dữ liệu cho dòng kỳ gọi module Đo một lần theo khoảng ngày, rồi khớp theo tổ chức, tuyến, ngày [1]. Hàm mới của module Đo mặc định trả danh sách rỗng, và bản thật ghi thêm nhật ký nghiệp vụ [1].

Ở giao diện, ba hàm thuần đổi mét sang km và cộng các giá trị có. Bảng chi tiết kỳ bỏ các số mặc định 22, 13, 16, 24, hiện "—" khi rỗng và 0 km khi máy chủ trả 0 [1]. Hàm tóm tắt người đi lấy tối đa ba tên và đếm số người còn lại [1].

## 3.2. Giao diện và giao tiếp

Người dùng thấy thay đổi ở bảng chi tiết của sao kê và của kỳ, trong dòng con của vé lượt. Cột quãng đường hiện km hoặc "—" hoặc 0 km. Cột lượt hiện số chuyến thật. Cột hành khách hiện tên người đi, "và N người khác" hoặc "Khách vãng lai" [1].

Chức năng không thêm lời gọi mới. Phản hồi của hai lời gọi hiện có, xem sao kê và xem dòng của kỳ, mang đủ các trường này [1].

## 3.3. Kiểm thử

Chức năng có 33 ca, chạy ngày 12/11/2026. Kiểm thử đơn vị và kịch bản chạy bằng Maven, kiểm thử giao diện chạy bằng Vitest. Các ca kịch bản chạy trên PostgreSQL thật và kết quả điền bằng công cụ báo cáo kiểm thử của dự án [2]. Giá trị mong đợi lấy từ bản đặc tả. Các số mét và số chuyến là đầu vào do ca tự đặt, giá trị mong đợi là tổng hoặc số đếm của chính đầu vào đó. Số tiền giữ giá trị đã khóa 8.595 đồng, không tính lại [2][3].

Bảng 3.1. Ca kiểm thử và kết quả

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nhóm hai chuyến cùng khóa ghi tổng 3.500 m | Dòng nhận 3.500 m, số lượt 2, mã và tên tuyến của nhóm | Quyết định về tính lúc đọc và số lượt [1] | Đạt, 12/11/2026 | Đạt |
| Dòng có số tiền 8.595 đồng | Số tiền vẫn 8.595, mã vé giữ nguyên | Giá trị khóa của dự án [3] | Đạt, 12/11/2026 | Đạt |
| Không nhóm nào khớp | Quãng đường và số lượt rỗng, không báo lỗi | Quyết định về giá trị rỗng [1] | Đạt, 12/11/2026 | Đạt |
| Nhóm có các chuyến ghi 0 m | Quãng đường 0, không rỗng | Quyết định về 0 m [1] | Đạt, 12/11/2026 (ca đơn vị và ca PostgreSQL) | Đạt |
| Nhóm không chuyến nào có quãng đường | Quãng đường rỗng | Quyết định về 0 m [1] | Đạt, 12/11/2026 | Đạt |
| Hai tuyến cùng ngày | Mỗi dòng nhận đúng quãng đường của tuyến mình | Quyết định về tập chuyến [1] | Đạt, 12/11/2026 | Đạt |
| Ba dòng ở ba ngày khác nhau | Hỏi module Đo đúng một lần, với ngày nhỏ nhất và lớn nhất | Quy tắc không truy vấn lặp của máy chủ [1] | Đạt, 12/11/2026 | Đạt |
| Danh sách chỉ có vé tháng và dòng khấu trừ; vé tháng có 0 m | Không gọi module Đo; vé tháng giữ quãng đường cũ 352.000 m; vé tháng 0 m ra rỗng | Quyết định về vé tháng [1] | Đạt, 12/11/2026 | Đạt |
| Chuyến quên quẹt ra và chuyến hoàn tất cùng nhóm, ghi 1.000 m và 2.500 m | Tổng 3.500 m, số lượt 2 | Quyết định về chuyến quên quẹt ra [1] | Đạt, 12/11/2026 (PostgreSQL) | Đạt |
| Cùng nhóm có thêm một chuyến tiền mặt và một chuyến chưa thu cước | Hai chuyến này không vào quãng đường và số lượt; tổng cước cùng tập chuyến | Bộ lọc chuyến [1] | Đạt, 12/11/2026 (PostgreSQL) | Đạt |
| Giao diện nhận quãng đường rỗng | Không có 22 hay 13; hiện "—"; tổng không cộng 22 hay 16 | Quyết định về số mặc định [1] | Đạt, 12/11/2026 | Đạt |
| Giao diện nhận 3.500 m và 2 lượt; nhận 0 m | Hiện 3,5 km và 2; hiện 0 km | Quyết định về 0 m [1] | Đạt, 12/11/2026 | Đạt |
| Cộng các giá trị 10, rỗng, 2,5 | 12,5; cộng toàn giá trị rỗng ra rỗng; cộng 10, rỗng, 2,55 ra 12,6 | Quyết định về tổng bỏ giá trị rỗng [1] | Đạt, 12/11/2026 | Đạt |
| Nhóm năm chuyến của bốn hành khách, một người đi hai lần | Ba tên đầu theo chuyến đầu tiên, mỗi người một lần, số người 4, số chuyến 5 | Quyết định về tên người đi [1] | Đạt, 12/11/2026 (PostgreSQL) | Đạt |
| Nhóm có một người có tên và hai chuyến không gắn hành khách | Một tên, số người 2 | Quyết định về khách vãng lai [1] | Đạt, 12/11/2026 (PostgreSQL) | Đạt |
| Nhóm chỉ có chuyến không gắn hành khách; người chỉ có chuyến tiền mặt | Không tên, số người 1; người chỉ có chuyến tiền mặt không được liệt kê | Quyết định về khách vãng lai và bộ lọc chuyến [1] | Đạt, 12/11/2026 (PostgreSQL) | Đạt |
| Màn hình nhận ba tên trong năm người; chỉ khách vãng lai; một tên | Hiện "An, Bình, Chi" và "và 2 người khác"; hiện "Khách vãng lai"; hiện đúng một tên | Quyết định về tên người đi [1] | Đạt, 12/11/2026 | Đạt |

Tổng kết: 33 ca đạt, 0 ca không đạt, 0 ca chưa chạy [2].

Kiểm thử hồi quy của máy chủ đều đạt ngày 12/11/2026: bộ kiểm thử sao kê nhà vận hành 46 ca, kỳ bù trừ 38 ca, bộ tính toán kỳ 16 ca, lược đồ bù trừ 74 ca, thông báo kỳ 11 ca, duyệt kỳ 32 ca, cùng các bộ kiểm thử truy vấn chuyến và lịch sử chuyến [2].

## 3.4. Kết quả đối chiếu với đặc tả

1. Quãng đường của dòng vé lượt bằng tổng quãng đường các chuyến của dòng: đạt, theo các ca về nhóm hai chuyến, chuyến quên quẹt ra và chuyến bị loại ở bảng 3.1 [2].
2. Giao diện hiện "—" khi rỗng và 0 km khi quãng đường là 0: đạt, theo hai ca màn hình ở bảng 3.1 [2].
3. Số tiền, cách gom dòng và mã băm không đổi: đạt cho số tiền 8.595 đồng và cho các bộ hồi quy; cách gom dòng và mã băm được bảo vệ vì chỉ có bộ lọc chuyến dùng chung được thay [2].
4. Dòng con hiện tên người đi: đạt theo các ca về tên người đi ở bảng 3.1. Phần này chưa qua vòng rà soát tự động theo yêu cầu của người phụ trách [2][4].

## 3.5. Giới hạn

Vòng rà soát đầu kết luận khớp đặc tả, không có lỗi nghiêm trọng, và ghi các điểm nhỏ dưới đây như giới hạn của bản này. Các điểm này không đổi số tiền [5].

Bảng 3.2. Giới hạn đã biết

| Giới hạn | Ảnh hưởng | Căn cứ |
|---|---|---|
| Khi một nhóm có cả dòng có quãng đường và dòng rỗng, dòng cha và dòng Tổng chỉ cộng các giá trị có, không có dấu hiệu một phần | Tổng km có thể nhỏ hơn thực mà màn hình không báo thiếu | [5] |
| Khi sắp theo km, dòng rỗng được xếp như nhỏ hơn 0 km | Sắp tăng dần thì "—" đứng trước 0 km | [5] |
| Mỗi lần xem sao kê hoặc kỳ có dòng vé lượt, hàm mới ghi thêm một dòng vào nhật ký nghiệp vụ | Nhật ký thêm dòng cho thao tác chỉ đọc | [5] |
| Nhãn đơn giá nhận diện metro theo chữ "metro" trong tên tuyến, nay áp cả cho dòng vé lượt | Tuyến buýt có chữ "metro" trong tên có thể hiện nhãn đơn giá metro; chưa có trong dữ liệu thử | [5] |
| Chưa có ca cho tuyến đã bị xóa khỏi dữ liệu tuyến | Mã và tên tuyến rỗng nhưng quãng đường vẫn có; hành vi chưa kiểm thử | [5] |
| Dữ liệu thử có quãng đường 0 m vì chuyến lên và xuống cùng một điểm dừng | Giao diện hiện 0 km đúng dữ liệu; muốn minh họa quãng đường thật cần chuyến thử có hai điểm dừng khác nhau | [1] |

Hai nhóm lỗi xuất hiện trong lần chạy rộng và không liên quan chức năng này, theo ghi chú của hồ sơ kiểm thử: một ca của bộ kiểm thử quẹt thẻ chuyến lỗi vì không tìm thấy một ga trong dữ liệu mạng lưới thật; chạy toàn bộ kiểm thử giao diện có 11 ca lỗi ở các tệp đăng nhập, quyền thẻ, thông báo, gợi ý, ví và điều hướng. Hai nhóm này chưa được chạy lại trên bản gốc để đối chiếu [2].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bản ghi nhóm chuyến của vé lượt | SingleRideUsage | server/src/main/java/vn/unipass/domain/clearing/SingleRideUsage.java |
| Hàm đọc nhóm chuyến vé lượt của module Đo | RideQuery.singleRideUsages | server/src/main/java/vn/unipass/service/RideQuery.java, service/impl/RideQueryImpl.java |
| Truy vấn nhóm chuyến và bộ lọc dùng chung | aggregateSingleRideUsages, SINGLE_RIDE_FILTER | server/src/main/java/vn/unipass/repository/RideJdbcRepository.java |
| Bổ sung dữ liệu cho dòng kỳ | SettlementLineEnricher | server/src/main/java/vn/unipass/service/impl/SettlementLineEnricher.java |
| Phản hồi dòng kỳ | SettlementLineResponse | server/src/main/java/vn/unipass/dto/response/clearing/SettlementLineResponse.java |
| Hàm đổi mét sang km, cộng giá trị có, tóm tắt người đi | lineDistanceKm, sumKnown, sumKnownKm, riderSummary | frontend/src/features/clearing/lib/lineMetrics.ts |
| Bảng chi tiết kỳ | SettlementBreakdownTreeTable | frontend/src/features/clearing/components/SettlementBreakdownTreeTable.tsx |
| Kiểm thử đơn vị máy chủ | SettlementLineEnricherTest | server/src/test/java/vn/unipass/service/SettlementLineEnricherTest.java |
| Kiểm thử kịch bản máy chủ | SingleRideUsageScenarioTest | server/src/test/java/vn/unipass/wallet/SingleRideUsageScenarioTest.java |
| Kiểm thử giao diện | lineMetrics.test.ts, lineKilometres.test.tsx | frontend/tests/unit/clearing/, frontend/tests/features/clearing/ |

**Kết đoạn.** Mục 3.1 đến 3.6 gồm cách triển khai ở máy chủ và giao diện, bảng kết quả kiểm thử của 33 ca đạt, đối chiếu bốn mục tiêu, các giới hạn đã biết và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả của chức năng, mục 1 (hành vi) và mục 3 (các câu hỏi và trả lời của người phụ trách ngày 12/11/2026). (.vibe/UNI-84/SPECS.md)

[2] Kế hoạch và kết quả kiểm thử của chức năng, các ca và các lần chạy ngày 12/11/2026. (.vibe/UNI-84/TEST.md)

[3] Quy tắc nghiệp vụ đã khóa của dự án, bảng số liệu bắt buộc: metro 2A, ga 1 đến ga 2 là 8.595 đồng. (CLAUDE.md)

[4] Bản đặc tả của chức năng, mục 5 (rà soát), ghi nhận phần tên người đi chưa qua rà soát tự động theo yêu cầu ngày 12/11/2026. (.vibe/UNI-84/SPECS.md)

[5] Kết quả rà soát vòng 1 của chức năng, các điểm nhỏ F-01 đến F-04 và mục đề xuất. (.vibe/UNI-84/REVIEW.md)
