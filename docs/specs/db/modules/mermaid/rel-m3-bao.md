| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblUserAccount | tblPassenger | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassenger | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPassenger | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassenger | tblPassengerIdentity | PassengerId | 1 - 0..* | có |
| tblUserAccount | tblPassengerIdentity | VerifiedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerIdentity | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPassengerIdentity | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblEntitlementType | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblEntitlementType | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassenger | tblPassengerEntitlement | PassengerId | 1 - 0..* | có |
| tblEntitlementType | tblPassengerEntitlement | EntitlementTypeId | 1 - 0..* | có |
| tblStaff | tblPassengerEntitlement | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerEntitlement | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPassengerEntitlement | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblPassengerEntitlement | tblEntitlementEvidence | PassengerEntitlementId | 1 - 0..* | có |
| tblFareMedium | tblFraudAlert | FareMediumId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblTransitAccount | tblFraudAlert | TransitAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFraudAlert | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblFraudAlert | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblFraudAlert | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
