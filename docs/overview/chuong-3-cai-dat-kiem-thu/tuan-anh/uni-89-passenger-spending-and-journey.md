Trạng thái dán: Chờ approve 4
Phân hệ / Module: Thu (Collect) - Tuấn Anh; Đo (Bảo) cho phần quét AFC
Người phụ trách: Tuấn Anh; Bảo — chủ trang cần xác nhận
Mã Jira: UNI-89
Nguồn tham chiếu: Bảng kết quả kiểm thử ngày 13/11/2026; kế hoạch triển khai; biên bản rà soát vòng 1 và vòng 2; tài liệu phân tích yêu cầu (xem danh sách cuối file)

# Chương 3 — Cài đặt và thử nghiệm: thống kê chi tiêu, sao kê ví, hành trình và màn quẹt thẻ

Chương này mô tả cách triển khai, các màn hình và lệnh gọi, kết quả kiểm thử đã ghi, kết quả đối chiếu với mục tiêu, giới hạn và bảng tên khái niệm trong mã nguồn.

## 3.1. Cách triển khai

**Máy chủ.** Thống kê chi tiêu có một lệnh riêng, một dịch vụ, một hàm thuần túy tính kỳ trước và kỳ chia theo ngày hay tháng, và một truy vấn cơ sở dữ liệu. Phần cộng tiền chỉ nằm ở máy chủ [1]. Dữ liệu trả về của lịch sử chuyến đi nhận thêm số tiền đã tạm giữ qua bộ chuyển đổi dữ liệu, và có thêm bộ lọc theo tuyến [1].

Bảng thống kê cho nhân viên có một lệnh gọi riêng cho từng khu (tổng quan, danh sách chuyến, chi tiết chuyến, giao dịch quẹt, cần kiểm tra), do một dịch vụ và một truy vấn cơ sở dữ liệu phục vụ [1].

**Cơ sở dữ liệu.** Một tập lệnh tạo bảng lượt quẹt bị từ chối. Dịch vụ quẹt thẻ bọc phần xử lý cũ trong khối bắt lỗi nghiệp vụ. Khi có lỗi, một thành phần ghi nhận lưu dòng vào bảng bằng giao dịch riêng rồi lỗi gốc được ném tiếp như trước [1][2].

**Giao diện.** Giao diện có các màn thống kê chi tiêu, sao kê ví và trang bill, thẻ vé với khối tạm giữ, bản đồ chuyến mô phỏng, màn quét và bảng thống kê cho nhân viên. Số thứ tự thiết bị ở màn quét tính từ đồng hồ. Người phụ trách đã duyệt các màn qua bước duyệt giao diện [1][3].

## 3.2. Giao diện và giao tiếp

Ảnh chụp màn hình không đính kèm trong tài liệu nguồn của chức năng.

- **Thống kê chi tiêu.** Có thẻ tổng, biểu đồ cột chồng theo ngày hoặc tháng, bảng theo tuyến, danh sách chuyến kèm xuất CSV, nút kỳ nhanh (hôm nay, 7 ngày, tháng này, tháng trước, chọn tháng), lọc phương tiện và tuyến. Khi lọc phương tiện, màn ghi "Vé không thuộc bộ lọc này" [1][3].
- **Ví.** Danh sách gom theo ngày với nút lọc nhanh và "Xem thêm". Bấm một dòng mở trang bill có nút sao chép mã giao dịch và tải biên lai [1][3].
- **Thẻ vé và chuyến.** Khối "đang trên chuyến" với số tiền tạm giữ. Chi tiết chuyến có dòng thời gian và bản đồ với nhãn vị trí ước tính [1][3].
- **Màn quét.** Hiện tên điểm, mã thiết bị, công tắc máy vào hoặc máy ra, màn trạng thái lớn, tự về trạng thái sẵn sàng sau vài giây và có âm báo [1][3].
- **Bảng thống kê nhân viên.** Một trang bốn tab với tám chỉ số so với kỳ trước. Thẻ "Quẹt bị từ chối" lấy từ bảng lượt quẹt bị từ chối [1][3].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Thống kê chi tiêu của ví | GET /wallets/{id}/spending-summary | Chủ ví; người khác nhận 403, ví không tồn tại nhận 404 |
| Lịch sử chuyến đi, thêm số tiền tạm giữ và bộ lọc tuyến | GET /rides/mine | Hành khách đã đăng nhập |
| Tổng quan, danh sách chuyến, chi tiết chuyến, giao dịch quẹt, cần kiểm tra của nhân viên | GET /dashboard/overview, /dashboard/journeys, /dashboard/journeys/{id}, /dashboard/tap-events, /dashboard/exceptions | Nhân viên có quyền xem chuyến đi hoặc quẹt cổng, bị khóa theo phương tiện của đơn vị |

