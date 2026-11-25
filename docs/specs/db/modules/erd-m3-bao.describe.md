## erd-m3-bao (erd): ERD module Xác minh và giám sát của Bảo
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblPassenger; mỗi bản ghi của tblPassenger thuộc một tblUserAccount
- Một bản ghi của tblPassenger có nhiều bản ghi của tblPassengerIdentity; mỗi bản ghi của tblPassengerIdentity thuộc một tblPassenger
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblPassengerIdentity; mỗi bản ghi của tblPassengerIdentity thuộc một tblUserAccount
- Một bản ghi của tblPassenger có nhiều bản ghi của tblPassengerEntitlement; mỗi bản ghi của tblPassengerEntitlement thuộc một tblPassenger
- Một bản ghi của tblEntitlementType có nhiều bản ghi của tblPassengerEntitlement; mỗi bản ghi của tblPassengerEntitlement thuộc một tblEntitlementType
- Một bản ghi của tblStaff có nhiều bản ghi của tblPassengerEntitlement; mỗi bản ghi của tblPassengerEntitlement thuộc một tblStaff
- Một bản ghi của tblPassengerEntitlement có nhiều bản ghi của tblEntitlementEvidence; mỗi bản ghi của tblEntitlementEvidence thuộc một tblPassengerEntitlement
- Một bản ghi của tblFareMedium có nhiều bản ghi của tblFraudAlert; mỗi bản ghi của tblFraudAlert thuộc một tblFareMedium
- Một bản ghi của tblTransitAccount có nhiều bản ghi của tblFraudAlert; mỗi bản ghi của tblFraudAlert thuộc một tblTransitAccount
- Một bản ghi của tblUserAccount có nhiều bản ghi của tblFraudAlert; mỗi bản ghi của tblFraudAlert thuộc một tblUserAccount

