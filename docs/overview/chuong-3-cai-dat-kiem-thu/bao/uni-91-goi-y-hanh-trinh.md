Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-91
Nguồn tham chiếu: Kết quả kiểm thử và kế hoạch của chức năng gợi ý hành trình (`.vibe/UNI-91/TEST.md`, `.vibe/UNI-91/PLAN.md`, `.vibe/UNI-91/DELIVERY.md`), phát hiện của task UNI-95 (`.vibe/UNI-95/REVIEW.md`)

# Chương 3 — Cài đặt và thử nghiệm: Gợi ý hành trình

## 3.1. Cách triển khai

Cơ sở dữ liệu. Chức năng không thêm bảng và không đổi cột. Một bản di chuyển chỉ thêm hai quyền (xem và quản lý mô hình AI) cho vai trò quản trị hệ thống [1].

Máy chủ. Bộ tìm hành trình tìm theo số lần lên xe, tối đa hai lần chuyển tuyến; cước từng chặng do công thức cước duy nhất tính; một dịch vụ xếp hạng hỏi dịch vụ trí tuệ nhân tạo và dùng quy tắc cố định khi dịch vụ không trả lời. Một bộ dịch vụ quản trị mô hình chuyển các thao tác xem, tạo, tải lên, xóa tập dữ liệu, huấn luyện, sửa, xóa và đưa phiên bản vào phục vụ sang dịch vụ trí tuệ nhân tạo, kiểm quyền và ghi nhật ký người làm [1].

Dịch vụ trí tuệ nhân tạo. Viết bằng ngôn ngữ Python, lưu tập dữ liệu và phiên bản dưới dạng tệp. Có bốn thuật toán: mô hình lựa chọn rời rạc (có phần đóng góp từng yếu tố) và ba thuật toán cây (cây quyết định, rừng ngẫu nhiên, tăng cường độ dốc) [1][2].

## 3.2. Giao diện và giao tiếp

Trang tìm đường cho hành khách: hai ô chọn điểm đi và điểm đến (địa chỉ, bản đồ, điểm dừng, vị trí hiện tại), danh sách hành trình, trang chi tiết từng bước kèm bản đồ, nhãn "AI xếp hạng", xác suất và thanh đóng góp từng yếu tố [1].

Trang quản trị "Mô hình AI" cho quản trị hệ thống gồm bốn tab: tổng quan (số lớn và hai biểu đồ thanh, giải thích dài nằm trong dấu hỏi), tập dữ liệu (xem toàn bộ dòng, mỗi trang 20 dòng; tạo mô phỏng; tải tệp; xóa), huấn luyện (chọn tập và thuật toán) và phiên bản (xem, sửa, xóa, đưa vào phục vụ bằng biểu tượng) [1].

## 3.3. Kiểm thử

Các ca máy chủ chạy bằng Maven, dịch vụ trí tuệ nhân tạo bằng pytest, giao diện bằng Vitest, còn màn hình được duyệt bằng tay (người dùng gửi lệnh duyệt giao diện). Lần chạy ngày 23/11/2026 [3].

Bảng 3.1. Kết quả kiểm thử gợi ý hành trình

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Metro 2A, ga 1 đến ga 2 | Cước chặng 8.595 đồng, 4 phút, 700 m | Số đã khóa của dự án [4] | Đúng như mong đợi | Đạt |
| Metro 2A, ga 1 đến ga 12 | Cước chặng 18.625 đồng, 24 phút, 12.500 m | Số đã khóa của dự án [4] | Đúng như mong đợi, cả khi dịch vụ trí tuệ nhân tạo xếp hạng | Đạt |
| Phân bổ vé 300.000 đồng | 216.585 cộng 83.415 | Số đã khóa của dự án [4] | Không đổi (kiểm hồi quy) | Đạt |
| Buýt trợ giá, lên và xuống trong Vành đai 1, ngày 16/11/2026 | Cước 0, cước theo công thức vẫn báo | Quy định miễn cước [4] | Đúng như mong đợi | Đạt |
| Tài khoản có vé thời gian | Mọi chặng cước 0 | Đặc tả [3] | Đúng như mong đợi | Đạt |
| Số dư 19.999 đồng và 20.000 đồng | Ví thấp ở 19.999, không ở 20.000 | Đặc tả, câu trả lời Q18 [3] | Đúng như mong đợi | Đạt |
| Dịch vụ trí tuệ nhân tạo hỏng, hết giờ, trả rỗng hoặc trả thiếu ứng viên | Vẫn trả 200, xếp theo quy tắc, nhãn dự phòng | Đặc tả [3] | Đúng như mong đợi | Đạt |
| Bộ tìm đường so với vét cạn | Cùng thời gian nhanh nhất theo số lần lên xe | Tài liệu hướng dẫn [2] | Khớp trên bộ mạng thử của task; task UNI-95 tìm thấy 23 lượt lệch trên 300 mạng khác | Còn lỗi, xem 3.5 |
| Quyền xem và quản lý mô hình | Chưa đăng nhập 401; thiếu quyền 403; đủ quyền 200; mỗi thay đổi ghi nhật ký; không có dòng sổ cái | Câu trả lời Q41 [3] | Đúng như mong đợi | Đạt |
| Tải tệp tập dữ liệu lỗi | Báo dòng lỗi đầu tiên; quá 5 MB bị từ chối; tên tệp do hệ thống đặt | Câu trả lời Q45 [3] | Đúng như mong đợi | Đạt |
| Xóa phiên bản đang phục vụ; xóa tập gốc | Bị từ chối, còn nguyên | Đặc tả [3] | Đúng như mong đợi | Đạt |
| Tên tập hoặc phiên bản trùng (khác hoa thường) | Bị từ chối | Đặc tả [3] | Đúng như mong đợi | Đạt |

