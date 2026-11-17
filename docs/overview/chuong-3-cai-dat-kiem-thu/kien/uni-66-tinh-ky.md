Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: Đặc tả nhiệm vụ tính kỳ, mục 1, 4 và 6 [.vibe/UNI-66/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-66/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-66/TEST.md]; Tài liệu API module Chia và Duyệt [docs/api/chia-duyet.md]

# Chương 3 — Cài đặt và thử nghiệm tạo và tính kỳ

Chương này nêu cách cài đặt việc tạo và tính kỳ ở phía máy chủ, các lời gọi, kết quả kiểm thử ngày 31/10/2026 và 01/11/2026 và các giới hạn. Nhiệm vụ chưa có màn hình [1].

## 3.1. Cách triển khai

Máy chủ viết bằng Spring Boot 3.4 và Java 21, chia tầng: tầng nhận request, tầng xử lý nghiệp vụ, phần tính thuần và tầng truy cập dữ liệu [2]. Phần tính thuần không phụ thuộc Spring và cơ sở dữ liệu; mọi phép cộng tiền dùng số nguyên và dừng khi tràn số, và không làm tròn ở bước nào [2][3].

Tầng nghiệp vụ gọi hai phân hệ khác qua hai giao diện: giao diện phân bổ (phân hệ Thu cung cấp) và giao diện cước vé lượt (phân hệ Đo cung cấp) [4]. Hiện hai giao diện chạy bằng bản cài đặt tạm: bản phân bổ đọc thẳng bảng phân bổ bằng SQL mà không tạo lớp ánh xạ riêng, để bảng vẫn thuộc phân hệ Thu; bản cước vé lượt trả danh sách rỗng [3][5]. Khi hai phân hệ viết bản thật thì thay hai bản tạm [3].

Cơ sở dữ liệu là PostgreSQL 16; nhiệm vụ không thêm thay đổi cấu trúc dữ liệu [3]. Các luật khóa của nhiệm vụ lược đồ bù trừ vẫn chạy khi ghi sao kê và dòng kỳ: chỉ chèn vào version hiện tại, và dòng kỳ chỉ gắn vào sao kê cùng kỳ, cùng version, cùng tổ chức [6].

Tính kỳ chạy trong một giao dịch theo thứ tự: khóa kỳ; đọc cửa sổ phân bổ và cước vé lượt; phần tính thuần tạo dòng, số sao kê và tổng; ghi sao kê trước rồi dòng kỳ có sẵn mã sao kê; ghi tổng, mã băm và trạng thái đã tính; đánh dấu phân bổ. Phân bổ đổi giữa chừng thì lệnh đánh dấu đổi được ít dòng hơn số cần, máy chủ báo 409 và cả giao dịch hủy [7][3].

Với mỗi dòng phân bổ và mỗi dòng cước vé lượt, phần tính thuần kiểm tổ chức có tham gia bù trừ trước, rồi mới bỏ dòng 0 đồng. Vì vậy dòng của tổ chức ngoài bù trừ, kể cả dòng 0 đồng, làm tính kỳ dừng với lỗi 422 [3].

Bộ nạp dữ liệu trình diễn chạy lúc khởi động khi biến môi trường tương ứng bật; mặc định là tắt [3]. Bộ nạp ghi bằng SQL với mã cố định, tìm tuyến theo mã tuyến cố định vì mã tuyến trong cơ sở dữ liệu tự tăng, và bỏ qua toàn bộ nếu vé trình diễn đầu tiên đã có [3].

## 3.2. Giao diện và giao tiếp

Nhiệm vụ chưa có màn hình tính kỳ [1]. Bảng 3.1 liệt kê bốn lời gọi phía máy chủ. Tạo kỳ và tính kỳ cần quyền chạy kỳ; hai lời gọi đọc cần quyền đọc kỳ từ ngày 05/11/2026 [8]. Tiền là số nguyên đồng [3]. Tài liệu sinh từ mã nguồn nằm ở tài liệu API module Chia và Duyệt [9].

