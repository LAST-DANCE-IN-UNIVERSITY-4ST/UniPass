Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: `.vibe/UNI-28/SPECS.md`, `docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md` §4.3, `docs/database/00-danh-gia-va-pham-vi.md`, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 1 — Một thẻ đang dùng và mã QR 30 giây

Phần này nói vì sao mỗi tài khoản chỉ có một thẻ đang dùng, vì sao thẻ ảo hiện mã QR đổi mỗi 30 giây, và vì sao giấy tờ căn cước không bị tính vào giới hạn.

## 1.1. Khảo sát

### 1.1.1. Quy trình thẻ của hệ thống TRAMOC

Hệ thống nhà nước chỉ cho mỗi tài khoản định danh kích hoạt **một** trong hai loại thẻ tại một thời điểm: thẻ ảo (`APP_QR`) trên điện thoại hoặc thẻ vật lý (`NFC_CARD`). Trước đây thiết kế cho phép nhiều thẻ cùng lúc trên một ví; quy trình nhà nước sửa lại thành một thẻ ([00-danh-gia-va-pham-vi.md](../../../database/00-danh-gia-va-pham-vi.md)). Thẻ ảo hiện mã QR đổi mỗi 30 giây.

### 1.1.2. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-WAL-02 | Một tài khoản chỉ được một thẻ `APP_QR` hoặc `NFC_CARD` ở trạng thái `ACTIVE` |
| UP-WAL-03 | Đổi loại thẻ phải khóa thẻ cũ rồi mới kích hoạt thẻ mới |
| UP-WAL-04 | Giấy tờ căn cước dùng soát vé miễn phí không tính vào giới hạn một thẻ |

Ca kiểm tra đã chốt: kích hoạt thẻ thứ hai khi thẻ đầu còn `ACTIVE` thì bị từ chối; QR hết 30 giây thì không dùng được nữa.

## 1.2. Vì sao một thẻ

Một thẻ đang dùng giúp biết ai đang quẹt qua cổng và chặn việc dùng chung nhiều thẻ trên cùng một ví. Giới hạn nằm ở hai tầng: mã ứng dụng kiểm trước để báo lỗi rõ, và chỉ mục duy nhất của cơ sở dữ liệu giữ lại khi hai yêu cầu đến cùng lúc.

## 1.3. Vì sao QR đổi mỗi 30 giây

Một QR tĩnh bị chụp màn hình là dùng được mãi. QR của thẻ ảo chứa mã thẻ, thời điểm cấp và chữ ký, và chỉ được chấp nhận 30 giây sau khi cấp. Thiết bị ở cổng chỉ cần khóa công khai để kiểm chữ ký, nên khóa ký không rời máy chủ ([05-account-wallet.md](../../../database/05-account-wallet.md) §4.3).

## 1.4. Vì sao CCCD không tính

Người từ 60 tuổi và trẻ dưới 6 tuổi được dùng căn cước hoặc thẻ ảo để soát vé miễn phí. Căn cước ở đây chỉ là một phương tiện để quẹt; việc xác thực danh tính nằm ở bảng danh tính của Bảo. Vì vậy một tài khoản có thể giữ căn cước và một thẻ cùng lúc.

## 1.5. Công nghệ

Chữ ký Ed25519 và HMAC-SHA256 dùng thư viện có sẵn của JDK. Không thêm thư viện.
