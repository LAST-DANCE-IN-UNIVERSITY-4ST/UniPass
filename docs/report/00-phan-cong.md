# Phân công báo cáo UniPass

Ba người, ba phần. Cả nhóm nộp **một** báo cáo. Hạn **20/11/2026**. Chỉ code khoảng 39 bảng ở [phạm vi P0](../database/00-danh-gia-va-pham-vi.md).

Mỗi người viết và code phần của mình. Tuấn Anh giữ hai trang chung: mở đầu và kết luận. Bảo và Kiên đọc hai trang đó và sửa câu thuộc phần mình.

## Vì sao chia như dưới đây

Bài toán lõi là bù trừ doanh thu. Khách trả tiền một lần, rồi số tiền đó được chia cho nhiều nhà vận hành theo DTi và qua hai cấp duyệt ([08](../database/08-revenue-clearing.md)).

Phân công đổi ngày 11/10/2026. Bản cũ dồn quẹt thẻ, bù trừ, AI và cả ba bài kiểm tra vào một người. Bản mới chia theo ba khâu của dòng tiền. Mỗi người có một khâu, một phần khó, và một bài kiểm tra bắt buộc:

```text
THU (Bảo) ──► ĐO (Tuấn Anh) ──► CHIA & DUYỆT (Kiên)
```

Chi tiết từng module ở `docs/specs/<người>/00-module-*.md`. Giao diện giữa ba module: [03-giao-dien-module.md](../specs/architecture/03-giao-dien-module.md).

## Báo cáo gồm những file nào

| File | Nội dung | Người viết |
|---|---|---|
| `00-phan-cong.md` | File này | Cả nhóm |
| `01-mo-dau.md` | Bài toán, mục tiêu, phạm vi đến 20/11 | Tuấn Anh chấp bút |
| `02-tuan-anh.md` | Module Đo: tuyến, hành khách, quẹt thẻ, chuyến, cảnh báo gian lận | Tuấn Anh |
| `03-bao.md` | Module Thu: giá, ví, bán vé, khóa chống gửi trùng, gợi ý vé | Bảo |
| `04-kien.md` | Module Chia & Duyệt: đăng nhập và phân quyền, chia DTi, kỳ, sao kê, duyệt | Kiên |
| `05-kiem-thu.md` | Cách kiểm tra | Mỗi người thêm hàng của mình |
| `06-ket-luan.md` | Demo làm được gì, phần để trên giấy | Tuấn Anh chấp bút |

Chi tiết bảng vẫn nằm ở `docs/database/`. Trang báo cáo chỉ kể phần đó dùng để làm gì, không chép lại từng cột. Mỗi chương nói rõ phần của mình đưa số nào vào bù trừ.

## Bảo — Thu: tiền vào

Hệ thống tính giá, giữ ví, bán vé, và không thu tiền hai lần. Phần chia nhận giá đã trả và tiền mặt đã thu từ đây.

