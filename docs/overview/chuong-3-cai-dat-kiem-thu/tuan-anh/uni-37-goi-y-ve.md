Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: Bảng hành vi và câu hỏi nghiệp vụ, kế hoạch triển khai, báo cáo kiểm thử, báo cáo đánh giá và mô tả kỹ thuật mô hình của chức năng (`.vibe/UNI-37/`, `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md`)

# Chương 3 — Cài đặt và thử nghiệm gợi ý gói vé rẻ hơn

Phần này mô tả cách cài đặt gợi ý và dịch vụ Python, lệnh gọi giữa hai bên, kết quả 8 ca kịch bản và 10 hàng đơn vị, số liệu huấn luyện mô hình và các giới hạn còn lại.

## 3.1. Cách triển khai

Giao diện: chức năng chưa có màn hình. Spec không nêu phần này [1].

Máy chủ chính (Spring Boot): một dịch vụ gọi trực tiếp giữa các thành phần, không có bộ điều khiển mới vì chưa có lệnh đọc gợi ý [1]. Một lớp tính toán thuần chọn gói rẻ nhất và tính mức tiết kiệm. Phần cộng chi phí vé lượt dùng lại hàm trọng số của phân bổ doanh thu, không lặp công thức [2]. Một thành phần gọi dịch vụ Python qua HTTP, có thời gian chờ cấu hình và trả xác suất mặc định 0,5 khi lỗi, không chặn việc ghi gợi ý [1][2].

Dịch vụ Python (FastAPI): một dịch vụ riêng chạy trong một container của Docker Compose, chỉ huấn luyện và phục vụ xác suất chấp nhận. Đây là ngoại lệ duy nhất của quyết định một máy chủ [3]. Dịch vụ không có kết nối đến cơ sở dữ liệu, nên không thể ghi tiền cả về mặt vật lý lẫn về mã [1].

Cơ sở dữ liệu: PostgreSQL 16, một bản di chuyển mới thêm bảng đăng ký mô hình và khóa ngoại thật từ bảng gợi ý trỏ vào đó. Bản di chuyển trước chỉ tạo cột mà không có khóa ngoại [1].

Giao dịch: các bước đọc và lời gọi HTTP nằm ngoài giao dịch; chỉ bước ghi cuối cùng giữ giao dịch riêng, để không giữ kết nối cơ sở dữ liệu trong lúc chờ mạng. Không có lệnh sửa bảng tiền nào [2][4].

## 3.2. Giao diện và giao tiếp

Chức năng không có màn hình và máy chủ chính không có lệnh gọi HTTP mới. Dịch vụ Python có một lệnh gọi nội bộ, tự có trang Swagger riêng và không được xuất vào tài liệu API của máy chủ chính [1].

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy xác suất khách chấp nhận một gợi ý | POST /score | Dịch vụ Python, do máy chủ chính gọi |

Giao diện đọc chuyến của phần đo chuyến đi có thêm một chữ ký đọc theo tài khoản; bản chưa nối vẫn từ chối [1].

## 3.3. Kiểm thử

Các ca sinh từ đặc tả. Phần Java chạy bằng Maven trên PostgreSQL 16 trong Docker; phần Python chạy bằng pytest; môi trường Linux, JDK 21, Python 3.12. Phần đo chuyến đi chưa có mã nên kiểm thử dùng bản giả lịch sử chuyến [5].

Bảng 3.1. Kết quả các ca kịch bản

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Lịch sử 60 lần lên tàu, 540.000 m, chi phí vé lượt giả định 939.000 đồng, hành khách phổ thông | Đúng một gợi ý, gói tháng; tiết kiệm 439.000 đồng | UP-AI-02 [6]; số trong báo cáo kiểm thử [5] | Đạt | Đạt |
| Cùng lịch sử, hành khách ưu tiên | Giá vé tháng 250.000 đồng; tiết kiệm 689.000 đồng | UP-AI-02 [6]; số trong báo cáo kiểm thử [5] | Đạt | Đạt |
| Chi phí vé lượt bằng đúng 500.000 đồng | Không ghi gợi ý (rẻ hơn nghĩa là nhỏ hơn thật) | UP-AI-02 [6]; câu trả lời về điều kiện ghi [2] | Đạt | Đạt |
| Chi phí vé lượt 23.400 đồng, thấp hơn mọi gói | Không ghi gợi ý | UP-AI-02 [6] | Đạt | Đạt |
| Đọc số dư và sổ cái sau khi sinh gợi ý | Không có dòng sổ mới, số dư không đổi | UP-AI-04 [6] | Đạt | Đạt |
| Đọc dòng gợi ý vừa ghi | Mô hình trỏ đúng dòng đang hiệu lực của bảng đăng ký, có khóa ngoại thật | Câu trả lời về bảng đăng ký mô hình [2] | Đạt | Đạt |
| Bản giả của dịch vụ Python trả 0,5 | Vẫn ghi đúng một gợi ý; xác suất trong phần giải thích là 0,5. Nhánh lỗi mạng thật kiểm riêng ở hàng đơn vị cuối | Quy tắc mô hình không quyết định việc ghi [2][3] | Đạt | Đạt |
| Khách ưu tiên còn hiệu lực tại thời điểm tính | Chi phí đã nhân hệ số của gói tháng ghi 250.000 đồng, không phải 500.000 đồng | Câu trả lời về hạng giá [2] | Đạt | Đạt |

