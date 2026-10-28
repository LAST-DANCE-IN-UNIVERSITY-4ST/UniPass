Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-28
Nguồn tham chiếu: `.vibe/UNI-28/SPECS.md`, `.vibe/UNI-28/PLAN.md`, `docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md` §4.3, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 2 — Phân tích và thiết kế thẻ và QR 30 giây

## 2.1. Yêu cầu chức năng

- Kích hoạt thẻ: một `APP_QR` hoặc `NFC_CARD` đang dùng mỗi tài khoản; `CCCD_CHIP` không tính (UP-WAL-02, 04).
- Đổi loại thẻ: khóa thẻ cũ rồi kích hoạt thẻ mới trong một giao dịch (UP-WAL-03).
- Cấp QR đổi mỗi 30 giây và tra từ QR ra tài khoản và thẻ.
- Hành khách tự kích hoạt, khóa và lấy QR của thẻ mình.

## 2.2. Vòng đời thẻ

| Hành động | Kết quả |
|---|---|
| Kích hoạt | Thêm một dòng đã gắn tài khoản, `ACTIVE`, không hết hạn. Tài khoản phải tồn tại và `ACTIVE` |
| Khóa | `ACTIVE` thành `BLOCKED` hoặc `LOST`, kèm giờ khóa và lý do bắt buộc |
| Đổi loại | Khóa thẻ đang dùng (nếu có) rồi kích hoạt thẻ mới; thẻ mới lỗi thì thẻ cũ vẫn `ACTIVE` |
| Kích hoạt lại | Không có: thẻ đã khóa không dùng lại; thẻ ảo cấp dòng mới, thẻ vật lý cùng UID bị từ chối |

Mã UID của thẻ vật lý và căn cước chỉ lưu dưới dạng HMAC kèm 4 ký tự cuối để hiển thị. Mã của thẻ ảo cũng được băm theo mã thẻ để thỏa cột bắt buộc.

## 2.3. Mã QR

Dạng `UP1.<mã thẻ>.<giây epoch lúc cấp>.<chữ ký>`. Chữ ký Ed25519 ký trên `UP1|<mã thẻ>|<giây epoch>`. QR không chứa bí mật; chữ ký ngăn làm giả. Mỗi lần cấp tạo QR mới có hạn 30 giây; QR cũ không bị thu hồi, mỗi cái dùng được tới hết 30 giây của nó.

| Tuổi QR | Kết quả |
|---|---|
| Từ 0 đến 29 giây | Dùng được |
| Từ 30 giây trở lên | `QR_CODE_EXPIRED` (422) |
| Cấp ở tương lai | `QR_CODE_EXPIRED` (không có dung sai đồng hồ ở máy chủ) |

Hàm tra QR kiểm chữ ký **trước** tuổi, nên QR giả không biết được nó "hết hạn" hay "sai". Chuỗi sai định dạng hoặc sai chữ ký là `QR_CODE_INVALID` (400).

## 2.4. Giao diện

`FareMediumService` là giao diện `FareMedium` của Thu cho Bảo: `activateCard`, `blockMedium`, `switchCard`, `issueQr`, `findByQr` và hàm trả khóa công khai. Chỉ là hàm Java, không kiểm người đăng nhập. `PassengerFareMediumService` bọc nó cho hành khách và kiểm chủ tài khoản. Bốn endpoint: `GET /fare-media/mine`, `POST /fare-media/app-qr`, `POST /fare-media/{id}/block`, `GET /fare-media/{id}/qr`. Thẻ cứng và căn cước của nhân viên quầy chưa có API vì chưa có quyền cho nhân viên.

## 2.5. Khóa và cấu hình

| Biến | Việc |
|---|---|
| `FARE_MEDIUM_QR_SIGNING_KEY` | Khóa riêng Ed25519 (PKCS#8, Base64), ký QR |
| `FARE_MEDIUM_QR_PUBLIC_KEY` | Khóa công khai tương ứng (X.509, Base64) |
| `FARE_MEDIUM_TOKEN_PEPPER` | Bí mật dài ít nhất 32 ký tự, khóa HMAC của token thẻ |
| `FARE_MEDIUM_QR_KEY_REF` | Nhãn phiên bản khóa, ghi vào cột `KeyRef` |

Không có giá trị mặc định; thiếu hoặc sai thì ứng dụng không khởi động. `node scripts/init-env.mjs` tự sinh cặp khóa và bí mật vào `.env` của người chạy mà không in giá trị. JDK không tính được khóa công khai từ khóa riêng nếu không thêm thư viện, nên có biến thứ tư cho khóa công khai.

## 2.6. Điểm cần xác nhận

- Câu "A2" của ticket không tìm thấy trong tài liệu; được coi là bao phủ bởi cách kích hoạt thẻ, cách ký QR và cách tra QR.
- QR bị chụp lại dùng được trong 30 giây đó; cổng của Bảo có thể nhớ QR đã quẹt.
- Thiết bị cổng cần khóa công khai: chưa có endpoint công khai trả khóa.