Tổng: 113 ca đạt, 5 ca chờ người chạy trên thiết bị thật (vị trí hiện tại và hộp chọn điểm trên điện thoại), 0 ca không đạt, 0 ca chưa chạy [3].

Bảng 3.2. Độ chính xác của bốn cách xếp hạng trên 159 truy vấn kiểm tra (tập gốc, 792 truy vấn, nhãn mô phỏng)

| Cách xếp hạng | AI chọn đúng trên 100 lần (Top-1) |
|---|---|
| Luôn chọn hành trình nhanh nhất | 46 |
| Luôn chọn hành trình rẻ nhất | 45 |
| Trọng số đặt tay | 75 |
| Mô hình lựa chọn học được | 74 |
| Rừng ngẫu nhiên và tăng cường độ dốc | 74 (0,742) |
| Cây quyết định | 74 (0,736) |

Kết luận đúng của bảng này: các mô hình học được hơn rõ hai cách sắp xếp đơn giản, nhưng không hơn trọng số đặt tay; chênh lệch giữa các mô hình nằm trong mức dao động ngẫu nhiên (sai số chuẩn khoảng 0,035). Dữ liệu là mô phỏng nên kết quả chỉ chứng minh phương pháp ước lượng, không chứng minh cách người Hà Nội chọn [1][3].

## 3.4. Kết quả đối chiếu với đặc tả

Phần tìm hành trình, tính cước, vé thời gian, miễn cước Vành đai 1 và ví thấp khớp đặc tả. Phần xếp hạng bằng trí tuệ nhân tạo, trang quản trị và quản lý tập dữ liệu, phiên bản khớp đặc tả. Kết luận chung vẫn là chưa khớp, vì còn hai phát hiện nghiêm trọng của task UNI-95 trên bộ tìm đường chưa sửa, năm ca thiết bị thật chưa có người xác nhận và hai bước review được bỏ qua theo yêu cầu [1][3][5].

## 3.5. Giới hạn

Bộ tìm đường đôi khi bỏ nhầm hành trình tốt hơn khi hai điểm đến cho cùng chuỗi chặng (23 trên 300 mạng thử), và chỉ giữ một nhãn đến sớm nhất mỗi trạm nên thiếu một số phương án rẻ hơn [5]. Hai điểm rất gần nhau vẫn có thể nhận hành trình có lên xe vì chưa có phương án đi bộ. Nhãn dữ liệu là mô phỏng; học từ lựa chọn thật của khách chưa xây dựng. Phiên bản và tập dữ liệu tạo trên giao diện nằm trong vùng lưu của dịch vụ và mất khi dựng lại hình ảnh chứa dịch vụ nếu chưa gắn ổ lưu bền [1].

## 3.6. Tham chiếu mã nguồn

Bảng 3.3. Tên kỹ thuật dùng trong chương

| Việc | Tên trong mã nguồn |
|---|---|
| Tìm hành trình | `JourneyPlanner`, `JourneyParetoFilter`, `NearbyStopFinder`, `TravelTimeCalculator`, `JourneyGuideBuilder` |
| Xếp hạng quy tắc | `JourneyScoreCalculator` |
| Dịch vụ gợi ý | `JourneyRecommendationServiceImpl`, `JourneyController` (`POST /journeys/recommend`) |
| Gọi dịch vụ AI | `HttpJourneyRankingClient`, `HttpAiModelClient`, `AiModelServiceImpl`, `AiModelController` (`/ai-models/journey-ranking/...`) |
| Dịch vụ AI | `api/domain/journey_ranking.py`, `api/application/journey_training.py`, `journey_datasets.py`, `journey_model_store.py`, `api/app/routers/journey.py` |
| Giao diện | `features/journey/`, `features/aiModels/`, `app/(dashboard)/journey`, `app/(dashboard)/ai-models` |
| Quyền | `AI:READ`, `AI:MANAGE` (`V51__ai_model_permissions.sql`) |

## Tài liệu tham chiếu

[1] Bản đặc tả và kế hoạch chức năng gợi ý hành trình, `.vibe/UNI-91/SPECS.md` và `.vibe/UNI-91/PLAN.md`.
[2] Hướng dẫn làm chức năng AI gợi ý hành trình Bus và Metro, `docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md`.
[3] Kết quả kiểm thử của chức năng, `.vibe/UNI-91/TEST.md`.
[4] Đánh giá và phạm vi thiết kế cơ sở dữ liệu, các số liệu đã khóa, `docs/database/00-danh-gia-va-pham-vi.md`.
[5] Báo cáo review của task UNI-95 về phần AI gợi ý hành trình, `.vibe/UNI-95/REVIEW.md`.
