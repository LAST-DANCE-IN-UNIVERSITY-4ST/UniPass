# Kiến trúc UniPass (arc42, bản rút)

| Mục | Giá trị |
|---|---|
| Phiên bản | 0.1 |
| Trạng thái | `DRAFT` |
| Hạn | 20/11/2026 |

Mười hai mục dưới đây là dàn arc42 đã rút cho đồ án. Bản đầy đủ và cách dùng nằm ở [arc42.org](https://arc42.org/overview) và [arc42-template](https://github.com/arc42/arc42-template). Không chép lời hướng dẫn của mẫu.

## 1. Mục tiêu

Một người dân Hà Nội có một hồ sơ, một thẻ đang dùng, rồi đi được buýt và metro. Cuối kỳ, tiền vé chia đúng cho từng đơn vị và có hai cấp duyệt.

Xong khi demo đi hết đường: đăng ký, mua vé hoặc nạp ví, quẹt lên xuống, tạm giữ và hoàn, chia doanh thu, duyệt, gợi ý vé, một cảnh báo gian lận.

## 2. Ràng buộc

- Hạn nộp 20/11/2026. Chỉ code khoảng 39 bảng P0 trong [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md).
- Tiền là số nguyên VND. Cự ly là mét.
- Công thức giá và DTi lấy từ QĐ 3316/QĐ-UBND ngày 27/06/2025, đính chính bởi QĐ 3553/QĐ-UBND ngày 30/06/2025. Bản diễn giải: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md).
- Ba người: Tuấn Anh (Thu), Bảo (Đo), Kiên (Chia & Duyệt). Phần việc ở [00-phan-cong.md](../../report/00-phan-cong.md).

## 3. Phạm vi

Trong hệ thống: đăng nhập nhân viên, mạng tuyến, hành khách và ưu đãi, giá, ví, bán vé, quẹt, chia doanh thu, gợi ý và một rule gian lận.

Trong hệ thống ở mức P1 (UNI-81, 12/11/2026): thông báo trong app (`IN_APP`) và thư (`EMAIL`) cho hành khách và nhân viên. PostgreSQL là nguồn sự thật; Redis pub/sub chỉ mang tín hiệu "có thông báo mới" (id tài khoản người nhận, không có nội dung), và luồng SSE đẩy tín hiệu đó tới trình duyệt. Hàng đợi gửi là chính `tblNotification` (outbox trong PostgreSQL, không dùng `tblOutboxMessage`). Redis mất thì thông báo không mất, trình duyệt quay về hỏi lại mỗi 30 giây.

Ngoài hệ thống đợt này: EMV, PostGIS, khiếu nại, báo cáo, kênh `PUSH`, `SMS`, `WEBHOOK`, audit hash-chain, dự báo, chuyển khoản kho bạc.

## 4. Chiến lược

- Bảng và công thức đã nằm ở `docs/database/`. Spec này chỉ nói hệ thống phải làm gì.
- Công thức giá nằm trong miền nghiệp vụ, không nằm trong màn hình Next.js.
- Một công thức chỉ nằm ở Spring Boot. Xem [ADR-0003](adr/0003-mot-backend.md) và [cách demo](02-cong-nghe-va-demo.md).
- AI chỉ đọc. AI không ghi số tiền.

## 5. Khối xây dựng

Ba khối là ba khâu của dòng tiền bù trừ. Phân công đổi ngày 11/10/2026. Giao diện giữa khối: [03-giao-dien-module.md](03-giao-dien-module.md).

