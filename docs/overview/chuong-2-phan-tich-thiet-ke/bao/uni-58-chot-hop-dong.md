Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-58
Nguồn tham chiếu: Bản đặc tả chức năng chốt hợp đồng liên module, kế hoạch thực hiện, đặc tả module Đo (`.vibe/UNI-58/SPECS.md`, `.vibe/UNI-58/PLAN.md`, `docs/specs/bao/`)

# Chương 2 — Phân tích và thiết kế: Chốt hợp đồng giữa các module

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng chốt hợp đồng

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| Chốt câu trả lời | Điền câu trả lời cho 16 câu hỏi của bản đặc tả vào các tài liệu nguồn | Người phụ trách module Đo, người duyệt đặc tả | [1] |
| Chốt hợp đồng | Mỗi hàm gọi giữa Đo, Thu và Chia & Duyệt có một chữ ký và một nghĩa trong bản hợp đồng giao diện | Người phụ trách ba module | [1] [2] |
| Không viết mã | Không viết mã sản phẩm và không chọn số khi ô trả lời còn trống | Nhóm phát triển | [1] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Các quyết định được ghi theo từng chủ đề trong bảng 2.2.

Bảng 2.2. Quyết định đã chốt

| Chủ đề | Quyết định | Căn cứ |
|---|---|---|
| Nhà vận hành trên chuyến | Thêm bảng tuyến - nhà vận hành vào danh sách bảng cần code | [1] [3] |
| Hàm lấy cự ly | Giữ hai hàm module Thu đã dùng, tính theo số thứ tự điểm dừng; thêm hàm lấy vùng của điểm dừng và hàm lấy nhà vận hành theo ngày | [1] |
| Tạm giữ | Tạm giữ cước từ điểm lên đến điểm cuối của chuyến; không quẹt xuống thì không hoàn | [1] |
| Thiếu tap-out | Buýt dùng ví: giữ nguyên số tạm giữ, cự ly bằng cự ly lúc tạm giữ. Vé thời gian và chuyến miễn phí: demo không suy luận việc quên xuống | [1] |
| Vành đai 1 | Chuyến miễn cước mang loại bao phủ "quyền miễn phí" và trạng thái cước "được miễn"; không thêm giá trị mới vào danh sách loại bao phủ | [1] |
| Thanh toán trong demo | Không tiền mặt, không bán vé lượt tại quầy | [1] |
| Gian lận | Chưa gắn con số ngưỡng; cấm ghi cứng | [1] [4] |
| Dữ liệu lưu trên chuyến | Lưu dòng giá và biến thể lộ trình đã dùng | [1] |
| Nhận diện | Chỉ nhận diện bằng mã QR của ứng dụng; bỏ quẹt thẻ NFC | [1] |
| Dữ liệu mẫu | Điểm lên mặc định của buýt nằm ngoài Vành đai 1; có ít nhất một điểm trong Vành đai 1 cho bài miễn phí | [1] |
| Cự ly hai điểm | Điểm đến đứng trước điểm đi trên cùng biến thể là lỗi nghiệp vụ, không lấy trị tuyệt đối | [1] |
| Dữ liệu cho truy vấn chuyến | Gồm trọng số cước, ngày vận hành, nhà vận hành, cự ly, phương thức vận tải và số tiền cước của chuyến | [1] |
| Mã chuyến | Module Đo tạo mã khi mở chuyến; gửi lại cùng một lần quẹt thì mã không đổi | [1] |
| Dữ liệu trễ và nhóm vé tháng | Demo không nhận quẹt muộn; nhóm người dùng vé tháng miễn phí đã thiết kế, chưa xây dựng | [1] |

Công thức tính cước buýt điện tử đã khóa của dự án: hoàn cước = số đã tạm giữ trừ cước thực, trong đó cước thực = 3.000 đồng cộng 450 đồng nhân số km. Với chuyến 6 km, cước thực là 3.000 + 450 × 6 đồng, và số hoàn là số tạm giữ trừ đi cước đó. Chức năng này chỉ giữ nguyên quy tắc, không tính lại con số mới [5].

## 2.3. Luồng xử lý

1. Người phụ trách module Đo lập bảng câu hỏi, mỗi câu nêu tài liệu đã kiểm và phương án lựa chọn [1].
2. Người duyệt điền ô trả lời. Đặc tả chỉ được duyệt khi mọi ô trả lời có nội dung [1].
3. Sau khi duyệt, câu trả lời được chép vào tài liệu nguồn: đặc tả các phần, thiết kế cơ sở dữ liệu, danh sách bảng cần code và bản hợp đồng giao diện [6].
4. Một script đọc các tài liệu đích và kiểm tra các chuỗi đã chốt có mặt [1].

Nếu một câu trả lời đổi cấu trúc bảng hoặc cột, nhóm phải ghi lý do và phương án vào nhật ký thiết kế trước khi code [7].

## 2.4. Dữ liệu liên quan

Chức năng không ghi vào cơ sở dữ liệu. Nó đọc thiết kế của chuyến đi: nhà vận hành, dòng giá, biến thể lộ trình, cự ly, nguồn cự ly, loại bao phủ và trạng thái cước, cùng vùng của điểm dừng [1]. Mỗi chuyến lưu một nhà vận hành, một dòng giá và một biến thể lộ trình, và các giá trị này không đổi khi danh mục thay đổi về sau [1] [3].

## 2.5. Điểm chưa chốt

Điểm này chưa được chốt: ngưỡng cảnh báo hai lần quẹt không thể đi kịp. Chức năng gian lận sau này sẽ hỏi lại người phụ trách để chọn tốc độ tối đa hoặc thời gian tối thiểu [1].

**Kết đoạn.** Chương này gồm bảng yêu cầu, bảng quyết định theo chủ đề với nguồn, công thức cước đã khóa, bốn bước chốt, dữ liệu mà chức năng đọc và một điểm chưa chốt.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Chốt câu hỏi và hợp đồng liên module", mục 1 và mục 4, duyệt ngày 30/10/2026. (`.vibe/UNI-58/SPECS.md`)
[2] Hợp đồng giao diện giữa ba module, mục 2 (bảng giao diện). (`docs/specs/architecture/03-giao-dien-module.md`)
[3] Thiết kế cơ sở dữ liệu nhóm 02 "Tổ chức và mạng lưới", mục 6.1, và đánh giá phạm vi P0, mục 3, cập nhật ngày 30/10/2026. (`docs/database/02-organization-network.md`, `docs/database/00-danh-gia-va-pham-vi.md`)
[4] Đặc tả yêu cầu phần cảnh báo gian lận, mục 5.1. (`docs/specs/bao/srs-10b-canh-bao-gian-lan.md`)
[5] Quy tắc nghiệp vụ đã khóa của dự án, mục "Locked business rules". (`CLAUDE.md`)
[6] Kế hoạch thực hiện chức năng chốt hợp đồng, mục 3 (danh sách tài liệu cần sửa). (`.vibe/UNI-58/PLAN.md`)
[7] Quy tắc đổi cấu trúc dữ liệu của dự án, mục "Schema change rule". (`CLAUDE.md`)