Bảng 3.1. Các lời gọi tạo, tính và xem kỳ

| Mục đích | Cách gọi | Ai được gọi | Lỗi nghiệp vụ |
|---|---|---|---|
| Tạo kỳ tháng, nhận tháng dạng năm-tháng, trả 201 | POST /settlement-runs | Người lập kỳ | 400 tháng sai mẫu; 409 tháng đã có kỳ thường; 422 tháng chưa tới |
| Tính kỳ | POST /settlement-runs/{id}/calculations | Người lập kỳ đã tạo kỳ đó | 403 không phải người tạo kỳ; 404 không có kỳ; 409 kỳ không ở trạng thái nháp; 409 phân bổ đã đổi; 422 cửa sổ phân bổ thẳng theo phạm vi tuyến; 422 tổ chức không tham gia bù trừ |
| Xem kỳ, sao kê và dòng của version hiện tại | GET /settlement-runs/{id} | Người lập kỳ, người có quyền đọc kỳ | 404 không có kỳ |
| Danh sách kỳ, tháng mới nhất trước, phân trang từ 1 đến 100 mỗi trang | GET /settlement-runs | Người lập kỳ, người có quyền đọc kỳ | 400 tham số trang không hợp lệ |

Nguồn của bảng: các câu hỏi về đường dẫn và nội dung xem kỳ trong đặc tả nhiệm vụ [3], và bảng lỗi trong tài liệu API [9].

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả: 33 ca kịch bản (T1 đến T33, chạy thành 35 lượt vì ca T10 có ba hàng) chạy trên cơ sở dữ liệu thật qua lời gọi của máy chủ, và 19 ca đơn vị không dùng Spring hay cơ sở dữ liệu [10]. Môi trường: Windows, Git Bash, PostgreSQL 16 trong Docker; lớp test kịch bản tạo cơ sở dữ liệu mới, chạy các bước tạo cấu trúc và tạo nhân viên; đồng hồ test cố định ở 31/10/2026 10:00 giờ Việt Nam; phân hệ Đo được thay bằng bản giả trả đúng các số đã chốt, còn bộ nạp dữ liệu trình diễn và bản phân bổ tạm chạy thật [10][3].

Bảng kết quả dưới đây gom các ca theo nhóm; cột đầu ghi mã ca.

