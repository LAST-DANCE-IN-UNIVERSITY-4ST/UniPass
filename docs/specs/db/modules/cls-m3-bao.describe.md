## cls-m3-bao (class): Lop thuc the module Xác minh và giám sát của Bảo
- aggregation: UserAccount (0..1) -> Passenger (0..1)
- composition: Passenger (1) -> PassengerIdentity (0..*)
- composition: Passenger (1) -> PassengerEntitlement (0..*)
- composition: EntitlementType (1) -> PassengerEntitlement (0..*)
- composition: PassengerEntitlement (1) -> EntitlementEvidence (0..*)

