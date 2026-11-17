Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: Đặc tả Gợi ý vé (UP-AI-01, 02, 04, 05), thiết kế cơ sở dữ liệu nhóm Trí tuệ nhân tạo mục 1 và 4.2, quyết định kiến trúc về một máy chủ (sửa đổi ngày 02/11/2026), bảng hành vi và câu hỏi nghiệp vụ của chức năng (`docs/specs/tuan-anh/srs-10a-goi-y-ve.md`, `docs/database/10-ai.md`, `.vibe/UNI-37/SPECS.md`)

# Chương 1 — Gợi ý gói vé rẻ hơn

Phần này nói vì sao hệ thống gợi ý cho hành khách đổi sang gói vé thời gian rẻ hơn, các quy tắc của việc gợi ý, mục tiêu và phạm vi đã làm.

## 1.1. Bài toán

Hành khách đi nhiều có thể trả tiền theo từng lượt trong nhiều ngày liên tiếp, trong khi một gói vé ngày, vé tuần hoặc vé tháng liên thông cho cùng lịch đi có thể rẻ hơn. Hành khách thường không tự tính được. Ví dụ từ kiểm thử: lịch sử 30 ngày có tổng chi phí vé lượt giả định là 939.000 đồng, còn vé tháng phổ thông giá 500.000 đồng [7].

Chức năng này đọc lịch sử chuyến thật của một tài khoản trong 30 ngày, tính lại chi phí nếu khách chỉ mua vé lượt, so với giá ba gói đang bán, và ghi một gợi ý nếu có gói rẻ hơn thật. Chức năng chỉ đọc dữ liệu chuyến và ghi một bảng gợi ý riêng; không tạo hay đổi số tiền nào [1][3].

Hệ thống Transport for London tính cộng dồn tiền trả theo lượt của một thẻ trong ngày và trong tuần rồi áp mức trần thấp hơn, và dùng đúng một công thức giá trên lịch sử chuyến thật của tài khoản đó. Mô tả này lấy từ tài liệu kiến thức nền của nhóm [6]. Spec không nêu khảo sát hệ thống gợi ý vé trong nước.

## 1.2. Căn cứ pháp lý và quy định

Chức năng không dựa vào văn bản pháp luật. Căn cứ là đặc tả, thiết kế cơ sở dữ liệu và quyết định kiến trúc.

Bảng 1.1. Quy tắc của gợi ý gói vé

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Lưu gợi ý | Hệ thống lưu gợi ý vé trong một bảng riêng | [1] |
| So sánh gói | So giá các gói trên lịch sử chuyến của khách, chỉ ra gói rẻ hơn nếu có | [1] |
| Không ghi khi không rẻ hơn | Không ghi gì khi không có gói nào rẻ hơn chi phí vé lượt | [1][3] |
| Không đổi tiền | Không thêm, sửa, xóa số dư, dòng sổ, giá, vé hay kỳ bù trừ | [1][2] |
| Không khóa ngoại từ bảng tiền | Bảng tiền không có khóa ngoại trỏ sang bảng gợi ý | [1] |
| Cửa sổ quan sát | 30 ngày tính đến thời điểm tính | [3] |
| Hạn gợi ý | 7 ngày sau khi sinh | [3] |
| Công thức giá | Dùng công thức cước và bảng giá có sẵn, không tính lại ở nơi khác | [3][5] |
| Vai trò của mô hình học máy | Chỉ trả xác suất khách chấp nhận gợi ý; không tính, không đọc, không ghi số tiền | [4][8] |

Quy tắc chung của dự án: trí tuệ nhân tạo có thể gợi ý vé và không bao giờ ghi một số tiền [8].

## 1.3. Mục tiêu của chức năng

1. Sinh đúng một gợi ý khi có gói rẻ hơn thật và ghi đúng giá, hạng khách, mức tiết kiệm (mục 2.2 và 3.3) [1][3].
2. Không ghi gợi ý khi giá bằng nhau hoặc khi chi phí vé lượt thấp hơn mọi gói (mục 2.2 và 3.3) [1][3].
3. Không đổi số dư và không thêm dòng sổ (mục 2.2 và 3.3) [1].
4. Bổ sung một xác suất chấp nhận do mô hình học máy tính, mà việc ghi gợi ý và số tiền không phụ thuộc vào mô hình (mục 2.3 và 3.3) [3][4].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: tính chi phí vé lượt giả định, chọn gói rẻ nhất, ghi gợi ý, một dịch vụ Python huấn luyện và phục vụ mô hình xác suất chấp nhận [3][4].

Đã thiết kế nhưng chưa xây dựng: màn hình hay lệnh gọi để hiển thị gợi ý cho hành khách, luồng khách nhận hoặc bỏ gợi ý, chạy theo lịch, theo dõi mô hình và kiểm định A/B [3].

Điểm này chưa được chốt: thiết kế yêu cầu gợi ý chỉ sinh khi hành khách đã đồng ý cá nhân hóa, nhưng bảng ghi sự đồng ý nằm ngoài phạm vi mã nguồn, nên bản demo coi mọi tài khoản đã đồng ý [2][3]. Mô hình học trên dữ liệu demo tự sinh, vì hệ thống chưa có hàng nhận hay bỏ gợi ý thật nào [3].

**Kết đoạn.** Phần này nêu nhu cầu gợi ý gói vé rẻ hơn, chín quy tắc, bốn mục tiêu và phạm vi đã làm của chức năng.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Gợi ý vé, yêu cầu UP-AI-01, 02, 04, 05. (docs/specs/tuan-anh/srs-10a-goi-y-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 10, Trí tuệ nhân tạo, mục 1 và 4.2, kèm điều kiện về sự đồng ý cá nhân hóa ở các dòng 92 và 257. (docs/database/10-ai.md)
[3] Bảng hành vi và câu hỏi nghiệp vụ của chức năng gợi ý vé, các câu trả lời ngày 02/11/2026. (.vibe/UNI-37/SPECS.md)
[4] Quyết định kiến trúc 0003, một máy chủ, phần sửa đổi ngày 02/11/2026 (ngoại lệ cho dịch vụ Python). (docs/specs/architecture/adr/0003-mot-backend.md)
[5] Tài liệu giao diện giữa các module, mục 3 (công thức chỉ nằm ở bên cung cấp). (docs/specs/architecture/03-giao-dien-module.md)
[6] Tài liệu kiến thức nền Gợi ý gói vé rẻ hơn, mục 2.1 (hệ thống giới hạn mức trần của Transport for London). Tài liệu ghi đường dẫn nguồn gốc nhưng không ghi ngày truy cập. (docs/specs/tuan-anh/uni-37-kien-thuc-goi-y-ve.md)
[7] Báo cáo kiểm thử của chức năng, bảng ca kịch bản. (.vibe/UNI-37/TEST.md)
[8] Quy tắc nghiệp vụ đã chốt của dự án. (CLAUDE.md)
