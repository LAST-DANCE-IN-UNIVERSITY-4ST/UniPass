Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: Bản đặc tả chức năng mạng lưới, đặc tả yêu cầu phần tuyến - điểm dừng - thiết bị, kế hoạch thực hiện (`.vibe/UNI-59/SPECS.md`, `docs/specs/bao/srs-02-mang-luoi.md`, `.vibe/UNI-59/PLAN.md`)

# Chương 2 — Phân tích và thiết kế: Mạng lưới tuyến và dữ liệu mẫu

## 2.1. Tác nhân và yêu cầu

Bảng 2.1. Yêu cầu của chức năng mạng lưới

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-NET-01 | Lưu tổ chức, tuyến, biến thể lộ trình, điểm dừng, thứ tự điểm và thiết bị | Nhóm phát triển | [1] |
| UP-NET-02 | Mỗi điểm dừng mang mã vùng: trong Vành đai 1 hoặc ngoài Vành đai 1 | Module Thu, cổng quẹt | [1] |
| UP-NET-03 | Lấy nhà vận hành của tuyến theo ngày | Module Chia & Duyệt | [1] |
| UP-NET-05 | Lấy cự ly buýt từ cự ly tích lũy theo thứ tự điểm | Module Thu | [1] |
| UP-NET-06 | Chặng metro tính theo từng tuyến | Module Thu | [1] |
| UP-NET-07 | Dữ liệu mẫu có một tuyến buýt, một tuyến metro, 8 đến 12 điểm | Nhóm phát triển | [1] |
| Danh sách chỉ đọc | Ba danh sách tuyến, điểm dừng, thiết bị cho màn hình cổng, không cần đăng nhập | Nhân viên cổng | [2] [3] |

Yêu cầu UP-NET-04 (đổi điểm dừng thì tạo biến thể lộ trình mới) được hoãn sang chức năng sau [2]. Chức năng không có thao tác thêm, sửa, xóa danh mục [2].

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Điểm dừng nằm trên một biến thể lộ trình theo số thứ tự, mỗi điểm có cự ly tích lũy tính từ điểm đầu [2]. Cự ly giữa hai điểm lấy từ cự ly tích lũy. Nếu điểm đến đứng trước điểm đi thì chức năng báo lỗi nghiệp vụ và không lấy trị tuyệt đối [2] [4].

Dữ liệu mẫu có tám điểm [2]. Tuyến buýt có năm điểm: ba điểm ngoài Vành đai 1 ở cự ly 0 m, 6.000 m và 15.000 m (điểm cuối), và hai điểm trong Vành đai 1 ở 16.000 m và 17.000 m, chỉ dùng cho bài miễn cước [2]. Tuyến metro có ba ga ngoài Vành đai 1 ở 0 m, 700 m và 12.500 m [2]. Thiết bị quẹt thẻ mẫu gắn tại điểm đầu của tuyến buýt, nằm ngoài Vành đai 1, để chuyến 6 km không bị miễn [2].

Ví dụ buýt. Lên ở điểm 0 m, xuống ở điểm 6.000 m thì cước điện tử là 5.700 đồng. Số tạm giữ khi lên là 9.750 đồng, tính cho cự ly từ điểm lên đến điểm cuối là 15.000 m, và số hoàn khi xuống là 4.050 đồng [2]. Công thức cước là 3.000 đồng cộng 450 đồng nhân số km, và các con số được chép từ đặc tả [2] [5].

Ví dụ metro. Ga 1 đến ga 2 cách nhau 700 m, cước 8.595 đồng. Ga 1 đến ga 12 cách nhau 12.500 m, cước 18.625 đồng [2] [5].

Mỗi tuyến mẫu có một nhà vận hành chính: tuyến buýt thuộc Transerco, tuyến metro thuộc Metro. Hiệu lực từ ngày nạp dữ liệu đến sáu tháng sau [2].

## 2.3. Luồng xử lý

1. Khi cờ cấu hình bật, máy chủ nạp dữ liệu mẫu lúc khởi động [3].
2. Module Thu, khi tạm giữ hoặc hoàn cước, gọi bản truy vấn mạng để lấy cự ly theo số thứ tự điểm [2].
3. Nếu số thứ tự điểm đến nhỏ hơn điểm đi, bản truy vấn trả lỗi nghiệp vụ và không trả số mét [2].
4. Màn hình cổng gọi ba danh sách chỉ đọc để hiển thị tuyến, điểm dừng và thiết bị [3].

## 2.4. Dữ liệu liên quan

Dữ liệu gồm: tổ chức; tuyến; biến thể lộ trình của tuyến; điểm dừng có mã vùng; thứ tự điểm trên biến thể kèm cự ly tích lũy; thiết bị quẹt thẻ; và quan hệ tuyến - nhà vận hành theo thời gian [1] [2]. Một tuyến có nhiều biến thể lộ trình, mỗi biến thể thuộc một tuyến, và một biến thể có nhiều điểm theo thứ tự [1]. Quan hệ tuyến - nhà vận hành là bảng mới của chức năng này, kèm ngày hiệu lực đầu và cuối [2].

## 2.5. Điểm chưa chốt

Bộ dữ liệu mẫu tám điểm mô tả ở trên về sau được thay đổi. Ngày 10/11/2026 mã và tọa độ của các ga metro và tuyến BRT được đổi sang dữ liệu thật, còn cự ly khóa ga 1 đến ga 2 là 700 m và ga 1 đến ga 12 là 12.500 m được giữ nguyên [6]. Spec không nêu việc tám điểm buýt mẫu còn nguyên sau thay đổi này. Người phụ trách cần xác nhận phần nào của bộ dữ liệu tám điểm còn được dùng.

**Kết đoạn.** Chương này gồm yêu cầu của chức năng, quy tắc cự ly và dữ liệu mẫu cùng hai ví dụ có số, bốn bước xử lý, dữ liệu liên quan và điểm chưa chốt về bộ dữ liệu mẫu.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần tuyến, điểm dừng và thiết bị, mục 3 và mục 3.1. (`docs/specs/bao/srs-02-mang-luoi.md`)
[2] Bản đặc tả chức năng "Hoàn thiện mạng lưới và dữ liệu seed", mục 0, mục 1 và mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-59/SPECS.md`)
[3] Kế hoạch thực hiện chức năng, mục 4 (các lời gọi chỉ đọc) và mục 7 (cờ cấu hình nạp dữ liệu mẫu). (`.vibe/UNI-59/PLAN.md`)
[4] Bản đặc tả chức năng "Chốt câu hỏi và hợp đồng liên module", câu trả lời về thứ tự điểm, duyệt ngày 30/10/2026. (`.vibe/UNI-58/SPECS.md`)
[5] Quy tắc nghiệp vụ đã khóa của dự án (Metro 2A ga 1 đến ga 2: 8.595 đồng; ga 1 đến ga 12: 18.625 đồng; công thức cước buýt). (`CLAUDE.md`)
[6] Thiết kế cơ sở dữ liệu nhóm 02, mục "Nhật ký thay đổi thiết kế", dòng ngày 10/11/2026. (`docs/database/02-organization-network.md`)
