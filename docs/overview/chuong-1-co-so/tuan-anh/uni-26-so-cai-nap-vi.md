Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-26
Nguồn tham chiếu: `.vibe/UNI-26/SPECS.md`, `docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md`, `docs/database/06-ticket-sales-payment.md`

# Chương 1 — Sổ cái chỉ ghi thêm và nạp ví

Phần này nói vì sao mọi thay đổi số dư ví phải đi qua một sổ cái chỉ ghi thêm, vì sao sai thì ghi dòng đảo thay vì sửa, và vì sao mỗi lần nạp ví cần một dòng thanh toán.

## 1.1. Khảo sát

### 1.1.1. Yêu cầu

- Mỗi tài khoản đi lại có một số dư và một sổ cái. Không được sửa hay xóa một dòng sổ đã ghi (srs-05, UP-WAL-08).
- Số dư sau một chuỗi nạp, giữ và hoàn phải bằng tổng sổ (srs-05 mục 3.2).
- Nạp ví ghi một dòng sổ loại `TOPUP` và cập nhật số dư trong cùng một giao dịch (UP-WAL-01).

### 1.1.2. Căn cứ trong tài liệu thiết kế

[05-account-wallet.md](../../../database/05-account-wallet.md) mục 4.5: sổ `tblLedgerEntry` bất biến, ứng dụng chỉ có quyền `INSERT` và `SELECT`, sửa sai bằng bút toán đảo `REVERSAL`. Mục 4.2: số dư cập nhật nguyên tử trong cùng giao dịch với dòng sổ, đối soát `BalanceVnd = Σ(CR) − Σ(DR)`.

## 1.2. Vì sao sổ chỉ ghi thêm

Sổ là bằng chứng cho mọi khoản tiền vào ra. Nếu một dòng sửa được thì không còn cách chứng minh số dư đúng. Vì vậy ứng dụng không có câu lệnh sửa hay xóa sổ, cơ sở dữ liệu thu hồi quyền `UPDATE` và `DELETE` của vai trò ứng dụng, và một trigger chặn cả chủ sở hữu.

## 1.3. Dòng đảo

Khi một dòng sai (nạp nhầm, giao dịch bị hủy, khiếu nại được chấp nhận), hệ thống ghi thêm một dòng `REVERSAL` ngược hướng, cùng số tiền, trỏ về dòng gốc. Dòng gốc vẫn còn nguyên nên kiểm toán truy được toàn bộ câu chuyện. Một dòng chỉ được đảo một lần, dòng đảo không đảo lại được, và nếu khách đã tiêu hết tiền nạp thì lần đảo bị từ chối để số dư không âm quá hạn mức.

## 1.4. Vì sao nạp ví cần một dòng thanh toán

Mỗi dòng sổ phải có đúng một nguồn. Dòng nạp ví lấy nguồn là một dòng `tblPayment`. Khi chưa có cổng thanh toán thật, mỗi lần nạp ghi một dòng thanh toán đã thành công, loại `WALLET_TOPUP`, phương thức `PAYMENT_GATEWAY`, để sau này cổng thật thay vào mà sổ không đổi.

## 1.5. Công nghệ

Chỉ dùng Spring Boot, JPA, JDBC và PostgreSQL đã có trong dự án. Không thêm thư viện.
