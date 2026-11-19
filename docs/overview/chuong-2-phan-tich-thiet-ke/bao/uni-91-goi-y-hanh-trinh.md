Trạng thái dán: Chưa khớp spec
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-91
Nguồn tham chiếu: Bản đặc tả chức năng gợi ý hành trình (`.vibe/UNI-91/SPECS.md`, `.vibe/UNI-91/PLAN.md`), hướng dẫn AI gợi ý hành trình (`docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md`), thiết kế cơ sở dữ liệu nhóm AI (`docs/database/10-ai.md`)

# Chương 2 — Phân tích và thiết kế: Gợi ý hành trình

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Tác nhân và việc họ làm

| Tác nhân | Việc làm | Quyền |
|---|---|---|
| Hành khách và khách chưa đăng nhập | Chọn điểm đi, điểm đến, mức ưu tiên (nhanh, cân bằng, tiết kiệm); xem các hành trình, từng bước, bản đồ | Không cần đăng nhập; đăng nhập thì thấy cước theo vé thời gian và cảnh báo số dư |
| Quản trị hệ thống | Xem mô hình đang phục vụ; xem, tạo, tải lên, xóa tập dữ liệu; huấn luyện; xem, sửa tên, xóa, đưa phiên bản vào phục vụ | Quyền xem mô hình để đọc, quyền quản lý mô hình để thay đổi [1] |

Yêu cầu chính: một lượt gợi ý chỉ đọc, không ghi sổ cái, không lưu tọa độ vị trí hiện tại; cước từng chặng là số nguyên đồng do công thức cước của máy chủ tính; khi dịch vụ trí tuệ nhân tạo không trả lời, hành khách vẫn nhận gợi ý theo quy tắc xếp hạng cố định [1].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Hành trình giữa hai trạm metro 2A, ga 1 đến ga 12, có một chặng metro cước 18.625 đồng và thời gian ước tính 24 phút (chờ 3 phút, trên tàu 21 phút) [2].

Với tài khoản có vé thời gian dùng được, mọi chặng hiện cước 0 đồng và cước theo công thức vẫn được báo bên cạnh. Với buýt trợ giá từ trạm Vành đai 1 đến trạm Vành đai 1 trong cửa sổ miễn cước, cước 0 đồng [1][2].

Xếp hạng chọn hành trình theo điểm hữu dụng: thời gian trên xe, chờ, đi bộ, số lần chuyển tuyến và cước, mỗi yếu tố có một hệ số phạt. Mô hình học được hệ số một lần chuyển tuyến nặng khoảng 19 phút ngồi trên xe, một phút chờ hoặc đi bộ nặng gấp khoảng 3 lần. Khách có vé thời gian không bị phạt cước, ví thấp (dưới 20.000 đồng) làm phạt cước nặng thêm một lần rưỡi [1].

## 2.3. Luồng xử lý

Bước 1, xác định hai điểm: một trạm hoặc một tọa độ. Bước 2, tìm các trạm gần mỗi điểm. Bước 3, tìm các hành trình, tối đa hai lần chuyển tuyến. Bước 4, tính cước từng chặng bằng công thức cước, áp miễn cước Vành đai 1 và vé thời gian. Bước 5, loại hành trình bị hành trình khác tốt hơn hoặc bằng ở cả thời gian, cước và số lần chuyển. Bước 6, giữ tối đa 5 hành trình rồi xếp hạng: hỏi dịch vụ trí tuệ nhân tạo (cước chỉ gửi làm đặc trưng), hoặc dùng quy tắc cố định nếu dịch vụ không trả lời hay cấu hình đặt chế độ quy tắc. Bước 7, trả tối đa 3 hành trình kèm hướng dẫn từng bước, xác suất mô hình chọn hành trình và phần đóng góp từng yếu tố [1].

Luồng quản trị mô hình: chọn một tập dữ liệu, chọn một trong bốn thuật toán, huấn luyện ra một phiên bản mới (chưa phục vụ), so sánh số liệu, rồi đưa phiên bản đã chọn vào phục vụ; có thể quay lại phiên bản cũ [1].

## 2.4. Dữ liệu liên quan

Không thêm bảng và không đổi cột nào trong cơ sở dữ liệu. Chức năng đọc mạng lưới tuyến, trạm và khoảng cách tích lũy, đọc vé và số dư ví chỉ để xem, và ghi nhật ký nghiệp vụ. Một bản di chuyển chỉ thêm hai quyền (xem và quản lý mô hình AI) cho vai trò quản trị hệ thống [1][2].

Dữ liệu của mô hình nằm ở dịch vụ trí tuệ nhân tạo dưới dạng tệp: các tập dữ liệu (mỗi tập có thẻ và các dòng lựa chọn), các phiên bản (thẻ và mô hình) và phiên bản đang phục vụ. Bộ dữ liệu gốc gồm các hành trình thật do bộ tìm đường tính trên mạng lưới hiện có; nhãn "được chọn" do bốn nhóm khách ảo (sinh viên, người đi làm cần nhanh, có vé thời gian, người cao tuổi) chọn theo hệ số giả định, nên là dữ liệu mô phỏng [1][2].

## 2.5. Điểm chưa chốt

Ba điểm do người thiết kế đề xuất, chờ người phụ trách xác nhận: nội dung "sửa" một phiên bản (chỉ tên và ghi chú), việc không xóa phiên bản đang phục vụ, và quy tắc trùng tên không phân biệt hoa thường [1]. Phương án chỉ đi bộ cho hai điểm rất gần nhau đã được người dùng quyết định tạm bỏ, nên hai điểm cách vài trăm mét vẫn có thể nhận hành trình có lên tàu [1].

## Tài liệu tham chiếu

[1] Bản đặc tả và kế hoạch chức năng gợi ý hành trình, `.vibe/UNI-91/SPECS.md` và `.vibe/UNI-91/PLAN.md`.
[2] Hướng dẫn làm chức năng AI gợi ý hành trình Bus và Metro, `docs/specs/architecture/04-huong-dan-ai-goi-y-hanh-trinh.md`; số liệu đã khóa trong `docs/database/00-danh-gia-va-pham-vi.md`.
