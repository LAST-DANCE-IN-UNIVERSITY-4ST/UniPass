| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblPassenger | tblTransitAccount | PassengerId | 1 - 0..*, khóa ngoại có thể trống |
| tblTransitAccount | tblAccountBalance | TransitAccountId | 1 - 0..* |
| tblTransitAccount | tblWalletPin | TransitAccountId | 1 - 0..* |
| tblTransitAccount | tblFareMedium | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassenger | tblPhysicalCardRequest | PassengerId | 1 - 0..*, khóa ngoại có thể trống |
| tblFareMedium | tblPhysicalCardRequest | FareMediumId | 1 - 0..*, khóa ngoại có thể trống |
| tblTransitAccount | tblPayment | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống |
| tblTransitAccount | tblLedgerEntry | TransitAccountId | 1 - 0..* |
| tblPayment | tblLedgerEntry | PaymentId | 1 - 0..*, khóa ngoại có thể trống |