Bảng 3.1. Các lệnh gọi giữa giao diện và máy chủ

Đặc tả giao diện lập trình được xuất lại và kiểm khớp [1].

## 3.3. Kiểm thử

Các ca kịch bản máy chủ gọi lệnh thật. Các ca màn hình chạy bằng Vitest. Các ca đơn vị kiểm hàm tính ở máy chủ và giao diện. Ngày chạy là 13/11/2026 [3]. Giá trị mong đợi lấy từ câu trả lời của người phụ trách, kế hoạch triển khai và các số khóa của dự án [1][4].

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Bus điện tử 6 km, ví đủ: quẹt lên rồi quẹt xuống | Tạm giữ bằng cước đến cuối tuyến; hoàn bằng tạm giữ trừ cước 3.000 + 450 × 6 = 5.700đ; sổ cái khớp | Số khóa của dự án [4] | Đúng như mong đợi | Đạt |
| Bus chỉ quẹt lên, không quẹt xuống | Có khoản tạm giữ, không có khoản hoàn, tạm giữ thành cước | Số khóa của dự án, thiết kế dữ liệu chuyến đi [4][5] | Đúng như mong đợi | Đạt |
| Metro ga 1 đến ga 2, ga 1 đến ga 12 | 8.595đ và 18.625đ, mỗi lần một dòng trừ tiền | Số khóa của dự án [4] | Hai giá trị đạt ở bộ kiểm ví. Một ca cổng quẹt thẻ metro lỗi có sẵn, không thuộc chức năng này | Đạt |
| Gửi lại cùng số thứ tự thiết bị | Không trừ hai lần | Số khóa của dự án [4] | Đúng như mong đợi | Đạt |
| Bus lên ở điểm Ring 1 trong 01/07/2026 đến 30/06/2027 | Miễn cước | Quy ước dự án [4] | Đúng như mong đợi | Đạt |
| Vé thời gian quẹt lên | Chỉ kiểm hạn; quẹt xuống không trừ ví | Quy ước dự án [4] | Đúng như mong đợi | Đạt |
| Quẹt lên lần hai khi chuyến trước còn mở | Chuyến trước đóng tự suy ra lối ra, cước bằng số đã tạm giữ, chuyến mới mở | Thiết kế dữ liệu chuyến đi [5] | Đúng như mong đợi | Đạt |
| Quẹt xuống khi không có quẹt lên | Không có kết quả mong đợi, vì không có nguồn quy định | Không có | Bỏ ca này | Bỏ |
| Quẹt lên bus khi số dư thấp hơn khoản tạm giữ 9.750đ | Từ chối vì thiếu số dư, không ghi chuyến mới | Quy ước dự án [4] | Đúng như mong đợi | Đạt |
| QR hết hạn hoặc sai | Từ chối, không ghi chuyến | Câu trả lời về luồng quẹt [1] | Đúng như mong đợi | Đạt |
| Sau quẹt lên và xuống bus 6 km, xem lịch sử chuyến | Chuyến hoàn tất, có giờ và điểm lên xuống, cước 5.700đ | Số khóa của dự án [4] | Đúng như mong đợi | Đạt |
| Sau quẹt lên bus bằng ví, xem lịch sử chuyến | Chuyến đang mở có số tiền tạm giữ; vé thời gian thì không có số tiền | Câu trả lời về số tiền tạm giữ [1] | Đúng như mong đợi | Đạt |
| Xem sổ cái sau quẹt xuống; thông báo quẹt xuống | Có dòng tạm giữ và hoàn đúng số; thông báo trừ 5.700đ, hoàn 4.050đ | Số khóa của dự án [4] | Đúng như mong đợi | Đạt |
| Thống kê chi tiêu, bốn khoản trong kỳ, không lọc | Metro 27.220đ, xe buýt 5.700đ, vé 300.000đ, tổng 332.920đ, ba chuyến | Cách tính chi tiêu đã duyệt [1][2] | Đúng như mong đợi | Đạt |
| Thêm chuyến đang mở, vé thời gian, miễn phí | Tổng và số chuyến không đổi | Cách tính chi tiêu đã duyệt [1][2] | Đúng như mong đợi | Đạt |
| Thêm chuyến tự suy ra lối ra với cước bằng tạm giữ 9.750đ | Cộng thêm 9.750đ vào xe buýt, số chuyến thêm 1 | Cách tính chi tiêu đã duyệt [1] | Đúng như mong đợi | Đạt |
| Lọc metro; lọc theo tuyến của chuyến bus | 27.220đ và vé bị loại; chỉ 5.700đ | Cách tính chi tiêu đã duyệt [1] | Đúng như mong đợi | Đạt |
| Kỳ trước; tiền hoàn 50.000đ; vé mua lúc 23:30 giờ Việt Nam | Kỳ trước có xe buýt 5.700đ; hoàn hiện 50.000đ mà tổng vẫn 332.920đ; vé thuộc đúng ngày | Cách tính chi tiêu đã duyệt [1][2] | Đúng như mong đợi | Đạt |
| Kỳ 31 ngày và 32 ngày; theo tuyến; kỳ ngược hoặc 367 ngày; ví người khác; ví không giao dịch | Theo ngày rồi theo tháng; sắp giảm dần; 400; 403 và 404; mọi khoản 0 | Kế hoạch triển khai [2] | Đúng như mong đợi | Đạt |
| Màn thống kê chi tiêu: thẻ tổng, kỳ nhanh, lọc metro, danh sách chuyến, xuất CSV, ví trống, chi tiết chuyến, khối tạm giữ, bản đồ | Theo mô tả từng ca, ví dụ thẻ hiện 332.920đ, khối tạm giữ hiện 9.750đ | Thiết kế màn thống kê [1] | Đúng như mong đợi (12 ca) | Đạt |
| Màn thống kê chi tiêu và trang bill ở màn 360 px | Không cuộn ngang, bộ lọc gọn, bill vừa màn | Câu trả lời về giao diện [1] | Chưa test, cần kiểm tay | Chưa chạy |
| Sao kê ví: nhóm theo ngày, số tiền có dấu, dòng chuyến 9.750đ giữ, 4.050đ hoàn, 5.700đ trả, nhãn đang tạm giữ, trang bill, chia sẻ, biên lai, lọc, xem thêm, mở thẳng bill | Theo mô tả từng ca | Thiết kế sao kê ví [1] | Đúng như mong đợi (10 ca) | Đạt |
| Màn quét: hiện sẵn sàng, hai khách liên tiếp cùng chiều vào, bật máy ra, quẹt thành công 9.750đ và dư 90.250đ, từ chối, tự về sẵn sàng, số thứ tự mới sau quẹt lỗi | Theo mô tả từng ca | Thiết kế màn quét [1] | Đúng như mong đợi (7 ca) | Đạt |
| Bảng thống kê nhân viên, truy vấn: tổng kỳ ngày 15/01/2025 | Lên 4, xuống 3, từ chối 1; hoàn tất 3, đang đi 1, quá hạn 1, tự đóng 1; cước 42.670đ | Thiết kế bảng thống kê [1] | Đúng như mong đợi | Đạt |
| Cùng dữ liệu, lọc metro; xu hướng theo giờ; bản đồ nhiệt; top ga; theo phương tiện; cặp đi và đến; lọc trạng thái; lọc ga; danh sách quẹt | Ví dụ metro cước 27.220đ; xe buýt 2 chuyến đã xong 15.450đ; danh sách quẹt tổng 8 | Thiết kế bảng thống kê [1] | Đúng như mong đợi (10 ca gồm ca tổng kỳ) | Đạt |
| Bảng thống kê nhân viên, màn hình: tám chỉ số, so kỳ trước, kỳ nhanh, khóa phương tiện, lọc ga, chi tiết chuyến, cần kiểm tra, lỗi API | Theo mô tả từng ca, ví dụ 42.670đ, 60%, so kỳ trước tăng 22.670đ | Thiết kế bảng thống kê [1] | Đúng như mong đợi (8 ca) | Đạt |
| Ghi lượt quẹt bị từ chối: QR không hợp lệ; quẹt chấp nhận; tuyến lỗi với QR đọc được | Có một dòng bảng lượt từ chối không thẻ; không dòng mới; dòng ghi mã tuyến không tìm thấy và giữ mã thẻ; bảng sự kiện không tăng | Quyết định ghi lượt quẹt bị từ chối [1][5] | Đúng như mong đợi | Đạt |
| Đếm lượt từ chối: 1 trong bảng sự kiện cộng 2 trong bảng lượt từ chối; lọc metro; danh sách | Tổng 3; lọc metro 0; danh sách 3 dòng mới nhất trước kèm nguồn; chấp nhận 7; tất cả 10 | Quyết định ghi lượt quẹt bị từ chối [1] | Đúng như mong đợi | Đạt |
| Tab giao dịch quẹt hiện một lượt chấp nhận và một lượt từ chối kèm lý do | Hai mã không đụng nhau | Quyết định ghi lượt quẹt bị từ chối [1] | Đúng như mong đợi | Đạt |

