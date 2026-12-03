| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblUserAccount | tblPassenger | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassenger | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassenger | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassenger | tblPassengerIdentity | PassengerId | 1 - 0..* | có |
| tblUserAccount | tblPassengerIdentity | VerifiedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassengerIdentity | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassengerIdentity | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblEntitlementType | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblEntitlementType | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassenger | tblPassengerEntitlement | PassengerId | 1 - 0..* | có |
| tblEntitlementType | tblPassengerEntitlement | EntitlementTypeId | 1 - 0..* | có |
| tblStaff | tblPassengerEntitlement | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassengerEntitlement | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPassengerEntitlement | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblPassengerEntitlement | tblEntitlementEvidence | PassengerEntitlementId | 1 - 0..* | có |
