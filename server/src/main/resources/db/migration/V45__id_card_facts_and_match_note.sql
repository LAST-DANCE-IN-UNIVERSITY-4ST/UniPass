-- UNI-90: what the server read from the citizen ID is kept, so a free or reduced fare proof can be checked against it, and the
-- result of that check is kept with the application for the staff who approve it. Only adds columns.
-- Sources: .vibe/UNI-90/SPECS.md Q27; docs/database/03-passenger-identity-entitlement.md §4.2, §4.5.
alter table tblPassengerIdentity add column IdFullName varchar(150);
alter table tblPassengerIdentity add column IdDateOfBirth date;
alter table tblPassengerIdentity add column IdPlaceOfOrigin varchar(200);

-- Lines such as "Họ tên: khớp", "Ngày sinh: khớp", "Quê quán / địa chỉ: cần kiểm tra". Null when the proof was not compared.
alter table tblPassengerEntitlement add column MatchNote varchar(400);