Bảng 3.2. Kết quả các hàng kiểm thử đơn vị (10 hàng: 4 của lớp tính toán Java, 5 của dịch vụ Python, 1 của thành phần gọi HTTP)

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Cước một tuyến: 8.000 đồng nhân 1.000 cộng 700 m nhân 850 đồng mỗi km | 8.595.000 một phần nghìn đồng, tức 8.595 đồng | Số bắt buộc của dự án [7] | Đạt | Đạt |
| Cộng dồn nhiều tuyến, 60 lượt và 540.000 m | 939.000.000 một phần nghìn đồng, tức 939.000 đồng, không mất tiền do làm tròn từng tuyến | Báo cáo kiểm thử [5] | Đạt | Đạt |
| Nhân hệ số các gói với cửa sổ 30 ngày | 30 nhân 50.000 là 1.500.000; 5 nhân 200.000 là 1.000.000 (5 là phần nguyên làm tròn lên của 30 chia 7); 1 nhân 500.000 là 500.000 | Quyết định kỹ thuật về hệ số [2] | Đạt | Đạt |
| Mức tiết kiệm khi giá gói lớn hơn chi phí vé lượt | 0, không âm | Quy tắc mức tiết kiệm [2][8] | Đạt | Đạt |
| Mô hình Python: xác suất cho đầu vào bất kỳ | Nằm trong khoảng từ 0 đến 1 | Quy tắc mô hình [3] | Đạt | Đạt |
| Mô hình Python: xác suất ở mức tiết kiệm cao và thấp | Mức cao không nhỏ hơn mức thấp | Cách sinh dữ liệu huấn luyện [9] | Đạt | Đạt |
| Gọi lệnh chấm điểm của dịch vụ Python với mô hình giả | 200; xác suất từ 0 đến 1; đúng mã mô hình | Quy tắc mô hình [3] | Đạt | Đạt |
| Gọi lệnh chấm điểm với số âm | 422 | Quy tắc đầu vào không phải tiền [3] | Đạt | Đạt |
| Gọi lệnh chấm điểm với số thực | 422, không ép về số nguyên | Quy tắc đầu vào không phải tiền [3] | Đạt | Đạt |
| Thành phần gọi HTTP thật nối tới cổng không ai lắng nghe | Trả 0,5 và có ít nhất một dòng cảnh báo | Vòng đánh giá một [4] | Đạt | Đạt |

Tổng hợp: 8 ca kịch bản đạt, 0 không đạt, 0 chưa chạy; 10 hàng đơn vị đạt. Chạy riêng từng lớp: lớp tính toán 4 trên 4, kịch bản 8 trên 8, thành phần gọi HTTP 1 trên 1, phần Python 5 trên 5 [5]. Tổng số test của cả bộ máy chủ chính được ghi khác nhau ở hai tài liệu, nên trang này không nêu con số đó.

Số liệu huấn luyện mô hình, chạy ngày 02/11/2026 trên dữ liệu demo tự sinh bám theo chính sách giá và vé của hệ thống: 2.000 mẫu, độ chính xác trên tập huấn luyện 0,75, độ chính xác trên tập kiểm tra 0,775, diện tích dưới đường cong ROC (AUC-ROC) trên tập kiểm tra 0,8467 [5]. Nhóm đã thử hai bộ dữ liệu công khai (UCI Bank Marketing và UCI In-Vehicle Coupon Recommendation) rồi loại, trước khi chọn dữ liệu mô phỏng; số đo và lý do loại ghi ở mô tả kỹ thuật mô hình [9].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (sinh đúng một gợi ý khi có gói rẻ hơn): đạt, hai ca phổ thông và ưu tiên. Mục tiêu 2 (không ghi khi giá bằng hoặc thấp hơn mọi gói): đạt, hai ca biên. Mục tiêu 3 (không đổi số dư, không thêm dòng sổ): đạt. Mục tiêu 4 (xác suất chấp nhận không quyết định việc ghi): đạt, ca bản giả và hàng đơn vị lỗi mạng thật [5]. Kết luận đối chiếu: khớp đặc tả, sau khi sửa các phát hiện của vòng đánh giá một và ghi nhận câu trả lời về sự đồng ý cá nhân hóa [2][4].

