| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblUserAccount | tblPassenger | UserAccountId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassenger | tblPassengerIdentity | PassengerId | 1 - 0..* |
| tblUserAccount | tblPassengerIdentity | VerifiedBy | 1 - 0..*, khóa ngoại có thể trống |
| tblPassenger | tblPassengerEntitlement | PassengerId | 1 - 0..* |
| tblEntitlementType | tblPassengerEntitlement | EntitlementTypeId | 1 - 0..* |
| tblPassengerEntitlement | tblEntitlementEvidence | PassengerEntitlementId | 1 - 0..* |