Bảng 3.2. Kết quả kiểm thử kịch bản và màn hình

Tổng hợp ca kịch bản và màn hình: 79 ca đạt, 2 ca chưa chạy (màn 360 px của thống kê chi tiêu và trang bill), 1 ca bỏ vì không có nguồn, 0 không đạt [3]. Một số hàng của bảng 3.2 gộp nhiều ca cùng nhóm.

Kiểm đơn vị: 35 hàng đạt. Các nhóm gồm quy tắc kỳ trước và chuỗi theo ngày hay tháng, vị trí mô phỏng (đứng ở trạm đầu, giữa hai trạm, dừng ở trạm cuối, dùng 5 giây khi giá trị không hợp lệ), mốc kỳ nhanh, xuất CSV, ánh xạ số tiền tạm giữ, gom ngày theo giờ Việt Nam, số thứ tự thiết bị không bao giờ lùi, mô tả kết quả quẹt, các công thức của bảng thống kê nhân viên (tỷ lệ hoàn tất 60%, chuỗi so kỳ trước), che mã hành khách, khóa phạm vi theo đơn vị, cắt kỳ về 90 ngày, và chống chèn công thức vào tệp CSV [3].

Kết quả chạy [3]:

- Máy chủ, nhóm thống kê, lịch sử chuyến đi và quẹt thẻ: 51 ca, ba ca lỗi ở lần chạy đầu. Sau khi sửa chuẩn kiểm của ca quẹt lần hai và bỏ ca quẹt xuống không có quẹt lên, còn một lỗi có sẵn.
- Máy chủ, nhóm có bảng lượt quẹt bị từ chối: 54 ca, 53 đạt, lỗi duy nhất là ca có sẵn.
- Máy chủ, nhóm bảng thống kê nhân viên: 12 ca của truy vấn, 10 ca của dịch vụ và 1 ca của dữ liệu trả về, đạt hết sau khi sửa theo rà soát.
- Giao diện, các tệp của chức năng: đạt toàn bộ.
- Toàn bộ Vitest: 486 ca, 472 đạt, 14 lỗi ở 9 tệp. Chạy lại đúng 9 tệp đó trên bản sạch của nhánh chính cho cùng 14 lỗi, nên không do chức năng này.