Module: [00-module-thu.md](../specs/bao/00-module-thu.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Giá vé | [04-fare-product-catalog.md](../database/04-fare-product-catalog.md), [srs-04](../specs/bao/srs-04-gia.md) | Ga 1 → ga 2 tuyến 2A = 8.595đ. Ga 1 → ga 12 = 18.625đ. Buýt 1 km tiền mặt = 4.000đ |
| Ví và thẻ | [05-account-wallet.md](../database/05-account-wallet.md), [srs-05](../specs/bao/srs-05-vi.md) | Một tài khoản chỉ một thẻ đang dùng. Sổ cái không sửa dòng cũ |
| Bán vé và đăng ký thẻ cứng | [06-ticket-sales.md](../database/06-ticket-sales.md), [srs-06](../specs/bao/srs-06-ban-ve.md) | Mua vé tháng ưu tiên đúng 250.000đ. Có hồ sơ xin thẻ cứng |
| Khóa chống gửi trùng | `tblIdempotencyKey` trong [11-system-audit.md](../database/11-system-audit.md) | Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần |
| Gợi ý vé | [10-ai.md](../database/10-ai.md), [srs-10a](../specs/bao/srs-10a-goi-y-ve.md) | Gợi ý dựa trên các chuyến đã đi. Máy không ghi số tiền |
| Docker Compose cho demo | [02-cong-nghe-va-demo.md](../specs/architecture/02-cong-nghe-va-demo.md) | Một máy chạy được Postgres, API, web |

Không code trong phần này: ma trận ga, mô phỏng đổi giá, ca bán riêng, lịch sử gắn thẻ.

## Tuấn Anh — Đo: ai đi, đi đâu, bao xa

Hệ thống biết tuyến, điểm dừng, khách thuộc đối tượng nào. Khách quẹt lên thì giữ cước, quẹt xuống thì hoàn phần thừa. Mỗi chuyến cho ra số lần lên và cự ly mà DTi dùng.

Module: [00-module-do.md](../specs/tuan-anh/00-module-do.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Tuyến, điểm dừng, thiết bị | [02-organization-network.md](../database/02-organization-network.md), [srs-02](../specs/tuan-anh/srs-02-mang-luoi.md) | Có 1 tuyến buýt, 1 tuyến metro, 8–12 điểm dừng, điểm nào trong Vành đai 1 thì ghi được |
| Hành khách và ưu đãi | [03-passenger-identity-entitlement.md](../database/03-passenger-identity-entitlement.md), [srs-03](../specs/tuan-anh/srs-03-hanh-khach.md) | Một khách có một hồ sơ. Người từ 60 tuổi và hộ nghèo được đánh dấu đúng đối tượng |
| Quẹt và chuyến đi | [07-afc-events-rides.md](../database/07-afc-events-rides.md), [srs-07](../specs/tuan-anh/srs-07-chuyen-di.md) | Buýt 6 km: giữ cước đến cuối tuyến, xuống xe thì trả phần thừa. Quên xuống thì không trả |
| Một cảnh báo gian lận | [10-ai.md](../database/10-ai.md), [srs-10b](../specs/tuan-anh/srs-10b-canh-bao-gian-lan.md) | Hai lần quẹt không thể đi kịp thì có cảnh báo. Máy không ghi số tiền |

Không code trong phần này: xe, ca chạy, người giám hộ, sự kiện thô, danh sách chặn, khóa ngày.

## Kiên — Chia & Duyệt: tiền ra

Nhân viên đăng nhập đúng vai trò. Cuối kỳ, tiền vé được chia cho từng tuyến, gom thành sao kê từng tổ chức, và qua hai cấp duyệt.

Module: [00-module-chia.md](../specs/kien/00-module-chia.md).

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Đăng nhập và phân quyền | [01-iam-rbac.md](../database/01-iam-rbac.md), [srs-01](../specs/kien/srs-01-dang-nhap.md) | Nhân viên đăng nhập bằng mật khẩu và OTP, đúng vai trò mới vào được chức năng của vai trò đó. Admin tổ chức tạo nhân viên và gán vai trò. Hành khách đăng ký bằng email. Kế toán nhà vận hành chỉ thấy tổ chức mình |
| Chia doanh thu | [08-revenue-clearing.md](../database/08-revenue-clearing.md), [srs-08](../specs/kien/srs-08-bu-tru.md) | Vé 300.000đ chia thành 216.585 + 83.415. Tổng dòng bằng giá vé |
| Kỳ, sao kê và duyệt | [08-revenue-clearing.md](../database/08-revenue-clearing.md), [srs-08](../specs/kien/srs-08-bu-tru.md) | Hai cấp duyệt. Người lập không tự duyệt. Duyệt rồi không sửa số |

Không code trong phần này: MFA riêng cho từng thao tác nhạy cảm, refresh token, vé miễn phí tháng, quỹ vé không đi, khấu trừ, chuyển khoản kho bạc.

## Khối lượng

Điểm là ước lượng tương đối của nhóm, gộp số bảng, số yêu cầu, độ khó và màn hình. Không phải ngày công.

| | Bảo | Tuấn Anh | Kiên |
|---|---:|---:|---:|
| Bảng P0 | 14 | 13 | 15 |
| Điểm, bản cũ | ~17 | ~14 | ~30 |
| Điểm, bản mới | ~26 | ~25 | ~26 |

## Lịch

Ba người làm song song từ tuần đầu. Bên dùng một giao diện viết bản giả trả đúng số đã chốt, không chờ bên kia xong.

| Tuần | Bảo | Tuấn Anh | Kiên |
|---|---|---|---|
| 09–15/10 | Migration, seed ba vé, hàm giá | Migration, seed tuyến và điểm, ghép chuyến | Migration, đăng nhập, hàm chia DTi |
| 16–22/10 | Ví, sổ cái, đơn vé, khóa chống gửi trùng | Hành khách, API quẹt với ví giả | `AuthZ`, máy trạng thái kỳ, API duyệt |
| 23–29/10 | QR 30 giây, kích hoạt vé, `SalesQuery` | Nối ví thật, Vành đai 1, `RideQuery` | Kỳ đọc chuyến và tiền mặt, sao kê |
| 30/10–06/11 | Màn hình mua vé, gợi ý vé | Màn hình cổng, cảnh báo gian lận | Màn hình chốt kỳ, sao kê, duyệt |
| 07–13/11 | Chạy hết đường demo cùng nhóm, viết chương | ← | ← |
| 14–20/11 | Chạy lại ba bài kiểm tra, slide. Chỉ sửa lỗi chặn demo | ← | ← |

## Ba bài cả nhóm phải thấy trước khi nộp

Mỗi bài có một người giữ. Kiên nối ba bài vào kịch bản chạy hết đường demo.

| Bài | Kết quả đúng | Người giữ |
|---|---|---|
| Metro, ga 1 → ga 2 tuyến 2A | 8.595đ. Ga 1 → ga 12 = 18.625đ | Bảo |
| Buýt điện tử 6 km | Lên xe giữ cước đến cuối tuyến. Xuống xe trả phần thừa. Quên xuống thì không trả | Tuấn Anh |
| Vé 300.000đ | 216.585 + 83.415 = 300.000 | Kiên |

## Câu hỏi mở do phân công mới làm lộ ra

Ghi ở [README database](../database/README.md) §8. Ô trả lời để trống đến khi nhóm chốt.

| Mã | Câu hỏi | Ảnh hưởng | Trả lời |
|---|---|---|---|
| Q11 | Demo có vé lượt tại quầy và trả theo lượt bằng ví khi đi buýt không | Khối lượng của Bảo và Tuấn Anh. Dòng `SINGLE_RIDE`, `CASH_OFFSET` ở sao kê của Kiên | |
| Q12 | Seed có mấy tổ chức | Sao kê theo tổ chức và hai cấp duyệt | |
| Q13 | Hai bước duyệt viết cứng hay thêm `tblApprovalPolicy` | Danh sách P0 | |

## Cả nhóm không code

Khiếu nại, thông báo, báo cáo ([09](../database/09-dispute-notification-report.md)), và phần audit còn lại ([11](../database/11-system-audit.md)), viết một đoạn ở kết luận: đã thiết kế, chưa làm.

## Cách viết cho dễ đọc

- Một câu nói một ý.
- Lần đầu dùng một từ chuyên môn thì giải thích ngay trong câu đó.
- Số tiền và số ga chỉ lấy từ tài liệu đã có. Thiếu thì ghi vào bảng câu hỏi, không tự điền.
- Không chép lại danh sách cột. Ghi tên bảng và dẫn link.
