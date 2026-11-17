Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: Bản đặc tả chức năng cải tiến ngữ cảnh cổng, thiết kế cơ sở dữ liệu nhóm tổ chức và mạng lưới, đặc tả module Đo (`.vibe/UNI-104/SPECS.md`, `docs/database/02-organization-network.md`, `docs/specs/bao/00-module-do.md`)

# Chương 1 — Ngữ cảnh cổng soát vé theo đúng quan hệ tuyến, điểm dừng và thiết bị

Chương này giải thích vì sao trang cổng cần lọc điểm dừng theo tuyến, tự gắn thiết bị quẹt thẻ và bỏ chế độ một lần quẹt, và phạm vi của chức năng.

## 1.1. Bài toán

Sau các chức năng chọn ngữ cảnh, quẹt thẻ và quét camera, trang cổng cho nhân viên chọn tuyến, điểm, chiều và thiết bị, rồi quét mã QR [1]. Danh sách điểm lúc đó chỉ lọc theo loại điểm là điểm buýt hoặc ga metro, chưa lọc theo điểm thuộc tuyến đã chọn [1]. Thiết kế dữ liệu quy định điểm thuộc tuyến qua biến thể lộ trình và số thứ tự [2]. Nhân viên còn phải tự chọn thiết bị quẹt thẻ trong toàn danh mục, trong khi mỗi thiết bị đã gắn với một điểm [1] [2]. Trang cũng có chế độ "Một lần quẹt" song song với chuyến lên rồi xuống [1].

Chọn sai điểm hoặc sai thiết bị làm lệch điểm lên, điểm xuống và cước của chuyến trong demo [1]. Chức năng thu hẹp thao tác của nhân viên theo đúng quan hệ tuyến, điểm và thiết bị trong thiết kế mạng [1].

## 1.2. Căn cứ pháp lý và quy định

Bảng 1.1. Quy định áp dụng cho ngữ cảnh cổng

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Màn cổng | Chọn tuyến, điểm, chiều; quét mã QR; ô dán chuỗi khi camera lỗi | [3] |
| Điểm thuộc tuyến | Một điểm thuộc một tuyến qua biến thể lộ trình và số thứ tự | [2] |
| Thiết bị quẹt thẻ | Mỗi thiết bị gắn với một điểm dừng | [2] |
| Cước | Giao diện web không tính cước | [4] |

## 1.3. Mục tiêu của chức năng

1. Sau khi chọn tuyến, danh sách điểm chỉ gồm điểm thuộc tuyến đó, với mọi loại tuyến (mục 3.3) [1].
2. Khi chọn điểm, thiết bị quẹt thẻ đang hoạt động của điểm đó được gắn tự động và chỉ để đọc (mục 3.3) [1].
3. Điểm không có thiết bị hoạt động hiện thông báo; điểm có nhiều thiết bị lấy thiết bị có mã nhỏ nhất (mục 3.3) [1].
4. Trang chỉ còn luồng quẹt lên rồi quẹt xuống (mục 3.3) [1].
5. Đổi tuyến hoặc bỏ điểm thì bỏ thiết bị đã gắn (mục 3.3) [1].

## 1.4. Phạm vi và giới hạn

Đã xây dựng: lọc điểm theo tuyến, gắn thiết bị tự động, thông báo thiếu thiết bị, bỏ chế độ một lần quẹt, xóa thiết bị khi đổi tuyến hoặc bỏ điểm. Toàn bộ nằm ở giao diện [1].

Không thuộc chức năng: thay đổi cấu trúc dữ liệu, thay đổi lời gọi quẹt, thay đổi camera, thêm thiết bị cho mọi điểm [1].

Giới hạn đã biết: dữ liệu mẫu chưa gắn thiết bị cho mọi điểm, nên có điểm không có thiết bị. Chức năng xử lý bằng thông báo và không bổ sung dữ liệu [1].

**Kết đoạn.** Chương này nêu bài toán lọc điểm theo tuyến và tự gắn thiết bị, bốn quy định áp dụng, năm mục tiêu và phạm vi chỉ ở giao diện.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Lọc điểm theo tuyến, tự gán thiết bị quẹt thẻ, bỏ chế độ một lần quẹt", mục 1 và mục 4 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-104/SPECS.md`)
[2] Thiết kế cơ sở dữ liệu nhóm 02 "Tổ chức và mạng lưới", mục 4.8 (thứ tự điểm trên biến thể) và mục 4.11 (thiết bị quẹt thẻ). (`docs/database/02-organization-network.md`)
[3] Đặc tả module Đo, mục 6 (màn hình). (`docs/specs/bao/00-module-do.md`)
[4] Mô tả công nghệ và luồng demo, mục 2: giao diện không tính cước. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
