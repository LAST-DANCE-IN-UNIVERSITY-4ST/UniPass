Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: đặc tả yêu cầu phần Ví và thẻ, thiết kế cơ sở dữ liệu phần tài khoản và ví, đặc tả yêu cầu phần Bán vé (`docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`, `docs/specs/tuan-anh/srs-06-ban-ve.md`)

# Chương 1 — Sổ cái chỉ ghi thêm và nạp ví

Phần này nói vì sao mọi thay đổi số dư ví đi qua một sổ cái chỉ ghi thêm, vì sao dòng sai được sửa bằng một dòng đảo, vì sao mỗi lần nạp ví có một dòng thanh toán, và phạm vi của chức năng.

## 1.1. Bài toán

Mỗi hành khách có một ví gắn với tài khoản đi lại. Tiền nạp vào, tiền tạm giữ khi lên xe và tiền hoàn lại khi xuống xe đều làm đổi số dư. Nếu số dư được sửa trực tiếp mà không để lại dấu vết thì không thể chứng minh số dư đúng, và một dòng ghi nhầm không truy được nguồn [1][2].

Chức năng này đặt một sổ cái bất biến làm nơi ghi duy nhất cho mọi khoản tiền vào ra của ví. Mỗi lần nạp ví ghi một dòng sổ và cập nhật số dư trong cùng một giao dịch. Sai thì ghi thêm một dòng đảo, không sửa dòng cũ [1][2].

## 1.2. Căn cứ pháp lý và quy định

Chức năng này không có căn cứ pháp lý riêng về giá. Quy định đến từ đặc tả yêu cầu và thiết kế cơ sở dữ liệu của hệ thống.

Bảng 1.1. Quy định về sổ cái và nạp ví

| Quy định | Nội dung | Căn cứ |
|---|---|---|
| Cấu trúc ví | Mỗi tài khoản đi lại có một số dư, phương tiện đi và một sổ cái | [1] |
| Nạp ví | Một lần nạp ghi một dòng sổ loại nạp tiền, cộng vào ví, và cập nhật số dư trong cùng một giao dịch | [1][3] |
| Sổ bất biến | Hệ thống không sửa một dòng sổ đã ghi; ứng dụng chỉ có quyền thêm và đọc | [1][2] |
| Sửa sai | Ghi một bút toán đảo ngược hướng, rồi ghi dòng đúng | [2] |
| Số dư và sổ | Số dư bằng tổng các dòng cộng trừ tổng các dòng trừ, và phải khớp tổng sổ sau một chuỗi nạp, giữ và hoàn | [1][2] |
| Nguồn của dòng sổ | Mỗi dòng sổ có đúng một nguồn; dòng nạp ví trỏ tới một dòng thanh toán | [2][4] |

## 1.3. Mục tiêu của chức năng

1. Một lần nạp ví ghi một dòng sổ và cập nhật số dư trong cùng một giao dịch; một bước lỗi thì cả hai bị hủy [3] (xem mục 3.3 chương 3).
2. Hai lần nạp đồng thời không làm mất tiền [3] (xem mục 3.3).
3. Không có câu lệnh nào sửa hoặc xóa sổ, ở cả mã chương trình và cơ sở dữ liệu [3] (xem mục 3.3).
4. Sai thì ghi dòng đảo, mỗi dòng chỉ đảo một lần, và số dư không âm quá hạn mức [3] (xem mục 2.2 chương 2 và mục 3.3).
5. Có hàm kiểm tra số dư bằng tổng sổ [3] (xem mục 3.3).
6. Chỉ chủ tài khoản được nạp và xem số dư [3] (xem mục 3.3).

## 1.4. Phạm vi và giới hạn

Đã xây dựng: nạp ví, nơi ghi sổ dùng chung, dòng đảo, hàm kiểm tra số dư, kiểm quyền nạp và xem số dư, và dữ liệu thử cho ba hành khách [3].

Đã thiết kế nhưng chưa xây dựng: cổng thanh toán thật; hiện mỗi lần nạp chỉ ghi nhận một khoản thanh toán đã thành công [3]; công việc đêm đối soát và cảnh báo khi số dư lệch [3]; phân vùng sổ theo tháng [3]. Việc giữ và hoàn cước buýt, trừ cước metro, mua vé bằng ví và hoàn tiền thuộc các chức năng khác [3].

Điểm này chưa được chốt: khóa chống nạp lặp. Khóa được ghi lại nhưng chưa chặn nạp trùng; gửi lại cùng khóa vẫn nạp hai lần, việc chặn thuộc một chức năng riêng [3].

**Kết đoạn.** Mục 1.1 đến 1.4 nêu bài toán sổ cái và nạp ví, sáu quy định, sáu mục tiêu, phạm vi đã làm và một điểm chưa chốt về khóa chống nạp lặp.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Ví và thẻ, mã UP-SRS-05, yêu cầu UP-WAL-01, UP-WAL-08 và mục 3.2 (`docs/specs/tuan-anh/srs-05-vi.md`).
[2] Thiết kế cơ sở dữ liệu, tài khoản và ví, mục 4.2 và 4.5 (`docs/database/05-account-wallet.md`).
[3] Bản đặc tả nhiệm vụ sổ cái và nạp ví đã được duyệt ngày 28/10/2026, mục 1, 2 và các câu trả lời ở mục 4 của người phụ trách (`.vibe/UNI-26/SPECS.md`).
[4] Đặc tả yêu cầu phần Bán vé, mã UP-SRS-06, yêu cầu UP-SALE-01 về lưu thanh toán (`docs/specs/tuan-anh/srs-06-ban-ve.md`).