| Khối | Người | Đưa gì cho bù trừ | Spec |
|---|---|---|---|
| **Thu**: giá, ví, bán vé, khóa chống gửi trùng, gợi ý vé, phân bổ DTi | Tuấn Anh | Giá đã trả, tiền mặt đã thu, dòng phân bổ theo tuyến (`PassAllocation`) | [module](../tuan-anh/00-module-thu.md), [srs-04](../tuan-anh/srs-04-gia.md), [srs-05](../tuan-anh/srs-05-vi.md), [srs-06](../tuan-anh/srs-06-ban-ve.md), [srs-10a](../tuan-anh/srs-10a-goi-y-ve.md), [srs-08](../kien/srs-08-bu-tru.md) (phân bổ) |
| **Đo**: tuyến, hành khách, quẹt thẻ, chuyến, cảnh báo gian lận | Bảo | Số lần lên `a`, cự ly `b`, nhà vận hành chụp lúc đi, cước vé lượt | [module](../bao/00-module-do.md), [srs-02](../bao/srs-02-mang-luoi.md), [srs-03](../bao/srs-03-hanh-khach.md), [srs-07](../bao/srs-07-chuyen-di.md), [srs-10b](../bao/srs-10b-canh-bao-gian-lan.md) |
| **Chia & Duyệt**: đăng nhập và phân quyền, kỳ, sao kê, duyệt hai cấp | Kiên | Sao kê theo tổ chức, hai chữ ký | [module](../kien/00-module-chia.md), [srs-01](../kien/srs-01-dang-nhap.md), [srs-08](../kien/srs-08-bu-tru.md) (kỳ, sao kê, duyệt) |

## 6. Luồng chạy

1. Bảo có tuyến, điểm dừng, và hồ sơ khách.
2. Tuấn Anh tính giá từ bảng giá, bán vé hoặc nạp ví.
3. Bảo nhận lần quẹt, gọi ví của Tuấn Anh để giữ hoặc hoàn cước, rồi lưu chuyến.
4. Tuấn Anh đọc chuyến của Bảo và giá đã trả, chia tiền vé theo DTi thành các dòng theo tuyến. Kiên đọc các dòng đó, thêm vé lượt và tiền mặt, rồi gom sao kê.
5. Hai người khác nhau duyệt kỳ bù trừ. Người lập không tự duyệt. Quyền duyệt kiểm bằng phần đăng nhập của Kiên.
6. Màn hình chỉ hiện số mà API trả về.

## 7. Triển khai

Chưa dựng app rỗng. Khi có task, màn hình ở `web/`, API ở `server/`. Spring Boot giữ công thức. Cách demo nằm ở [02-cong-nghe-va-demo.md](02-cong-nghe-va-demo.md).

## 8. Quy tắc xuyên suốt

- Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần (`tblIdempotencyKey`, phần của Tuấn Anh).
- Đổi giá là thêm dòng mới, không sửa dòng đã có chuyến đi dùng.
- Nhà vận hành của một chuyến được chụp lại lúc đi, không lấy lại từ danh mục sau này.

## 9. Quyết định

| ADR | Trạng thái |
|---|---|
| [0001 Phạm vi P0](adr/0001-pham-vi-p0.md) | ACCEPTED |
| [0002 Tiền là số nguyên](adr/0002-tien-so-nguyen.md) | ACCEPTED |
| [0003 Một backend cho công thức](adr/0003-mot-backend.md) | ACCEPTED |

## 10. Chất lượng

Ba bài dưới đây phải ra đúng số đã ghi. Không làm tròn lại thành số khác.

| Bài | Kết quả |
|---|---|
| Metro ga 1 → ga 2 tuyến 2A | 8.595đ. Ga 1 → ga 12 = 18.625đ |
| Buýt điện tử 6 km | Giữ cước đến cuối tuyến. Xuống xe trả phần thừa. Quên xuống thì không trả |
| Vé 300.000đ | 216.585 + 83.415 = 300.000 |

## 11. Rủi ro

- [Q1] và [Q6] đã có câu trả lời trong [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md). Giá seed gắn văn bản chính thức.
- Công thức nằm ở Spring Boot. FastAPI không được dựng để tính lại.
- Câu hỏi Q2–Q5 và Q7–Q13 trong [README database](../../database/README.md) còn trống. Spec ghi lại, không tự trả lời.
- Ba khối phụ thuộc nhau qua giao diện. Bên dùng viết bản giả trả đúng số đã chốt để làm song song, không chờ nhau.

## 12. Thuật ngữ

| Từ | Nghĩa |
|---|---|
| Tạm giữ cước | Khi lên buýt điện tử, hệ thống giữ một khoản bằng cước đến cuối tuyến. |
| Hoàn phần thừa | Khi xuống xe, trả lại phần giữ thừa so với cước thực. |
| DTi | Phần doanh thu vé thời gian chia cho tuyến i theo số lần lên và cự ly. |
| P0 | Nhóm bảng được code trước 20/11. |
| ABT | Tài khoản giữ số dư. Thẻ chỉ là cách chạm vào tài khoản đó. |
