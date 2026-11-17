Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-59
Nguồn tham chiếu: Bản đặc tả chức năng mạng lưới và dữ liệu mẫu, thiết kế cơ sở dữ liệu nhóm tổ chức và mạng lưới, đặc tả yêu cầu phần tuyến - điểm dừng - thiết bị (`.vibe/UNI-59/SPECS.md`, `docs/database/02-organization-network.md`, `docs/specs/bao/srs-02-mang-luoi.md`)

# Chương 1 — Mạng lưới tuyến, điểm dừng và dữ liệu mẫu

Chương này giải thích vì sao hệ thống cần danh mục tuyến và điểm dừng có mã vùng trước khi ghi nhận lần quẹt thẻ và chuyến đi, và chức năng này xây dựng phần nào.

## 1.1. Bài toán

Cước buýt và metro tính theo số mét giữa điểm lên và điểm xuống [1]. Hệ thống không có danh mục tuyến, điểm dừng và cự ly tích lũy thì không có số mét để đưa vào công thức cước, và không biết điểm lên nằm trong hay ngoài Vành đai 1 để quyết định miễn cước [2].

Trước chức năng này, phần mã chỉ có một bản truy vấn mạng chưa kết nối, từ chối mọi lời gọi. Bảng tuyến - nhà vận hành mà thiết kế yêu cầu chưa có trong cơ sở dữ liệu [3].

Chức năng bổ sung bảng đó, đưa vào bộ dữ liệu mẫu gồm một tuyến buýt, một tuyến metro và tám điểm dừng, cài bản truy vấn mạng thật cho các module khác gọi, và mở ba danh sách chỉ đọc cho màn hình cổng [3].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho mạng lưới và dữ liệu mẫu

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Vùng miễn cước | Vành đai 1 là vùng miễn cước buýt trợ giá từ 01/07/2026 đến 30/06/2027; xe buýt du lịch không được miễn | [2] |
| Cự ly buýt | Lấy từ cự ly tích lũy trên tuyến, không lấy từ khoảng cách đường chim bay | [2] |
| Cự ly metro | Mỗi chặng tính theo từng tuyến; cự ly hai tuyến khác nhau không cộng vào một cước | [2] |
| Dữ liệu mẫu | Một tuyến buýt, một tuyến metro và từ 8 đến 12 điểm dừng, mỗi điểm có mã vùng | [2] |
| Công thức cước | Buýt 3.000 đồng cộng 450 đồng mỗi km; metro 8.000 đồng cộng 850 đồng mỗi km | [1] |

## 1.3. Mục tiêu của chức năng

1. Cơ sở dữ liệu có bảng tuyến - nhà vận hành và bộ dữ liệu mẫu đúng số tuyến, số điểm (mục 2.2 và mục 3.3) [3].
2. Các module khác gọi được bản truy vấn mạng để lấy cự ly, vùng và nhà vận hành (mục 2.2 và mục 3.3) [3].
3. Màn hình cổng đọc được danh sách tuyến, điểm dừng và thiết bị mà không có thao tác thêm, sửa, xóa (mục 3.3) [3].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: bảng tuyến - nhà vận hành, bộ dữ liệu mẫu, bản truy vấn mạng thật và ba danh sách chỉ đọc [3].

Đã thiết kế nhưng chưa xây dựng: thêm, sửa, xóa tuyến, điểm và thiết bị qua giao diện; màn hình quản trị mạng lưới; việc tạo biến thể lộ trình mới khi đổi điểm dừng [3].

Số tổ chức trong dữ liệu mẫu đã được trả lời ngày 17/10/2026: năm tổ chức [2]. Bộ dữ liệu mẫu 8 điểm của chức năng này về sau được thay đổi, xem mục 2.5 của chương 2 [4].

**Kết đoạn.** Chương này nêu bài toán thiếu danh mục mạng lưới, các quy định về vùng, cự ly và dữ liệu mẫu, ba mục tiêu và phạm vi chỉ đọc không có thao tác quản trị.

## Tài liệu tham chiếu

[1] Quy tắc nghiệp vụ đã khóa của dự án, mục "Locked business rules" (công thức cước buýt và metro). (`CLAUDE.md`)
[2] Đặc tả yêu cầu phần tuyến, điểm dừng và thiết bị, mục 1.5, mục 3 (UP-NET-02, UP-NET-05, UP-NET-06, UP-NET-07) và mục 5.1. (`docs/specs/bao/srs-02-mang-luoi.md`)
[3] Bản đặc tả chức năng "Hoàn thiện mạng lưới và dữ liệu seed", mục 0, mục 1 và mục 4, duyệt ngày 02/11/2026. (`.vibe/UNI-59/SPECS.md`)
[4] Thiết kế cơ sở dữ liệu nhóm 02, mục "Nhật ký thay đổi thiết kế", dòng ngày 10/11/2026. (`docs/database/02-organization-network.md`)
