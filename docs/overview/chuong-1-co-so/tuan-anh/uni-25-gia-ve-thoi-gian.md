Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-25
Nguồn tham chiếu: Quyết định 3316/QĐ-UBND, Nghị quyết 07/2019/NQ-HĐND, đặc tả yêu cầu phần Giá vé và phần Bán vé, thiết kế cơ sở dữ liệu phần hành khách và đối tượng ưu tiên (`docs/database/can-cu-qd-3316.md`, `docs/specs/tuan-anh/srs-04-gia.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`, `docs/database/03-passenger-identity-entitlement.md`)

# Chương 1 — Tra giá vé thời gian theo đối tượng

Phần này nói vì sao giá vé ngày, vé tuần, vé tháng được tra từ bảng giá theo đối tượng và theo ngày, ai được hưởng giá ưu tiên, các mức giá và phạm vi của chức năng.

## 1.1. Bài toán

Vé ngày, vé tuần và vé tháng đa phương thức có giá khác nhau tùy sản phẩm, tùy đối tượng người mua và tùy ngày. Riêng vé tháng có hai mức: phổ thông và ưu tiên [1]. Đặc tả coi việc tự lùi về giá thường khi thiếu dòng giá ưu tiên là tính sai tiền cho người được giảm [6].

Chức năng này cho phần bán vé một cách tra giá duy nhất theo sản phẩm, đối tượng và ngày. Kết quả mang mã dòng giá, vì giá trên dòng đơn được chốt lúc đặt và phải lưu lại để sau này tái hiện đúng giá đó [3].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định về giá vé thời gian và hạng ưu tiên

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Giá vé ngày | 50.000 đ, một giá cho mọi người | [1] |
| Giá vé tuần | 200.000 đ, một giá cho mọi người | [1] |
| Giá vé tháng | 500.000 đ phổ thông, 250.000 đ ưu tiên | [1] |
| Hỗ trợ vé tháng | Ngân sách Thành phố hỗ trợ 50% giá vé tháng cho học sinh, sinh viên, công nhân khu công nghiệp | [2] |
| Tra giá vé tháng | Theo sản phẩm, đối tượng và khoảng ngày hiệu lực | [3] |
| Giá ưu tiên | Khách có ưu tiên đã duyệt và sản phẩm cho phép thì được giá ưu tiên; vé tháng ưu tiên của bản demo bằng 50% giá thường của chính sản phẩm đó | [4] |
| Giá trên dòng đơn | Chốt lúc đặt, theo sản phẩm, đối tượng và ngày hiệu lực | [4] |
| Nhóm miễn vé | Người cao tuổi, trẻ em dưới 6 tuổi, người có công và các nhóm khác được miễn vé, không hưởng giá ưu tiên | [2][5] |

Nhóm miễn vé nằm ngoài phạm vi của chức năng này [6].

## 1.3. Mục tiêu của chức năng

1. Tra đúng giá vé ngày, tuần, tháng từ bảng giá, không từ số ghi cứng [3] (xem mục 3.3 chương 3).
2. Vé tháng ưu tiên ra 250.000 đ, bằng 50% giá thường 500.000 đ của chính sản phẩm [4] (xem mục 3.3).
3. Chỉ khách đã được xác nhận mới nhận giá ưu tiên; không đủ điều kiện thì không bị tính nhầm giá thấp [4] (xem mục 2.2 chương 2 và mục 3.3).
4. Kết quả mang mã dòng giá để bên bán vé chốt giá [4] (xem mục 3.3).
5. Không có dòng giá thì báo lỗi, không lùi về giá thường [6] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: hàm tra giá cho phần bán vé, quy tắc chọn hạng giá, giao diện hỏi đối tượng ưu tiên và một bản mặc định không xác nhận ai [6].

Ngoài phạm vi chức năng này: bản thật của giao diện hỏi đối tượng ưu tiên do module Đo (Bảo) cài. Theo đặc tả, đến khi bản thật được nối thì bản mặc định không xác nhận ai, nên chưa khách nào nhận giá ưu tiên [6]. Tạo đơn, phát hành vé, giá vé tháng metro một tháng sau đính chính, vé dài hạn từ 2 đến 12 tháng, vé tập thể và vé miễn phí chưa nằm trong chức năng [6]. Chức năng chưa có điểm gọi qua HTTP [6].

Điểm này chưa được chốt: nếu đối tượng ưu tiên hết hạn sau khi khách đã mua vé tháng giá ưu tiên, vé vẫn dùng đủ 30 ngày hay bị thu hồi phần chênh. Câu hỏi này dành cho người duyệt [6].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán tra giá theo đối tượng, tám quy định về giá và hạng ưu tiên, năm mục tiêu, phạm vi đã làm và một điểm chưa chốt.

## Tài liệu tham chiếu

[1] Quyết định 3316/QĐ-UBND ngày 27/06/2025 của UBND Thành phố Hà Nội, Phụ lục IV (`docs/database/can-cu-qd-3316.md`, mục 3.3).
[2] Nghị quyết 07/2019/NQ-HĐND ngày 10/07/2019 của HĐND Thành phố Hà Nội, Điều 2 khoản 3 điểm b và c (`docs/database/can-cu-qd-3316.md`, mục 2.5).
[3] Đặc tả yêu cầu phần Giá vé, mã UP-SRS-04, yêu cầu UP-FARE-05 (`docs/specs/tuan-anh/srs-04-gia.md`).
[4] Đặc tả yêu cầu phần Bán vé, mã UP-SRS-06, yêu cầu UP-SALE-02 và UP-SALE-03 (`docs/specs/tuan-anh/srs-06-ban-ve.md`).
[5] Quyết định 3316/QĐ-UBND, mục 3.1.2 về vé không tính tiền (`docs/database/can-cu-qd-3316.md`, mục 2.2).
[6] Bản đặc tả nhiệm vụ tra giá vé thời gian đã được duyệt ngày 27/10/2026, mục 1, 2 và 6.3 (`.vibe/UNI-25/SPECS.md`).