Bảng 3.2. Kết quả kiểm thử tạo và tính kỳ (chạy ngày 31/10/2026 và 01/11/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Bộ nạp dữ liệu trình diễn (T1 đến T4): tắt mặc định; ghi đúng số của thiết kế; chạy hai lần; không ghi chuyến, không tạo kỳ | Không có bộ nạp khi tắt; số đúng thiết kế cơ sở dữ liệu mục 7; không thêm dòng ở lần hai | Đặc tả nhiệm vụ, mục 1.2 [3]; thiết kế cơ sở dữ liệu, mục 7 [11] | Đạt | Đạt |
| Tạo kỳ tháng 10/2026 (T5) | Số hiệu CLR-20261001-001, trạng thái nháp, version 1 | Yêu cầu UP-CLR-23 [12] | Đạt | Đạt |
| Tạo kỳ thứ hai cho tháng 10 (T6) | 409 | Yêu cầu UP-CLR-17 [13] | Đạt | Đạt |
| Tháng 11 khi đang ngày 31/10; tháng 9; giờ Việt Nam qua nửa đêm; tháng sai mẫu (T7 đến T10) | 422; 201 với số hiệu CLR-20260901-001; 201; 400 | Yêu cầu UP-CLR-24 và câu trả lời về tháng được tạo [14][3] | Đạt | Đạt |
| Người duyệt, kế toán gọi lời gọi tạo kỳ (T11) | 403 | Đặc tả nhiệm vụ, mục 1.3 [3] | Đạt | Đạt |
| Tính kỳ với dữ liệu trình diễn (T12) | 4 dòng phân bổ vé thời gian đúng 216.585, 83.415, 209.924 và 290.076; tổng dòng mỗi tổ chức bằng tổng tiền phân bổ của tổ chức đó | Yêu cầu UP-CLR-12 và thiết kế cơ sở dữ liệu, mục 7 [15][11] | Đạt | Đạt |
| Sao kê, tổng kỳ, mã băm, đánh dấu phân bổ (T13 đến T16) | 2 sao kê nháp có số hiệu kết thúc bằng mã tổ chức và V1; doanh thu bằng tổng dòng; mã băm đúng cách ghép đã duyệt; phân bổ đã vào kỳ | Yêu cầu UP-CLR-21, UP-CLR-23, UP-CLR-25 [16][12][17] | Đạt | Đạt |
| Tính lại kỳ đã tính; người khác tính; kỳ không có (T17 đến T19) | 409; 403; 404 | Đặc tả nhiệm vụ, mục 1.4 và câu trả lời về người tính kỳ [3] | Đạt | Đạt |
| Hai dòng vé lượt metro 8.595 và 18.625 (T20, T21) | Hai dòng vé lượt đúng ngày vận hành; mã băm có hai mã chuyến | Yêu cầu UP-CLR-02 và UP-CLR-21 [18][16] | Đạt | Đạt |
| Chỉ có vé lượt metro; tháng trống (T22, T23) | Sao kê của Transerco bằng 0; mã băm của tập rỗng e3b0c442…b855 | Yêu cầu UP-CLR-25 và câu trả lời về mã băm [17][3] | Đạt | Đạt |
| Cửa sổ không phân bổ được; cửa sổ phân bổ thẳng theo phạm vi tuyến; doanh thu của tổ chức ngoài bù trừ; cửa sổ tháng 11, bị hủy, đang tính, của kỳ khác (T24 đến T27) | Nhận mà không ra dòng; 422; 422; chỉ lấy hai cửa sổ hợp lệ | Yêu cầu UP-CLR-11 và câu trả lời về cửa sổ và tổ chức ngoài bù trừ [19][3] | Đạt | Đạt |
| Đánh dấu cửa sổ đã đổi; đọc lại cửa sổ của chính kỳ (T28, T29) | 409; trả lại hai cửa sổ | Đặc tả nhiệm vụ, mục 1.1 và câu trả lời về cửa sổ [3] | Đạt | Đạt |
| Xem kỳ, danh sách, nhật ký (T30 đến T32) | Đúng nội dung; tháng 10 trước tháng 9; mỗi bước một dòng nhật ký | Đặc tả nhiệm vụ, mục 1.5 [3] | Đạt | Đạt |
| Lệnh đánh dấu bỏ sót một cửa sổ (T33) | 409; kỳ vẫn nháp, mã băm vẫn 64 chữ số 0; không dòng, không sao kê; không phân bổ nào đã vào kỳ | Câu trả lời về cửa sổ đổi giữa chừng [3] | Đạt | Đạt |
| Kiểm thử đơn vị (U1 đến U19) | Số hiệu kỳ và sao kê; hai bài phân bổ giữ đúng số; bài 300.000 đồng cho tổng kỳ 300.000; dòng 0 đồng; cửa sổ không phân bổ được; tổ chức ngoài bù trừ (kể cả dòng 0 đồng, vé lượt lẫn phân bổ); sao kê bằng 0; mã băm của tập rỗng, thứ tự theo chữ và theo số; bản tạm cước vé lượt trả rỗng | Yêu cầu UP-CLR-12, UP-CLR-21, UP-CLR-23 và các câu trả lời đã duyệt [15][16][12][3] | Đạt (19 trên 19) | Đạt |

Tổng kết: lớp test kịch bản đạt 35 trên 35 lượt chạy; test đơn vị đạt 19 trên 19; lớp test lược đồ bù trừ của nhiệm vụ trước vẫn đạt 74 trên 74; chạy chung sau vòng rà soát đầu tiên đạt 127 trên 127; toàn bộ test của máy chủ đạt 564 trên 564 ngày 01/11/2026. Không ca nào không đạt hay chưa chạy [10].

Ghi chú về môi trường chạy: test cần chạy khi biến bật ví trình diễn ở trạng thái tắt. Khi biến này bật, bộ nạp ví tạo ví trong cơ sở dữ liệu test, và mọi lớp test dựa trên bộ hỗ trợ đăng nhập không dọn được hành khách. Trên Git Bash cần đặt biến loại trừ đổi đường dẫn, vì Git Bash đổi đường dẫn tiền tố API thành đường dẫn Windows [10].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, tạo kỳ tháng: đạt, theo T5 đến T11 [10].

Mục tiêu 2, tính kỳ đúng, không chia lại: đạt, theo T12, T20, T21 và các test đơn vị về hai bài phân bổ [10].

Mục tiêu 3, mỗi tổ chức bù trừ một sao kê kể cả khi bằng 0: đạt, theo T13, T22 và T23 [10].

Mục tiêu 4, mã băm đầu vào và đánh dấu phân bổ: đạt, theo T15, T16, T21, T23, T24 và T33 [10].

Mục tiêu 5, dữ liệu trình diễn đúng các số đã chốt: đạt, theo T1 đến T4 và T12 [10].

Bản ghi kiểm thử kết luận mã khớp đặc tả, ngày 01/11/2026 [10][20].

## 3.5. Giới hạn

- Kỳ trình diễn chưa có dòng vé lượt, vì bản cài đặt tạm của cước vé lượt trả danh sách rỗng; dòng vé lượt mới được kiểm bằng bản giả trong test [3][10].
- Phần tính lại kỳ, xác nhận sao kê, trình duyệt, duyệt và bằng chứng chưa có trong nhiệm vụ này [21].
- Chưa có màn hình tính kỳ [1][21].
- Kỳ trình diễn chỉ là dữ liệu của hai bài phân bổ đã chốt; bản thật của phân bổ và cước vé lượt do hai phân hệ khác viết [21][4].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Nhận request tạo, tính, xem kỳ | SettlementRunController | server/src/main/java/vn/unipass/controller/SettlementRunController.java |
| Nghiệp vụ tạo và tính kỳ | SettlementRunService, SettlementRunServiceImpl | server/src/main/java/vn/unipass/service/SettlementRunService.java; server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java |
| Phần tính thuần của kỳ, mã băm | SettlementCalculator | server/src/main/java/vn/unipass/service/calculator/SettlementCalculator.java |
| Số hiệu kỳ và sao kê | SettlementNumbers | server/src/main/java/vn/unipass/service/calculator/SettlementNumbers.java |
| Giao diện phân bổ (phân hệ Thu) | PassAllocation | server/src/main/java/vn/unipass/service/PassAllocation.java |
| Giao diện cước vé lượt (phân hệ Đo) | RideQuery | server/src/main/java/vn/unipass/service/RideQuery.java |
| Bản phân bổ tạm | TemporaryPassAllocation, PassAllocationJdbcRepository | server/src/main/java/vn/unipass/service/impl/TemporaryPassAllocation.java; server/src/main/java/vn/unipass/repository/PassAllocationJdbcRepository.java |
| Bản cước vé lượt tạm | NotConnectedRideQuery | server/src/main/java/vn/unipass/service/impl/NotConnectedRideQuery.java |
| Kiểu dữ liệu của cửa sổ phân bổ và cước vé lượt | PassAllocationWindow, PassAllocationRouteLine, SingleRideFare | server/src/main/java/vn/unipass/domain/clearing/ |
| Nhóm phân bổ | AllocationBucket | server/src/main/java/vn/unipass/enums/AllocationBucket.java |
| Yêu cầu tạo kỳ | CreateSettlementRunRequest | server/src/main/java/vn/unipass/dto/request/clearing/CreateSettlementRunRequest.java |
| Chuyển thực thể sang phản hồi | SettlementRunMapper | server/src/main/java/vn/unipass/mapper/SettlementRunMapper.java |
| Bộ nạp dữ liệu trình diễn | ClearingDemoSeeder | server/src/main/java/vn/unipass/database/ClearingDemoSeeder.java |
| Biến bật dữ liệu trình diễn | SEED_CLEARING_DEMO | .env.example |
| Mã lỗi nghiệp vụ của kỳ | SETTLEMENT_PERIOD_INVALID, SETTLEMENT_PERIOD_IN_FUTURE, SETTLEMENT_RUN_ALREADY_EXISTS, SETTLEMENT_RUN_NOT_FOUND, SETTLEMENT_RUN_NOT_MAKER, SETTLEMENT_RUN_NOT_DRAFT, SETTLEMENT_ALLOCATION_CHANGED, SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED, SETTLEMENT_PARTY_MISSING | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Test kịch bản của kỳ | SettlementRunScenarioTest | server/src/test/java/vn/unipass/clearing/SettlementRunScenarioTest.java |
| Test đơn vị của phần tính | SettlementCalculatorTest, SettlementNumbersTest | server/src/test/java/vn/unipass/service/calculator/ |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt tính kỳ, bốn lời gọi và lỗi của chúng, kết quả 33 ca kịch bản cùng 19 ca đơn vị, đối chiếu năm mục tiêu, các giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ tính kỳ, mục 2 (ngoài phạm vi: không có màn hình), phiên bản đã duyệt 31/10/2026. (.vibe/UNI-66/SPECS.md)
[2] Kế hoạch cài đặt tính kỳ, mục về công nghệ, tầng và phần tính thuần. (.vibe/UNI-66/PLAN.md)
[3] Đặc tả nhiệm vụ tính kỳ, mục 1 (các dòng B1 đến B36), mục 3 (dữ liệu) và mục 4 (câu hỏi, câu trả lời của người phụ trách ngày 31/10/2026). (.vibe/UNI-66/SPECS.md)
[4] Giao diện giữa các module, mục 2 và 2.1 (PassAllocation do Tuấn Anh cung cấp, RideQuery do Bảo cung cấp). (docs/specs/architecture/03-giao-dien-module.md)
[5] Đặc tả nhiệm vụ tính kỳ, mục 4, câu hỏi về bản cài đặt tạm của hai giao diện và câu trả lời. (.vibe/UNI-66/SPECS.md)
[6] Đặc tả nhiệm vụ lược đồ bù trừ, mục 1.1 (các luật khóa của dòng kỳ và sao kê). (.vibe/UNI-64/SPECS.md)
[7] Kế hoạch cài đặt tính kỳ, mục 2.1 (luật trong một giao dịch tính kỳ). (.vibe/UNI-66/PLAN.md)
[8] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 3, yêu cầu UP-CLR-35 (quyền đọc kỳ). (docs/specs/kien/srs-08-bu-tru.md)
[9] Tài liệu API module Chia và Duyệt, nhóm lời gọi của kỳ bù trừ, do máy chủ sinh ra. (docs/api/chia-duyet.md)
[10] Bản ghi kết quả kiểm thử tính kỳ, các lần chạy ngày 31/10/2026 và 01/11/2026. (.vibe/UNI-66/TEST.md)
[11] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 7 (ví dụ kiểm chứng). (docs/database/08-revenue-clearing.md)
[12] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-23 (mẫu số hiệu kỳ và sao kê).
[13] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17 (một kỳ mỗi tháng).
[14] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-24 (chỉ có kỳ tháng).
[15] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-12 (tổng dòng bằng tổng phân bổ).
[16] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-21 (mã băm đầu vào).
[17] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-25 (sao kê cho mọi tổ chức bù trừ).
[18] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-02 (dòng vé lượt).
[19] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-11 (kỳ nhận phân bổ).
[20] Đặc tả nhiệm vụ tính kỳ, mục 6 (đối chiếu với đặc tả, kết luận khớp đặc tả ngày 01/11/2026). (.vibe/UNI-66/SPECS.md)
[21] Đặc tả nhiệm vụ tính kỳ, mục 2 (ngoài phạm vi). (.vibe/UNI-66/SPECS.md)