## 3.5. Giới hạn

Mô hình học trên dữ liệu demo tự sinh, nên xác suất mô hình trả chưa phản ánh hành vi khách thật [2]. Bản demo coi mọi tài khoản đã đồng ý cá nhân hóa, vì bảng ghi sự đồng ý ngoài phạm vi mã nguồn [2]. Chưa có lệnh đọc gợi ý, luồng nhận hoặc bỏ, lịch chạy tự động, theo dõi mô hình hay kiểm định A/B [2]. Ca kịch bản bản giả không mô phỏng lỗi mạng thật; nhánh lỗi mạng chỉ được kiểm ở một hàng đơn vị [5].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Tiến trình sinh gợi ý | TicketRecommendationServiceImpl, generateRecommendation | server/src/main/java/vn/unipass/service/impl |
| Quy tắc thuần: chọn gói, tiết kiệm, hệ số | TicketRecommendationCalculator | server/src/main/java/vn/unipass/service/calculator |
| Hàm trọng số dùng lại | DtiAllocationCalculator.weightMilli | server/src/main/java/vn/unipass/service/calculator |
| Gợi ý và đăng ký mô hình | TicketRecommendation, AiModelRegistry | server/src/main/java/vn/unipass/entity |
| Trạng thái gợi ý | TicketRecommendationStatus | server/src/main/java/vn/unipass/enums |
| Thành phần gọi dịch vụ Python | RecommendationScoringClient, HttpRecommendationScoringClient | server/src/main/java/vn/unipass/service |
| Chữ ký đọc chuyến theo tài khoản | RideQuery.ridesOfAccountInWindow, NotConnectedRideQuery | server/src/main/java/vn/unipass/service |
| Bảng gợi ý, bảng đăng ký mô hình | tblTicketRecommendation, tblAiModelRegistry | server/src/main/resources/db/migration (bản 12 và 21) |
| Dịch vụ Python | api/ (lệnh /score, script train_recommendation_model.py) | api |
| Kiểm thử | TicketRecommendationCalculatorTest, TicketRecommendationScenarioTest, HttpRecommendationScoringClientTest | server/src/test |

**Kết đoạn.** Phần này nêu cách cài đặt, lệnh gọi nội bộ, 8 ca kịch bản và 10 hàng đơn vị đều đạt, số liệu huấn luyện, đối chiếu bốn mục tiêu, các giới hạn và bảng tham chiếu mã nguồn của gợi ý gói vé rẻ hơn.

## Tài liệu tham chiếu

[1] Kế hoạch triển khai của chức năng gợi ý vé, các bước và quyết định thiết kế. (.vibe/UNI-37/PLAN.md)
[2] Bảng hành vi và câu hỏi nghiệp vụ của chức năng, các câu trả lời ngày 02/11/2026. (.vibe/UNI-37/SPECS.md)
[3] Quyết định kiến trúc 0003, một máy chủ, phần sửa đổi ngày 02/11/2026. (docs/specs/architecture/adr/0003-mot-backend.md)
[4] Báo cáo đánh giá vòng một của chức năng. (.vibe/UNI-37/REVIEW.md)
[5] Báo cáo chạy kiểm thử của chức năng, bảng ca kịch bản, hàng đơn vị và số liệu huấn luyện. (.vibe/UNI-37/TEST.md)
[6] Đặc tả yêu cầu phần Gợi ý vé, yêu cầu UP-AI-02 và UP-AI-04. (docs/specs/tuan-anh/srs-10a-goi-y-ve.md)
[7] Quy tắc nghiệp vụ đã chốt của dự án, bảng số bắt buộc (tàu 2A, ga 1 đến ga 2, 8.595 đồng). (CLAUDE.md)
[8] Thiết kế cơ sở dữ liệu nhóm 10, Trí tuệ nhân tạo, mục 4.2 (mức tiết kiệm không âm). (docs/database/10-ai.md)
[9] Mô tả kỹ thuật mô hình gợi ý vé, mục 2 và 3. (docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md)
