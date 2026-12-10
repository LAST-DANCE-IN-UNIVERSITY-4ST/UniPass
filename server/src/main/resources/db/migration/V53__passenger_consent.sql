-- UNI-97: tblPassengerConsent enters the P0 code scope. The table is the one already designed in
-- docs/database/03-passenger-identity-entitlement.md §4.7; no column is added, renamed or dropped (plus DeletedAt, like every table, V48).
-- It records one row each time a passenger ticks the privacy policy before sending a CCCD or an entitlement application.
-- Source: the human's decision of 04/12/2026 ("Đưa tblPassengerConsent vào P0"); NĐ 13/2023/NĐ-CP (docs/database/van-ban-can-cu.md, văn bản 19).

create table tblPassengerConsent (
    ConsentId bigint generated always as identity primary key,
    PassengerId uuid not null references tblPassenger (PassengerId),
    ConsentCode varchar(30) not null,
    ConsentVersion varchar(10) not null,
    GrantedAt timestamptz not null,
    WithdrawnAt timestamptz,
    DeletedAt timestamptz,
    constraint CK_tblPassengerConsent_Code check (ConsentCode in ('TERMS', 'PRIVACY', 'MARKETING', 'AI_PERSONALIZATION'))
);

create index IX_tblPassengerConsent_Passenger on tblPassengerConsent (PassengerId);
