Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-32
Nguồn tham chiếu: Đặc tả Bù trừ, Đặc tả Bán vé, kế hoạch triển khai, báo cáo kiểm thử và hai báo cáo đánh giá của chức năng (`.vibe/UNI-32/`)

# Chương 3 — Cài đặt và thử nghiệm hồ sơ thẻ cứng và phân bổ doanh thu

Phần này mô tả cách cài đặt, lệnh gọi nhận hồ sơ, kết quả 17 ca kịch bản và 11 hàng đơn vị, các sửa đổi sau đánh giá và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: chức năng chưa có màn hình. Spec không nêu phần này.

Máy chủ: một bộ điều khiển nhận hồ sơ thẻ cứng dạng nhiều phần (multipart). Hai dịch vụ phía Thu không có bộ điều khiển và được gọi trực tiếp giữa các thành phần: dịch vụ đọc vé thời gian đã kích hoạt, và dịch vụ phân bổ phục vụ bộ phận bù trừ [1]. Quy tắc thuần (trọng số, chia phần dư lớn nhất, cửa sổ theo tháng, chia theo ngày) nằm trong một lớp tính toán không phụ thuộc cơ sở dữ liệu [1]. Một lớp băm số căn cước và một dịch vụ lưu ảnh cục bộ hoàn thiện phần hồ sơ; hai mã lỗi mới là thiếu địa chỉ giao hàng và ảnh sai định dạng [1][2]. Giao diện lấy chuyến của vé có bản mặc định từ chối vì phần đo chuyến đi chưa có mã [1].

Cơ sở dữ liệu: PostgreSQL 16. Không có bản di chuyển mới; chức năng dùng lại bảng hồ sơ thẻ, bảng phân bổ và bảng dòng phân bổ [1]. Mỗi lần nộp hồ sơ hoặc tính một cửa sổ chạy trong một giao dịch. Tiến trình phân bổ kiểm cửa sổ đã có trước khi ghi, khớp ràng buộc duy nhất của cơ sở dữ liệu [1].

## 3.2. Giao diện và giao tiếp

