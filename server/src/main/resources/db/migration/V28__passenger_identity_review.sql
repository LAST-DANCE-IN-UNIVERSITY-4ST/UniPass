-- Source: docs/database/03-passenger-identity-entitlement.md §4.2; UNI-103 Q1 a.
-- Counter-manual identity review: passenger uploads ID photo; staff approves → COUNTER_VERIFIED.

alter table tblPassengerIdentity
    add column PhotoStorageKey varchar(300),
    add column PhotoSha256 char(64),
    add column ReviewStatus varchar(10),
    add column RejectReason varchar(300);

alter table tblPassengerIdentity
    add constraint CK_tblPassengerIdentity_ReviewStatus
        check (ReviewStatus is null or ReviewStatus in ('PENDING', 'APPROVED', 'REJECTED'));

create index IX_tblPassengerIdentity_ReviewStatus
    on tblPassengerIdentity (ReviewStatus)
    where ReviewStatus is not null;
