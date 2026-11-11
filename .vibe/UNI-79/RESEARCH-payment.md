# Báo cáo nghiên cứu: luồng nạp ví và cổng thanh toán (UNI-79, Q10/Q11)

Ngày 10/11/2026. Chỉ là nghiên cứu và đề xuất, chưa sửa code. Người đọc chốt ở mục 7 rồi mới `approve 1`.

## 0. Phạm vi và giới hạn của báo cáo (đọc trước)

- Tôi **không có "24 tài liệu"** mà ô Q11 nhắc, nên không phân công theo danh sách đó. Báo cáo dựa trên: tài liệu trong repo, tài liệu chính thức VNPay Sandbox, vài bài tổng hợp pháp lý, và vài tài liệu mô tả luồng nạp ví của bên khác.
- Pháp lý: **chỉ đọc được nguồn thứ cấp** (báo, trang tư vấn luật). Chưa đọc văn bản gốc. Có Thông tư 22/2026/TT-NHNN (19/05/2026) sửa Thông tư 40/2024 mà tôi **chưa đọc nội dung**. Mọi con số pháp lý dưới đây cần đối chiếu văn bản hợp nhất trước khi đưa vào luận văn.
- **Chưa nghiên cứu**: chuẩn quốc tế về vé (EMV open loop, ISO 20022…), hệ thống nước ngoài như Oyster/Suica. Lý do: không bắt buộc ở Việt Nam, dự án đã khoá EMV là "designed, not built" (`CLAUDE.md`). Chỉ có một nguồn nước ngoài (Presto) về luồng nạp ví.
- Mỗi kết luận ghi rõ là **sự kiện có nguồn**, **suy luận của tôi**, hay **chưa biết**.

## 1. Pháp lý Việt Nam: bắt buộc hay thông lệ