Lỗi có sẵn không do chức năng này: 14 ca Vitest nói trên, và một ca cổng quẹt thẻ metro của chức năng quẹt thẻ trước đó, báo không tìm thấy một mã ga cũ. Nguyên nhân chưa được xác định [3].

## 3.4. Kết quả đối chiếu với đặc tả

Vòng rà soát thứ nhất kết luận chưa khớp vì hai lỗi Major: thẻ "Quẹt bị từ chối" luôn bằng 0, và số thứ tự thiết bị giữ lại sau quẹt lỗi nhưng không gắn với mã QR. Cả hai đã sửa, kèm các ca đã nêu [6]. Điểm của vòng rà soát thứ hai là 1 trên 3, chỉ để tham khảo. Hai tiêu chí chưa đạt: một hàng kiểm đơn vị về chống công thức CSV ghi đạt trong khi bản rà soát không thấy lần chạy sau lúc sửa mã, và tài liệu còn chỗ ghi sai trạng thái hoặc nói quá [7].

Đối chiếu các mục tiêu:

1. Khối đang trên chuyến, biên lai và số tiền tạm giữ: đạt theo các ca quẹt, lịch sử chuyến và khối tạm giữ [3].
2. Hành trình mô phỏng có nhãn vị trí ước tính: đạt theo các ca bản đồ và các ca đơn vị vị trí mô phỏng [3].
3. Chi tiết chuyến có dòng thời gian, kể cả chuyến không quẹt xuống: đạt [3].
4. Thống kê chi tiêu: đạt ở máy chủ và màn hình; màn 360 px chưa test [3].
5. Sao kê ví và bill: đạt; màn 360 px của trang bill chưa test [3].
6. Màn quét AFC mô phỏng: đạt theo bảy ca màn quét [3].
7. Bảng thống kê cho nhân viên: đạt ở truy vấn, dịch vụ và màn hình [3].
8. Ghi lượt quẹt bị từ chối: đạt theo các ca ghi và đếm [3].

Trạng thái của chức năng vẫn là chờ duyệt bước kiểm thử cuối, vì còn hai ca màn 360 px cần kiểm tay [3].

