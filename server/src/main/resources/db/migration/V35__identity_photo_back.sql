-- CCCD front + back photos for counter identity review.
-- Source: product request — passenger uploads two CCCD sides for staff review.

alter table tblPassengerIdentity
    add column PhotoBackStorageKey varchar(300),
    add column PhotoBackSha256 char(64);
