Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-27
Nguồn tham chiếu: `.vibe/UNI-27/SPECS.md`, `docs/specs/tuan-anh/srs-05-vi.md`, `docs/database/05-account-wallet.md` §6, `docs/database/07-afc-events-rides.md` mục B.5, `docs/database/00-danh-gia-va-pham-vi.md`

# Chương 1 — Giữ cước, hoàn phần thừa và trừ một lần

Phần này nói vì sao xe buýt điện tử phải tạm giữ cước đến cuối tuyến rồi hoàn phần thừa, vì sao quên quẹt xuống thì không hoàn, và vì sao metro chỉ trừ một lần.

## 1.1. Khảo sát

### 1.1.1. Quy trình trên xe buýt

Thiết bị trên xe buýt không biết hành khách xuống ở đâu lúc họ lên. Vì vậy lúc quẹt lên, hệ thống tính cước từ điểm lên đến cuối tuyến và tạm giữ khoản đó trong ví. Lúc quẹt xuống, hệ thống tính lại cước thực từ điểm lên đến điểm xuống và hoàn phần thừa. Quên quẹt xuống thì khoản đã giữ trở thành cước cuối, không có dòng hoàn ([00-danh-gia-va-pham-vi.md](../../../database/00-danh-gia-va-pham-vi.md), [05-account-wallet.md](../../../database/05-account-wallet.md) mục 6).

### 1.1.2. Yêu cầu

| Mã | Nội dung |
|---|---|
| UP-WAL-05 | Lên buýt điện tử ghi `DR FARE_HOLD` bằng cước đến cuối tuyến. Số dư nhỏ hơn khoản đó thì từ chối |
| UP-WAL-06 | Xuống buýt ghi `CR FARE_RELEASE` bằng phần thừa. Quên xuống thì không có dòng hoàn |
| UP-WAL-07 | Metro cổng, khi giá đã biết lúc vào, ghi `FARE_CHARGE` một lần |

Ca kiểm tra đã chốt: buýt 6 km, phần hoàn bằng khoản giữ trừ (3.000 + 450×6) = 5.700.

## 1.2. Vì sao hoàn bằng dòng sổ riêng

Khoản giữ và khoản hoàn là hai dòng riêng trong sổ cái chỉ ghi thêm (xem trang UNI-26). Không dòng nào bị sửa, nên kiểm toán luôn đọc được đủ ba bước: giữ, hoàn, số dư. Sau một cụm giữ và hoàn, số dư phải bằng tổng sổ (srs-05 mục 3.2).

## 1.3. Vì sao metro chỉ trừ một lần

Với metro, giá đã biết trước khi vào vì vé tính theo cặp ga, nên không cần giữ rồi hoàn. Cước metro tính riêng cho từng tuyến, hai tuyến khác nhau không cộng chung một cước ([srs-02](../../../specs/bao/srs-02-mang-luoi.md) UP-NET-06).

## 1.4. Phân chia giữa hai module

Module Thu (Tuấn Anh) cung cấp ví; module Đo (Bảo) xử lý quẹt thẻ và chuyến đi, và gọi ví qua giao diện `Wallet`. Cự ly đến cuối tuyến và giữa hai ga do Bảo cung cấp qua `NetworkQuery` ([03-giao-dien-module.md](../../../specs/architecture/03-giao-dien-module.md)). Công thức cước chỉ nằm ở một nơi, `FareService` của Thu.

## 1.5. Công nghệ

Chỉ dùng Spring Boot, JDBC và PostgreSQL đã có trong dự án. Không thêm thư viện.
