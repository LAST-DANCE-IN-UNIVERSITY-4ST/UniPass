# Phân công báo cáo UniPass

Ba người, ba phần. Cả nhóm nộp **một** báo cáo. Hạn **20/11/2026**. Chỉ code khoảng 38 bảng ở [phạm vi P0](../database/00-danh-gia-va-pham-vi.md).

Mỗi người viết và code phần của mình. Tuấn Anh giữ hai trang chung: mở đầu và kết luận. Bảo và Kiên đọc hai trang đó và sửa câu thuộc phần mình.

## Báo cáo gồm những file nào

| File | Nội dung | Người viết |
|---|---|---|
| `00-phan-cong.md` | File này | Cả nhóm |
| `01-mo-dau.md` | Bài toán, mục tiêu, phạm vi đến 20/11 | Tuấn Anh chấp bút |
| `02-tuan-anh.md` | Người dùng, tuyến, hành khách | Tuấn Anh |
| `03-bao.md` | Giá, ví, bán vé | Bảo |
| `04-kien.md` | Quẹt thẻ, chia doanh thu, gợi ý | Kiên |
| `05-kiem-thu.md` | Cách kiểm tra | Mỗi người thêm hàng của mình |
| `06-ket-luan.md` | Demo làm được gì, phần để trên giấy | Tuấn Anh chấp bút |

Chi tiết bảng vẫn nằm ở `docs/database/`. Trang báo cáo chỉ kể phần đó dùng để làm gì, không chép lại từng cột.

## Tuấn Anh — Người đi được xe

Khách và nhân viên đăng nhập được. Hệ thống biết tuyến, điểm dừng, và khách thuộc đối tượng nào.

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Đăng nhập và phân quyền | [01-iam-rbac.md](../database/01-iam-rbac.md) | Nhân viên đăng nhập, đúng vai trò mới vào được chức năng của vai trò đó |
| Tuyến, điểm dừng, thiết bị | [02-organization-network.md](../database/02-organization-network.md) | Có 1 tuyến buýt, 1 tuyến metro, 8–12 điểm dừng, điểm nào trong Vành đai 1 thì ghi được |
| Hành khách và ưu đãi | [03-passenger-identity-entitlement.md](../database/03-passenger-identity-entitlement.md) | Một khách có một hồ sơ; người từ 60 tuổi và hộ nghèo được đánh dấu đúng đối tượng |

Tuần làm chính: **09–15/10** (bảng và dữ liệu tuyến). Trang mở đầu và kết luận viết dần, chốt ở **14–20/11**.

Không code trong phần này: đăng nhập nhiều bước, xe, ca chạy, người giám hộ.

## Bảo — Tiền và vé

Hệ thống tính giá, giữ ví, và bán được vé tháng hoặc vé lượt.

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Giá vé | [04-fare-product-catalog.md](../database/04-fare-product-catalog.md) | Vé lượt buýt 1 km tiền mặt = 4.000đ. Ga 1 → ga 2 tuyến 2A = 8.595đ |
| Ví và thẻ | [05-account-wallet.md](../database/05-account-wallet.md) | Một tài khoản chỉ một thẻ đang dùng |
| Bán vé và đăng ký thẻ cứng | [06-ticket-sales.md](../database/06-ticket-sales.md) | Mua vé tháng ưu tiên đúng 50%. Có hồ sơ xin thẻ cứng |
| Khóa trùng lệnh | `tblIdempotencyKey` trong [11-system-audit.md](../database/11-system-audit.md) | Gửi lại cùng một lệnh thanh toán không trừ tiền hai lần |

Tuần làm chính: **16–22/10**.

Không code trong phần này: ma trận ga, mô phỏng đổi giá, ca bán riêng, lịch sử gắn thẻ.

## Kiên — Chuyến đi và chia tiền

Khách quẹt lên thì hệ thống giữ cước. Khách quẹt xuống thì trả phần thừa. Cuối kỳ, tiền vé được chia cho từng đơn vị và có người duyệt.

| Việc | Tài liệu | Xong khi |
|---|---|---|
| Quẹt và chuyến đi | [07-afc-events-rides.md](../database/07-afc-events-rides.md) | Buýt 6 km: giữ cước đến cuối tuyến, xuống xe thì trả phần thừa. Quên xuống thì không trả |
| Chia doanh thu và duyệt | [08-revenue-clearing.md](../database/08-revenue-clearing.md) | Vé 300.000đ chia thành 216.585 + 83.415. Người lập không tự duyệt |
| Gợi ý vé và một cảnh báo gian lận | [10-ai.md](../database/10-ai.md) | Gợi ý dựa trên các chuyến đã đi. Hai lần quẹt không thể đi kịp thì có cảnh báo. Máy không được ghi số tiền |

Tuần làm chính: **23/10–13/11**. Tuần **14–20/11** chạy lại ba bài kiểm tra ở dưới.

Không code trong phần này: sự kiện thô, danh sách đen, chốt ngày, vé miễn phí tháng, chuyển khoản kho bạc, dự báo.

## Ba bài cả nhóm phải thấy trước khi nộp

Kiên giữ ba bài này. Bảo cung cấp giá và ví để bài chạy được.

| Bài | Kết quả đúng |
|---|---|
| Metro, ga 1 → ga 2 tuyến 2A | 8.595đ. Ga 1 → ga 12 = 18.625đ |
| Buýt điện tử 6 km | Lên xe giữ cước đến cuối tuyến. Xuống xe trả phần thừa. Quên xuống thì không trả |
| Vé 300.000đ | 216.585 + 83.415 = 300.000 |

## Cả nhóm không code

Khiếu nại, thông báo, báo cáo ([09](../database/09-dispute-notification-report.md)), và phần audit còn lại ([11](../database/11-system-audit.md)), viết một đoạn ở kết luận: đã thiết kế, chưa làm.

## Cách viết cho dễ đọc

- Một câu nói một ý.
- Lần đầu dùng một từ chuyên môn thì giải thích ngay trong câu đó.
- Số tiền và số ga chỉ lấy từ tài liệu đã có. Thiếu thì ghi vào bảng câu hỏi, không tự điền.
- Không chép lại danh sách cột. Ghi tên bảng và dẫn link.
