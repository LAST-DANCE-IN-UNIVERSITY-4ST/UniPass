| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblUserAccount | tblPassenger | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassenger | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPassenger | UpdatedBy | 1 - 0..* | có |
| tblPassenger | tblPassengerIdentity | PassengerId | 1 - 0..* | có |
| tblUserAccount | tblPassengerIdentity | VerifiedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerIdentity | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPassengerIdentity | UpdatedBy | 1 - 0..* | có |
| tblUserAccount | tblEntitlementType | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblEntitlementType | UpdatedBy | 1 - 0..* | có |
| tblPassenger | tblPassengerEntitlement | PassengerId | 1 - 0..* | có |
| tblEntitlementType | tblPassengerEntitlement | EntitlementTypeId | 1 - 0..* | có |
| tblStaff | tblPassengerEntitlement | ReviewedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblPassengerEntitlement | CreatedBy | 1 - 0..* | có |
| tblUserAccount | tblPassengerEntitlement | UpdatedBy | 1 - 0..* | có |
| tblPassengerEntitlement | tblEntitlementEvidence | PassengerEntitlementId | 1 - 0..* | có |
