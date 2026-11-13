-- Refused taps (UNI-89 R5 b). A tap the system refuses (invalid or expired QR, short balance, no open ride, ...) rolls its own
-- transaction back, so nothing of it reached tblTapEvent. This table keeps one row per refused tap so the staff dashboard can count
-- and explain refusals. It never touches the wallet or the ledger: a refusal charges nothing and refunds nothing.
-- No foreign keys: a refusal can name a device, route or stop that does not exist, and recording it must never fail (same reason
-- tblTapEvent keeps DeviceId without a key). Source: docs/database/07-afc-events-rides.md §4.2b.
create table tblTapAttempt (
    TapAttemptId bigint generated always as identity primary key,
    BusinessDate date not null,
    AttemptedAt timestamptz not null,
    DeviceId integer not null,
    DeviceSeq bigint not null,
    TapType varchar(10) not null,
    RouteId integer,
    StopId integer,
    FareMediumId uuid,
    TransitAccountId uuid,
    ResultCode varchar(40) not null,
    DenyReason varchar(200),
    CreatedAt timestamptz not null default now(),
    constraint CK_tblTapAttempt_Type check (TapType in ('IN', 'OUT'))
);

create index IX_tblTapAttempt_Date_Route on tblTapAttempt (BusinessDate, RouteId);
create index IX_tblTapAttempt_Attempted on tblTapAttempt (AttemptedAt desc);
