| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblTransitAccount | Tài khoản đi lại của hành khách, nơi gắn ví và các thẻ. | TransitAccountId | không có | 11 |
| tblAccountBalance | Số dư hiện tại của ví, tính bằng số nguyên đồng. | TransitAccountId | không có | 6 |
| tblWalletPin | Mã PIN 6 số của ví ở dạng đã băm, kèm số lần nhập sai và thời điểm khóa. | TransitAccountId | không có | 7 |
| tblFareMedium | Thẻ của hành khách: thẻ ảo có mã QR, thẻ chip hoặc thẻ vật lý. | FareMediumId | không có | 17 |
| tblPhysicalCardRequest | Yêu cầu cấp thẻ vật lý. | PhysicalCardRequestId | RequestNo | 23 |
| tblPayment | Khoản thanh toán: nạp ví, mua vé hoặc hoàn tiền. | PaymentId | không có | 23 |
| tblLedgerEntry | Sổ cái của ví: mỗi dòng là một lần cộng hoặc trừ, chỉ thêm, không sửa. | LedgerEntryId, BusinessDate | không có | 16 |
| tblIdempotencyKey | Khóa chống trùng, để gửi lại cùng một yêu cầu không ghi tiền hai lần. | IdempotencyKey | không có | 8 |
| tblPassenger | Hồ sơ hành khách, gắn với tối đa một tài khoản đăng nhập. | PassengerId | không có | 16 |
