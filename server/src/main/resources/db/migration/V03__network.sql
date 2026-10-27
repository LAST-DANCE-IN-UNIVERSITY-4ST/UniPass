-- P0 network (slim 26/10/2026). Source: docs/database/02-organization-network.md §4.1, §4.4, §4.6, §4.7, §4.8, §4.11.
-- ModeId stays as a column. tblTransportMode is not P0 (no FK).
-- After pulling this change: reset the local Postgres database (drop + migrate) or flyway repair;
-- editing an already-applied V03 checksum will fail migrate on existing DBs.

create table tblOrganization (
    OrganizationId integer generated always as identity primary key,
    OrganizationCode varchar(30) not null,
    OrganizationName varchar(200) not null,
    OrganizationType varchar(25) not null,
    IsSettlementParty boolean not null,
    IsActive boolean not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblOrganization_Type check (OrganizationType in (
        'BUS_OPERATOR', 'METRO_OPERATOR', 'CLEARING_CENTER', 'REGULATOR', 'FINANCE_AUTHORITY', 'PAYMENT_PROVIDER'
    )),
    constraint UX_tblOrganization_Code unique (OrganizationCode)
);

create table tblRoute (
    RouteId integer generated always as identity primary key,
    RouteCode varchar(20) not null,
    RouteName varchar(200) not null,
    ModeId smallint not null,
    OrganizationId integer not null references tblOrganization (OrganizationId),
    IsSubsidized boolean not null,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblRoute_Status check (Status in ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    constraint UX_tblRoute_Code unique (RouteCode)
);

create index IX_tblRoute_Organization on tblRoute (OrganizationId);

create table tblRouteVariant (
    RouteVariantId integer generated always as identity primary key,
    RouteId integer not null references tblRoute (RouteId),
    DirectionCode varchar(4) not null,
    Version smallint not null,
    TotalDistanceM integer not null,
    ValidFrom date not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblRouteVariant_Direction check (DirectionCode in ('OUT', 'IN', 'LOOP')),
    constraint UX_tblRouteVariant_Version unique (RouteId, DirectionCode, Version)
);

create index IX_tblRouteVariant_Route on tblRouteVariant (RouteId);

create table tblStop (
    StopId integer generated always as identity primary key,
    StopCode varchar(30) not null,
    StopName varchar(200) not null,
    ZoneCode varchar(12) not null,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblStop_Zone check (ZoneCode in ('RING1', 'OUTSIDE')),
    constraint CK_tblStop_Status check (Status in ('ACTIVE', 'CLOSED')),
    constraint UX_tblStop_Code unique (StopCode)
);

create table tblRouteVariantStop (
    RouteVariantId integer not null references tblRouteVariant (RouteVariantId),
    SeqNo smallint not null,
    StopId integer not null references tblStop (StopId),
    CumulativeDistanceM integer not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    primary key (RouteVariantId, SeqNo),
    constraint CK_tblRouteVariantStop_Distance check (CumulativeDistanceM >= 0)
);

create index IX_tblRouteVariantStop_Stop on tblRouteVariantStop (StopId, RouteVariantId);

create table tblAfcDevice (
    DeviceId integer generated always as identity primary key,
    DeviceSerial varchar(50) not null,
    DeviceType varchar(15) not null,
    OrganizationId integer not null references tblOrganization (OrganizationId),
    StopId integer references tblStop (StopId),
    Status varchar(12) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblAfcDevice_Type check (DeviceType in ('GATE', 'VALIDATOR', 'BUS_VALIDATOR')),
    constraint CK_tblAfcDevice_Status check (Status in ('ACTIVE', 'FAULTY', 'RETIRED')),
    constraint UX_tblAfcDevice_Serial unique (DeviceSerial)
);

create index IX_tblAfcDevice_Organization on tblAfcDevice (OrganizationId);
create index IX_tblAfcDevice_Stop on tblAfcDevice (StopId);

-- Cumulative distance must not fall as SeqNo increases.
-- Source: docs/database/02-organization-network.md §4.8.
create function unipass_route_variant_stop_distance()
returns trigger
language plpgsql
as $$
declare
    previous_metres integer;
begin
    select CumulativeDistanceM
      into previous_metres
      from tblRouteVariantStop
     where RouteVariantId = new.RouteVariantId
       and SeqNo < new.SeqNo
     order by SeqNo desc
     limit 1;

    if previous_metres is not null and new.CumulativeDistanceM < previous_metres then
        raise exception 'cumulative distance must not decrease along the variant';
    end if;

    return new;
end;
$$;

create trigger TRG_tblRouteVariantStop_Distance
before insert or update on tblRouteVariantStop
for each row
execute function unipass_route_variant_stop_distance();