## 3.5. Giới hạn

Việc còn mở theo biên bản rà soát và trạng thái đã ghi [6][8]:

| Việc | Trạng thái |
|---|---|
| Xuất CSV bị cắt ở 2.000 dòng, màn chưa báo | Mở |
| Gợi ý bản đồ nhiệt ghi là bố trí nhân sự trong khi số là tổng theo thứ | Mở |
| Bộ lọc phương tiện có thể nhấp nháy vì phạm vi ban đầu được đoán từ email | Mở |
| Tổ chức ngoài nhà vận hành cũng thấy toàn mạng | Chấp nhận như rủi ro |
| Hai ca màn 360 px | Chưa test, cần kiểm tay |

Bảng 3.3. Việc còn mở sau rà soát

Các giới hạn khác [1][8]: lượt từ chối trước ngày có bảng không được thống kê; lượt gửi lại cùng một lần quẹt bị đếm nhiều lần; nhân viên Transeco hoặc Metro không thấy lượt từ chối có tuyến không tồn tại; trang bill mở thẳng chỉ tìm trong 1.000 dòng gần nhất; các tính năng tìm hành trình đa phương tiện, tra soát giao dịch, cảnh báo số dư thấp, thời gian thực, báo cáo định kỳ và dự báo mới ở mức thiết kế.

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Lệnh và dịch vụ thống kê chi tiêu | SpendingSummaryController, SpendingSummaryService, SpendingSummaryServiceImpl, SpendingSummaryResponse | server, gói controller, service, dto |
| Quy tắc kỳ chi tiêu | SpendingPeriodCalculator | server, gói service/calculator |
| Truy vấn thống kê chi tiêu | SpendingSummaryJdbcRepository | server, gói repository |
| Số tiền tạm giữ trong lịch sử chuyến | heldAmountVnd (trong RideHistoryResponse), RideHistoryMapper, bộ lọc routeId | server |
| Bảng lượt quẹt bị từ chối | tblTapAttempt, V42, TapAttemptRecorder, TapAttemptJdbcRepository | server, db/migration |
| Quẹt thẻ, nơi bọc bắt lỗi | TapService, processTap | server, gói service |
| Bảng thống kê nhân viên | StaffAnalyticsController, StaffAnalyticsService, StaffAnalyticsServiceImpl, StaffAnalyticsJdbcRepository | server |
| Thống kê chi tiêu trên giao diện | features/spending | frontend/src |
| Sao kê ví và trang bill | features/wallet | frontend/src |
| Hành trình mô phỏng | journeySimulation.ts | frontend/src/features/ride/lib |
| Màn quét | GateKiosk, deviceSeq, tapOutcome, beep | frontend/src/features/gate |
| Số giờ tối đa của chuyến mở | unipass.ride.max-open-hours | cấu hình máy chủ |
| Bộ kiểm thử kịch bản chính | SpendingSummaryScenarioTest, StaffAnalyticsRepositoryScenarioTest, TapRideScenarioTest | server/src/test |

Bảng 3.4. Tên khái niệm trong mã nguồn

**Kết đoạn.** Chương này nêu cách triển khai ba lớp, các màn hình và ba nhóm lệnh gọi, 82 ca kịch bản và màn hình cùng 35 hàng đơn vị, kết quả đối chiếu tám mục tiêu, năm việc còn mở và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Tài liệu phân tích yêu cầu của chức năng, mục 3 và mục 4.3 đến 4.13. (.vibe/UNI-89/SPECS.md)

[2] Kế hoạch triển khai của chức năng, mục 2 đến 5. (.vibe/UNI-89/PLAN.md)

[3] Bảng ca kiểm thử và kết quả đã ghi của chức năng, ngày chạy 13/11/2026. (.vibe/UNI-89/TEST.md)

[4] Quy ước dự án, mục "Locked business rules" và bảng số khóa của dự án. (CLAUDE.md)

[5] Thiết kế cơ sở dữ liệu nhóm sự kiện quẹt thẻ và chuyến đi, mục 4.2b, mục 6 điểm 8 và mục 7. (docs/database/07-afc-events-rides.md)

[6] Biên bản rà soát vòng 1 của chức năng (lần 2). (.vibe/UNI-89/REVIEW.md)

[7] Biên bản rà soát vòng 2 của chức năng, điểm 1 trên 3. (.vibe/UNI-89/REVIEW-2.md)

[8] Tài liệu phân tích yêu cầu của chức năng, mục 3 (bảng trạng thái các phát hiện: đã sửa, mở, chấp nhận rủi ro). (.vibe/UNI-89/SPECS.md)
