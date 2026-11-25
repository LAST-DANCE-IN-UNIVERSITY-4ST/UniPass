| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblPassenger | Hồ sơ hành khách, gắn với tối đa một tài khoản đăng nhập. | PassengerId | không có | 16 |
| tblPassengerIdentity | Hồ sơ căn cước công dân của hành khách và kết quả duyệt. | PassengerIdentityId | không có | 26 |
| tblEntitlementType | Danh mục đối tượng miễn, giảm giá vé. | EntitlementTypeId | EntitlementCode | 15 |
| tblPassengerEntitlement | Hồ sơ miễn, giảm giá vé của một hành khách: đối tượng, thời hạn hiệu lực, trạng thái duyệt. | PassengerEntitlementId | không có | 19 |
| tblEntitlementEvidence | Ảnh giấy tờ minh chứng của hồ sơ miễn giảm. | EvidenceId | không có | 8 |
| tblUserAccount | Tài khoản đăng nhập của mọi người dùng, gồm hành khách và nhân viên. | UserAccountId | LoginIdentifier | 15 |
