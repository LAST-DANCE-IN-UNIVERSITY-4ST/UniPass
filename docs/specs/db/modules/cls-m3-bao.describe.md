## cls-m3-bao (class): Lop thuc the module Xác minh và giám sát của Bảo
- aggregation: UserAccount (0..1) -> Passenger (0..1)
- association: PassengerIdentity (0..*) -> Passenger (1)
- association: PassengerIdentity (0..*) -> UserAccount (0..1)
- composition: Passenger (1) -> PassengerEntitlement (0..*)
- association: PassengerEntitlement (0..*) -> EntitlementType (1)
- association: PassengerEntitlement (0..*) -> Staff (0..1)
- association: EntitlementEvidence (0..*) -> PassengerEntitlement (1)
- association: FraudAlert (0..*) -> FareMedium (0..1)
- association: FraudAlert (0..*) -> TransitAccount (0..1)
- association: FraudAlert (0..*) -> UserAccount (0..1)