| Nội dung | Mức | Nguồn | Ghi chú |
|---|---|---|---|
| Ví điện tử là dịch vụ trung gian thanh toán; cung ứng cần giấy phép, vốn điều lệ tối thiểu 50 tỷ đồng (Nghị định 52/2024/NĐ-CP, hiệu lực 01/07/2024) | Bắt buộc (sự kiện, nguồn thứ cấp) | [Vietnam Briefing](https://www.vietnam-briefing.com/news/vietnam-defines-e-money-for-the-first-time-excludes-virtual-currencies-from-its-scope.html), [Deloitte](https://www2.deloitte.com/content/dam/Deloitte/vn/Documents/tax/vn-tax-alert-decree-52-non-cash-payment-vi.pdf) | Không biết ví UniPass (giữ số dư cộng trừ cước) có thuộc diện "ví điện tử" hay không. Đây là câu hỏi pháp lý, không phải kỹ thuật (D2) |
| Hạn mức ví cá nhân: tối đa 100 triệu đồng/tháng cho chuyển tiền và thanh toán (Thông tư 40/2024/TT-NHNN, Điều 25); Thông tư 41/2025 (hiệu lực 05/11/2025) giữ 100 triệu tổng, nâng một số giao dịch thanh toán (ví dụ thanh toán công) lên 300 triệu | Bắt buộc với tổ chức được cấp phép (nguồn thứ cấp) | [Luật Việt Nam](https://luatvietnam.vn/linh-vuc-khac/tong-hop-diem-moi-thong-tu-41-2025-tt-nhnn-ve-vi-dien-tu-883-106022-article.html), [LSVN](https://lsvn.vn/cam-rut-nap-tien-mat-va-cap-tin-dung-qua-vi-dien-tu-tu-05-11-a165665.html) | Repo hiện chỉ có giới hạn mỗi lần nạp 10.000–20.000.000 (UNI-75 Q10), **không có trần tháng** |
| Cấm nạp/rút tiền mặt vào ví điện tử (Thông tư 41/2025) | Bắt buộc (nguồn thứ cấp) | cùng nguồn trên | Nạp ví của UniPass đi qua cổng/ngân hàng, không nhận tiền mặt: phù hợp |
| Xác minh sinh trắc học khi mở ví, áp dụng từ 01/01/2026 | **Chưa xác nhận** (chỉ thấy tiêu đề bài) | [LSVN](https://lsvn.vn/tu-01-01-2026-phai-xac-minh-thong-tin-sinh-trac-hoc-khi-mo-vi-dien-tu-a165744.html) | Không đưa vào thiết kế khi chưa đọc nội dung |
| Bảo vệ dữ liệu cá nhân (NĐ 13/2023) | Bắt buộc | đã có trong `docs/database/03-passenger-identity-entitlement.md:207` | Không lưu số thẻ/mật khẩu ngân hàng: dùng chuyển hướng sang cổng (mục 2) |
| Vé liên thông Hà Nội từ 01/09/2026: định danh bằng CCCD/VNeID (người nước ngoài tại quầy), thẻ ảo gắn tài khoản định danh; vé tháng liên thông 250.000 (ưu tiên) / 500.000 (phổ thông) | Bối cảnh nghiệp vụ | [VietnamPlus](https://www.vietnamplus.vn/ha-noi-dung-ve-dien-tu-lien-thong-de-di-xe-buyt-va-metro-tu-ngay-19-post1133170.vnp), [Dân Trí/ĐBND](https://daibieunhandan.vn/ha-noi-khai-truong-he-thong-ve-dien-tu-lien-thong-cho-giao-thong-cong-cong-10421546.html) | Các nguồn **không nói** có nạp ví hay hạn mức nạp. Chưa biết quy định cụ thể |

Kết luận mục 1: không có yêu cầu pháp lý nào tìm được ép UniPass dùng cổng cụ thể nào. Điều bắt buộc cần cân nhắc: trần tháng 100 triệu và việc UniPass có phải tổ chức cung ứng ví hay không (D2, D3).

## 2. Cổng thanh toán VNPay Sandbox (sự kiện từ tài liệu chính thức)

Nguồn: [Thanh toán PAY](https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html), [Truy vấn & hoàn tiền](https://sandbox.vnpayment.vn/apis/docs/truy-van-hoan-tien/querydr&refund.html).

1. Đăng ký nhận `vnp_TmnCode` + `vnp_HashSecret` (người dùng tự đăng ký; secret vào `.env`, tôi không đọc/dán).
2. Tạo URL `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html` kèm tham số, `vnp_Amount` = VND × 100, `vnp_TxnRef` duy nhất trong ngày, ký HMAC-SHA512 trên tham số đã sắp xếp.
3. Khách thanh toán trên trang của VNPay. Số thẻ không đi qua UniPass.
4. **Return URL**: trình duyệt quay về; tài liệu nói URL này **không được cập nhật đơn**.
5. **IPN**: VNPay gọi máy chủ; phải là URL SSL công khai; kiểm tra chữ ký, đơn tồn tại, số tiền khớp, đơn còn chờ; trả `RspCode` (`00`/`02` kết thúc; `01`, `04`, `97`, `99` hoặc timeout thì gọi lại tối đa 10 lần, cách 5 phút).
6. **QueryDr** (POST JSON `…/merchant_webapi/api/transaction`, `vnp_Command=querydr`): hỏi trạng thái theo `vnp_TxnRef` + ngày giao dịch; `vnp_ResponseCode` cho biết lệnh hỏi thành công, `vnp_TransactionStatus` (`00` thành công, `01` chưa hoàn tất, `02` lỗi, `04` bị đảo, `05`–`06`/`09` hoàn tiền, `07` nghi gian lận).
7. Refund (`02` toàn phần/`03` một phần) có sẵn nhưng **ngoài phạm vi task** (hoàn tiền nạp về cổng chưa có quy tắc).
8. Số thẻ thử, OTP thử: trang hướng dẫn tôi cố đọc trả 404, **chưa có**. Người dùng lấy từ email đăng ký.

## 3. Bảo mật thanh toán

- **PCI DSS (SAQ A)**: mô hình chuyển hướng/trang do nhà cung cấp lưu trữ giữ dữ liệu thẻ khỏi hệ thống của mình, nhưng trang chuyển hướng **vẫn nằm trong phạm vi** (kiểm soát script, quét định kỳ). Nguồn: [PCI SAQ A](https://www.paytia.com/resources/blog/saq-a-eligibility-checklist). UniPass chuyển hướng sang VNPay nên không chạm dữ liệu thẻ.
- Ký và kiểm tra HMAC mọi callback; kiểm tra số tiền và trạng thái đơn; xử lý lặp (idempotent); không tin Return URL, không ghi bí mật vào log. (Phần OWASP về webhook: tìm nhưng **không có nguồn**, đây là thông lệ chung, không viện dẫn như tiêu chuẩn.)
- Bí mật (`vnp_HashSecret`) chỉ nằm trong biến môi trường; `.env` không đưa vào hội thoại.

## 4. Hệ thống tham khảo (thông lệ, nguồn ngoài ngành vé)

- Thiết kế ví của một nền tảng: lệnh nạp đi `pending → waiting_payment → processing → completed/failed/cancelled`, **chỉ cộng số dư khi cổng xác nhận hoàn tất bằng callback có chữ ký** ([Moria](https://moria-documentation.pages.dev/product/03-topup/)).
- Presto (vé giao thông Canada): khởi tạo nạp → khách duyệt → xác nhận mới ghi có; có API trạng thái để đối soát ([Presto](https://integration.presto.app/docs/fi-integration-api/Wallet%20Topup/wallet-confirm)).
- Webhook có thể đến sau, **truy vấn trạng thái là nguồn quyết định để đối soát** ([Fintoc](https://docs.fintoc.com/docs/payments/fintoc-collect-payments/dealing-with-payment-exceptions)).
- Đây là thông lệ ngành, **không phải quy định bắt buộc ở Việt Nam**.

## 5. Luồng đề xuất

**Trạng thái đơn nạp** (dùng cột có sẵn của `tblPayment`: `Method=PAYMENT_GATEWAY`, `Purpose=TOPUP`, `Status`, `ProviderCode='VNPAY'`, `ProviderTxnId`):

`PENDING` → `SUCCEEDED` (cộng ví + ghi sổ cái, một giao dịch) | `FAILED` (cổng báo lỗi, hoặc quá 15 phút) | `CANCELLED` (khách huỷ trên cổng, mã 24).

**Luồng:**
1. Hành khách nhập số tiền (10.000–20.000.000, bội số 1.000) và PIN (giữ UNI-75). Backend kiểm tra sở hữu, ví `ACTIVE`, PIN.
2. Backend tạo `tblPayment` `PENDING` (idempotency key như hiện nay), dựng URL VNPay đã ký, trả về cho frontend; frontend chuyển hướng. **Không cộng ví ở bước này.**
3. Khách thanh toán trên VNPay.
4. Xác nhận kết quả, hai đường **cùng dùng một hàm** `confirm(paymentId)`:
   - **IPN** (cần URL công khai): kiểm tra chữ ký, số tiền, trạng thái chờ rồi `confirm`.
   - **QueryDr** từ máy chủ (không cần URL công khai): khi khách quay về Return URL, hoặc khi mở màn lịch sử, backend gọi QueryDr cho đơn `PENDING`; chỉ khi `ResponseCode=00` và `TransactionStatus=00` và số tiền khớp mới `confirm`.
5. `confirm` idempotent: đơn đã `SUCCEEDED` thì không cộng lần hai; số tiền cổng báo khác số tiền đơn thì từ chối và ghi `tblSystemLog`.
6. Quá 15 phút chưa thành công → `FAILED`, tiền không cộng (Q12). Hạn tính từ `CreatedAt`, **suy luận**: chưa thấy cột `ExpiresAt`, chưa cần thêm cột.
7. Biên lai mail giữ nguyên, nhãn "SANDBOX / TIỀN GIẢ LẬP" trên màn nạp và biên lai (Q13).

**Vòng đời vé** không đổi: ví đã có tiền thì mua vé/trừ cước như hiện nay; nạp chỉ làm tăng số dư.

**Hợp đồng API** (đề xuất, tên cuối cùng theo quy ước `API_BASE_PATH` và `unipass-api-docs`):

| Endpoint | Việc | Ghi chú |
|---|---|---|
| `POST /wallets/{id}/topups` | tạo đơn, trả `paymentId` + `paymentUrl` | `Idempotency-Key`, body `amountVnd`, `pin` |
| `GET /payments/vnpay/return` | nhận Return URL, chỉ hiển thị, có thể kích QueryDr | không tin tham số trên URL |
| `GET /payments/vnpay/ipn` | IPN của VNPay, trả `RspCode` | công khai, không cần phiên đăng nhập, bảo vệ bằng chữ ký |
| `GET /wallets/{id}/topups/{paymentId}` | trạng thái đơn của chính chủ | frontend hỏi lại sau khi quay về |

Hai endpoint `return`/`ipn` đòi hỏi mở ngoại lệ trong cấu hình bảo mật cho đường dẫn đó (đây là điểm cần review).

## 6. Rủi ro

- IPN sandbox cần URL công khai: máy cục bộ không nhận được. Giải pháp QueryDr nói trên là **suy luận của tôi từ tài liệu**; VNPay không viết rõ rằng QueryDr thay thế IPN. Cần thử với credential thật khi làm.
- Nạp bằng sandbox cộng số dư thật trong DB demo: cần nhãn rõ để không nhầm tiền thật.
- Phiên cookie + chuyển hướng ra ngoài rồi quay về: `SameSite` có thể làm mất phiên khi VNPay redirect về (cần kiểm khi làm; chưa kiểm).
- Số tiền × 100 tránh float: dùng `long`, không chia.

## 7. Cần anh/chị chốt

| # | Quyết định | Lựa chọn | Đề xuất |
|---|---|---|---|
| D1 | Cách xác nhận khi chạy cục bộ | (a) QueryDr từ máy chủ, thêm IPN khi đã deploy; (b) mở đường hầm công khai để nhận IPN (công cụ mới, cần duyệt); (c) deploy Render trước rồi mới làm phần ví | (a) |
| D2 | Địa vị pháp lý của ví UniPass | Ghi rõ trong luận văn đây là mô phỏng/đồ án, hay hỏi giáo viên/đơn vị có thẩm quyền | Ghi rõ là mô phỏng; không tuyên bố tuân thủ giấy phép |
| D3 | Trần tháng khi nạp | Thêm trần 100 triệu/tháng/khách (Thông tư 40/2024, nguồn thứ cấp) hay giữ như UNI-75 (chỉ giới hạn mỗi lần) | Giữ như hiện tại, ghi chú trong tài liệu; làm thêm khi có văn bản gốc |
| D4 | PIN | Giữ bắt PIN trước khi chuyển sang cổng (UNI-75) | Giữ |
| D5 | Hoàn tiền nạp về cổng | Ngoài phạm vi task | Ngoài phạm vi |
| D6 | Credential | Anh/chị tự đăng ký VNPay Sandbox, đặt `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` vào `.env`; tôi chỉ dùng tên biến | Đồng ý |
| D7 | Ngoài ra Q9 | Hướng dẫn deploy Render + Oracle VM chỉ là tài liệu, không deploy | Giữ |

Sau khi chốt D1–D7, nếu đồng ý thì sửa Answer Q10/Q11 trong `SPECS.md` rồi gửi `approve 1`.
