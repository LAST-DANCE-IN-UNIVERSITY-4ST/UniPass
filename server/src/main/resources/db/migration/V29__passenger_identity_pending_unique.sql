-- Source: docs/database/03 §4.2; UNI-103 Q6 a; REVIEW F1.
-- At most one PENDING counter-review row per passenger (race-safe with service existsBy check).

create unique index UX_tblPassengerIdentity_Passenger_Pending
    on tblPassengerIdentity (PassengerId)
    where ReviewStatus = 'PENDING';
