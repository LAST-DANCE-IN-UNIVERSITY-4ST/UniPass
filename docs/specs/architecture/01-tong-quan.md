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

- Hạn nộp 20/11/2026. Chỉ code khoảng 38 bảng P0 trong [00-danh-gia-va-pham-vi.md](../../database/00-danh-gia-va-pham-vi.md).
- Tiền là số nguyên VND. Cự ly là mét.
- Công thức giá và DTi lấy từ QĐ 3316/QĐ-UBND ngày 27/06/2025, đính chính bởi QĐ 3553/QĐ-UBND ngày 30/06/2025. Bản diễn giải: [can-cu-qd-3316.md](../../database/can-cu-qd-3316.md).
- Ba người: Tuấn Anh, Bảo, Kiên. Phần việc ở [00-phan-cong.md](../../report/00-phan-cong.md).

## 3. Phạm vi

Trong hệ thống: đăng nhập nhân viên, mạng tuyến, hành khách và ưu đãi, giá, ví, bán vé, quẹt, chia doanh thu, gợi ý và một rule gian lận.

Ngoài hệ thống đợt này: EMV, PostGIS, khiếu nại, thông báo, báo cáo, audit hash-chain, dự báo, chuyển khoản kho bạc.

## 4. Chiến lược

- Bảng và công thức đã nằm ở `docs/database/`. Spec này chỉ nói hệ thống phải làm gì.
- Công thức giá nằm trong miền nghiệp vụ, không nằm trong màn hình Next.js.
- Một công thức chỉ nằm ở Spring Boot. Xem [ADR-0003](adr/0003-mot-backend.md) và [cách demo](02-cong-nghe-va-demo.md).
- AI chỉ đọc. AI không ghi số tiền.

## 5. Khối xây dựng

| Khối | Người | Spec |
|---|---|---|
| Đăng nhập, tuyến, hành khách | Tuấn Anh | [srs-01](../tuan-anh/srs-01-dang-nhap.md), [srs-02](../tuan-anh/srs-02-mang-luoi.md), [srs-03](../tuan-anh/srs-03-hanh-khach.md) |
| Giá, ví, bán vé | Bảo | [srs-04](../bao/srs-04-gia.md), [srs-05](../bao/srs-05-vi.md), [srs-06](../bao/srs-06-ban-ve.md) |
| Chuyến đi, bù trừ, gợi ý | Kiên | [srs-07](../kien/srs-07-chuyen-di.md), [srs-08](../kien/srs-08-bu-tru.md), [srs-10](../kien/srs-10-ai.md) |

## 6. Luồng chạy

1. Tuấn Anh có tuyến, điểm dừng, và hồ sơ khách.
2. Bảo tính giá từ bảng giá, bán vé hoặc nạp ví.
3. Kiên nhận lần quẹt, giữ hoặc hoàn cước, rồi chia tiền vé theo DTi.
4. Hai người khác nhau duyệt kỳ bù trừ. Người lập không tự duyệt.
5. Màn hình chỉ hiện số mà API trả về.

## 7. Triển khai

Chưa dựng app rỗng. Khi có task, màn hình ở `web/`, API ở `server/`. Spring Boot giữ công thức. Cách demo nằm ở [02-cong-nghe-va-demo.md](02-cong-nghe-va-demo.md).

## 8. Quy tắc xuyên suốt

- Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần (`tblIdempotencyKey`, phần của Bảo).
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
- Câu hỏi Q2–Q5 và Q7–Q10 trong [README database](../../database/README.md) còn trống. Spec ghi lại, không tự trả lời.

## 12. Thuật ngữ

| Từ | Nghĩa |
|---|---|
| Tạm giữ cước | Khi lên buýt điện tử, hệ thống giữ một khoản bằng cước đến cuối tuyến. |
| Hoàn phần thừa | Khi xuống xe, trả lại phần giữ thừa so với cước thực. |
| DTi | Phần doanh thu vé thời gian chia cho tuyến i theo số lần lên và cự ly. |
| P0 | Nhóm bảng được code trước 20/11. |
| ABT | Tài khoản giữ số dư. Thẻ chỉ là cách chạm vào tài khoản đó. |