Chức năng có một lệnh gọi từ ngoài vào. Các dịch vụ còn lại gọi nhau trong cùng tiến trình [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Nộp hồ sơ thẻ cứng, trả 201 | POST /physical-card-requests | Hành khách, công khai, không cần đăng nhập |

Tài liệu API nằm trong nhóm Thu và đã được xuất lại [2].

## 3.3. Kiểm thử

Các ca sinh từ đặc tả và chạy trên PostgreSQL 16 thật trong Docker, Linux, JDK 21. Phần đo chuyến đi và phần kỳ bù trừ thật chưa có mã, nên kiểm thử gọi trực tiếp các thành phần và tự dựng dữ liệu tuyến, kỳ tối thiểu cần cho khóa ngoại [2]. Báo cáo kiểm thử không ghi ngày chạy; đặc tả được duyệt ngày 02/11/2026 [3].

Bảng 3.1. Kết quả các ca kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Nộp hồ sơ giao tận nơi, có địa chỉ | 201; trạng thái đã nộp; kênh web; địa chỉ lưu đúng; cột quyền lợi trống | UP-SALE-06, 07 [4]; câu trả lời về quyền lợi [3] | Đạt | Đạt |
| Nộp hồ sơ giao tận nơi, không có địa chỉ | 400; không ghi dòng nào | UP-SALE-06, 07 [4] | Đạt | Đạt |
| Nộp hồ sơ nhận tại 1 Kim Mã, không có địa chỉ | 201; trạng thái đã nộp; địa chỉ trống | UP-SALE-06, 07 [4] | Đạt | Đạt |
| Nộp hồ sơ với ba tệp ảnh | Ba khóa lưu là đường dẫn dưới thư mục lưu ảnh; đọc lại tệp thấy đúng byte đã gửi | Câu trả lời về nơi lưu ảnh [3] | Đạt | Đạt |
| Nộp hồ sơ có số căn cước | Lưu giá trị băm 32 byte, không lưu số gốc; không cột hay nhật ký nào chứa số gốc | Thiết kế hồ sơ thẻ [5] | Đạt | Đạt |
| Tài khoản có một vé đã phát hành chưa quẹt và một vé đang dùng | Chỉ trả vé đang dùng | Phạm vi đọc vé cần phân bổ [3] | Đạt | Đạt |
| Vé 300.000 đồng, trọng số 651.200 và 250.800 | 216.585 và 83.415, tổng 300.000 | UP-CLR-04 [6]; số bắt buộc của dự án [7] | Đạt, qua hàng đơn vị chia theo trọng số | Đạt |
| Vé 500.000 đồng, buýt 20 lượt 50.000 m, metro 10 lượt 40.000 m | Trọng số 82.500.000 và 114.000.000; chia 209.924 và 290.076, tổng 500.000 | UP-CLR-04, bảng ca kiểm tra [6] | Đạt, qua các hàng đơn vị về trọng số và chia | Đạt |
| Vé tháng 500.000 đồng kích hoạt 15/10, có chuyến ngày 05/11 | Chuyến thuộc cửa sổ 01/11 đến 13/11; phần giá cửa sổ 216.667; nhóm chia theo tuyến | UP-CLR-09 [6] | Đạt | Đạt |
| Vé tháng khác kích hoạt 15/10, cửa sổ tháng 11 không có chuyến | Nhóm quỹ chưa chia; tổng trọng số 0; không có dòng theo tuyến | UP-CLR-11 [6] | Đạt | Đạt |
| Cửa sổ của ca có chuyến buýt và metro | Tổng số tiền các dòng bằng giá của cửa sổ; tổng trọng số các dòng bằng tổng trọng số của cửa sổ | UP-CLR-05 [6] | Đạt | Đạt |
| Gọi tiến trình phân bổ hai lần cho cùng cửa sổ | Lần hai không ghi thêm dòng nào, không lỗi | Ràng buộc duy nhất của phân bổ [8] | Đạt | Đạt |
| Bộ phận bù trừ đọc theo kỳ rồi đánh dấu đã vào kỳ | Đọc đúng phân bổ có ngày kết thúc cửa sổ trong kỳ; sau đánh dấu, trạng thái đã vào kỳ; đọc lại không trả phân bổ đó nữa | UP-CLR-11 [6] | Đạt | Đạt |
| Ảnh sai dấu nhận dạng, tên tệp có đường dẫn lùi thư mục | 400 ảnh sai định dạng; không có tệp nào ghi ra ngoài thư mục lưu ảnh | Báo cáo đánh giá vòng một [9] | Đạt | Đạt |
| Vé đã kích hoạt rồi bị đặt trạng thái hủy bằng tay | Không được trả về cho phân bổ | Phạm vi đọc vé cần phân bổ [3][9] | Đạt | Đạt |
| Phân bổ bị đặt trạng thái vô hiệu dù ngày kết thúc cửa sổ vẫn trong kỳ | Không được trả về cho bộ phận bù trừ | Câu trả lời của người phụ trách [9] | Đạt | Đạt |
| Phân bổ 1 đã thuộc kỳ A; đánh dấu lô gồm phân bổ 1 và 2 sang kỳ B | Phân bổ 1 vẫn thuộc kỳ A; phân bổ 2 thuộc kỳ B | Câu trả lời của người phụ trách [9] | Đạt | Đạt |

Bảng 3.2. Kết quả các hàng kiểm thử đơn vị (12 test cho 11 hàng: 9 của lớp tính toán, 3 của hai bộ chuyển đổi)

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Trọng số buýt: 20 lượt, 50.000 m, giá mở cửa 3.000 đồng, 450 đồng mỗi km | 82.500.000 | UP-CLR-04, bảng ca kiểm tra [6] | Đạt | Đạt |
| Trọng số metro: 10 lượt, 40.000 m, 8.000 đồng, 850 đồng mỗi km | 114.000.000 | UP-CLR-04, bảng ca kiểm tra [6] | Đạt | Đạt |
| Chia 300.000 theo trọng số 651.200 và 250.800 | 216.585 và 83.415, tổng 300.000 | UP-CLR-04 [6][7] | Đạt | Đạt |
| Chia 500.000 theo trọng số 82.500.000 và 114.000.000 | 209.924 và 290.076, tổng 500.000 | UP-CLR-04 [6] | Đạt | Đạt |
| Hai trọng số bằng nhau, phần dư bằng nhau | Tuyến có mã nhỏ hơn nhận phần dư | Luật làm tròn phần dư lớn nhất [5] | Đạt | Đạt |
| Cửa sổ của vé ngày kích hoạt 15/10/2026 | Một cửa sổ, ngày bắt đầu và kết thúc đều là 15/10 | UP-CLR-09 [6] | Đạt | Đạt |
| Cửa sổ của vé tháng kích hoạt 15/10/2026, 30 ngày | Hai cửa sổ: tháng 10 từ 15 đến 31 (17 ngày), tháng 11 từ 1 đến 13 (13 ngày) | UP-CLR-09 [6] | Đạt | Đạt |
| Chia 500.000 theo 17 ngày và 13 ngày | 283.333 và 216.667, tổng 500.000 | UP-CLR-09 [6] | Đạt | Đạt |
| Hai cửa sổ bằng số ngày, phần dư bằng nhau | Cửa sổ có ngày bắt đầu sớm hơn nhận phần dư | Luật làm tròn phần dư lớn nhất [5] | Đạt | Đạt |
| Bộ chuyển đổi hồ sơ thẻ chép năm trường kết quả | Bằng đúng giá trị trên bản ghi, không tính lại | Quy tắc chuyển đổi [3] | Đạt | Đạt |
| Hai hàm chuyển đổi phân bổ và dòng phân bổ | Bằng đúng giá trị trên bản ghi | Quy tắc chuyển đổi [3] | Đạt | Đạt |

Tổng hợp: 17 ca kịch bản đạt, 0 không đạt, 0 chưa chạy; 11 hàng đơn vị đạt. Cả bộ dự án có 574 test, 0 lỗi, 0 thất bại [2].

Sửa đổi sau vòng đánh giá thứ nhất. Báo cáo đánh giá ban đầu kết luận chưa khớp: một lỗi chặn mức nghi ngờ (khóa lưu ảnh dựng từ tên tệp do khách gửi, có thể ghi ra ngoài thư mục lưu ảnh), hai lỗi lớn (chưa kiểm nội dung ảnh; đọc vé thiếu lọc trạng thái), hai lỗi nhỏ (múi giờ UTC thay vì giờ Việt Nam; truy vấn lặp theo từng phân bổ) và hai câu hỏi nghiệp vụ. Người phụ trách chọn cả hai theo đề xuất ngày 02/11/2026. Cả năm phát hiện và hai đề xuất đã được sửa, và bốn ca kiểm thử cuối của bảng 3.1 được thêm vào [9]. Vòng đánh giá thứ hai cho 2 trên 3 tiêu chí, không chặn bước duyệt; hai ghi chú nhỏ đã sửa: mô tả lỗi 400 trong tài liệu API, và kiểm quyền lợi để trống trong ca nộp hồ sơ đầu tiên [10].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (nhận hồ sơ không cần đăng nhập, từ chối khi thiếu địa chỉ): đạt, ba ca nộp hồ sơ. Mục tiêu 2 (chia theo trọng số, ra 216.585 và 83.415): đạt, ca vé 300.000 đồng. Mục tiêu 3 (chia theo ngày, ra 283.333 và 216.667): đạt, hàng đơn vị chia theo ngày. Mục tiêu 4 (lưu phân bổ không trùng, bộ phận bù trừ đọc được): đạt, các ca gọi hai lần, đọc theo kỳ và đánh dấu [2]. Kết luận đối chiếu: khớp đặc tả sau khi sửa theo vòng đánh giá [3][9].

## 3.5. Giới hạn

Chưa có duyệt, sản xuất, giao thẻ cứng [3]. Tiến trình phân bổ chưa có lịch chạy tự động [3]. Phần đo chuyến đi và phần kỳ bù trừ thật chưa có mã nên chuỗi từ chuyến thật đến phân bổ chưa được thử bằng dữ liệu thật [2][3]. Kiểm ảnh chỉ dừng ở dấu nhận dạng đầu tệp [9]. Ca vé 500.000 đồng buýt và metro được kiểm bằng các hàng đơn vị, không lặp lại qua cơ sở dữ liệu [2].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Bộ điều khiển nhận hồ sơ thẻ | PhysicalCardRequestController | server/src/main/java/vn/unipass/controller |
| Dịch vụ đọc vé thời gian đã kích hoạt | SalesQueryServiceImpl | server/src/main/java/vn/unipass/service/impl |
| Dịch vụ phân bổ cho bộ phận bù trừ | PassAllocationServiceImpl, hàm allocateDueWindows, findForPeriod, markIncludedInSettlement | server/src/main/java/vn/unipass/service/impl |
| Quy tắc thuần: trọng số, chia, cửa sổ, chia theo ngày | DtiAllocationCalculator (weightMilli, splitByWeight, monthlyWindows, splitByDays) | server/src/main/java/vn/unipass/service/calculator |
| Giao diện lấy chuyến của vé trong cửa sổ | RideQuery, NotConnectedRideQuery, ridesOfTicketInWindow | server/src/main/java/vn/unipass/service |
| Giao diện đọc vé | SalesQuery, timePassesActivatedBy | server/src/main/java/vn/unipass/service |
| Băm số căn cước | IdNumberHasher | server/src/main/java/vn/unipass |
| Lưu ảnh cục bộ | LocalPhotoStorageService | server/src/main/java/vn/unipass/service/impl |
| Cấu hình thư mục ảnh và khóa băm | PhysicalCardProperties, PHYSICAL_CARD_UPLOAD_DIR, PHYSICAL_CARD_ID_NUMBER_PEPPER | Tệp cấu hình môi trường của máy chủ |
| Hồ sơ thẻ, phân bổ, dòng phân bổ | PhysicalCardRequest, PassAllocation, PassAllocationLine | server/src/main/java/vn/unipass/entity |
| Mã lỗi mới | DELIVERY_ADDRESS_REQUIRED, INVALID_PHOTO_FORMAT | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Bảng hồ sơ thẻ, phân bổ, dòng phân bổ | tblPhysicalCardRequest, tblPassAllocation, tblPassAllocationLine | server/src/main/resources/db/migration (bản 08 và 11) |
| Ràng buộc duy nhất của cửa sổ | UX_tblPassAllocation_Window | server/src/main/resources/db/migration (bản 11) |
| Bộ chuyển đổi | PhysicalCardRequestMapper, PassAllocationMapper | server/src/main/java/vn/unipass/mapper |
| Kiểm thử | DtiAllocationCalculatorTest, PhysicalCardRequestScenarioTest, SalesQueryScenarioTest, PassAllocationScenarioTest, PhysicalCardRequestMapperTest, PassAllocationMapperTest | server/src/test |

**Kết đoạn.** Phần này nêu cách cài đặt, lệnh gọi nhận hồ sơ, 17 ca kịch bản và 11 hàng đơn vị đều đạt, các sửa đổi sau đánh giá, đối chiếu bốn mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của chức năng.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng hồ sơ thẻ cứng và phân bổ doanh thu. (.vibe/UNI-32/PLAN.md)
[2] Báo cáo chạy kiểm thử của chức năng, bảng ca kịch bản, hàng đơn vị và kết quả chạy cả bộ. (.vibe/UNI-32/TEST.md)
[3] Bảng câu hỏi nghiệp vụ và đặc tả hành vi của chức năng, các câu trả lời ngày 02/11/2026. (.vibe/UNI-32/SPECS.md)
[4] Đặc tả yêu cầu phần Bán vé và đăng ký thẻ cứng, yêu cầu UP-SALE-06 và UP-SALE-07. (docs/specs/tuan-anh/srs-06-ban-ve.md)
[5] Thiết kế cơ sở dữ liệu nhóm 06, Bán vé, mục 4.6, và nhóm 08, Phân bổ doanh thu, mục 4.3 và 4.4. (docs/database/06-ticket-sales.md, docs/database/08-revenue-clearing.md)
[6] Đặc tả yêu cầu phần Bù trừ, yêu cầu UP-CLR-04, UP-CLR-05, UP-CLR-09, UP-CLR-11 và bảng ca kiểm tra. (docs/specs/kien/srs-08-bu-tru.md)
[7] Quy tắc nghiệp vụ đã chốt của dự án, bảng số bắt buộc. (CLAUDE.md)
[8] Mục E3 của bảng câu hỏi nghiệp vụ: ràng buộc duy nhất của phân bổ theo vé và cửa sổ. (.vibe/UNI-32/SPECS.md)
[9] Báo cáo đánh giá vòng một của chức năng, các phát hiện và hai câu hỏi. (.vibe/UNI-32/REVIEW.md)
[10] Báo cáo đánh giá vòng hai của chức năng. (.vibe/UNI-32/REVIEW-2.md)
