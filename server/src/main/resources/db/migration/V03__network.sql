-- P0 network. Source: docs/database/02-organization-network.md §4.1, §4.4, §4.6, §4.7, §4.8, §4.11.
-- ModeId and VehicleId stay as columns. tblTransportMode and tblVehicle are not P0, so they have no foreign key.

create table tblOrganization (
    OrganizationId integer generated always as identity primary key,
    OrganizationCode varchar(30) not null,
    OrganizationName varchar(200) not null,
    OrganizationType varchar(25) not null,
    ParentOrganizationId integer references tblOrganization (OrganizationId),
    TaxCode varchar(20),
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
    RouteKind varchar(15) not null,
    IsSubsidized boolean not null,
    OpenedDate date not null,
    ClosedDate date,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblRoute_Kind check (RouteKind in ('BUS_CITY', 'BUS_BRT', 'METRO_LINE')),
    constraint CK_tblRoute_Status check (Status in ('ACTIVE', 'SUSPENDED', 'CLOSED')),
    constraint UX_tblRoute_Code unique (RouteCode)
);

create table tblRouteVariant (
    RouteVariantId integer generated always as identity primary key,
    RouteId integer not null references tblRoute (RouteId),
    DirectionCode varchar(4) not null,
    VariantName varchar(150),
    Version smallint not null,
    TotalDistanceM integer not null,
    ValidFrom date not null,
    ValidTo date,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblRouteVariant_Direction check (DirectionCode in ('OUT', 'IN', 'LOOP')),
    constraint UX_tblRouteVariant_Version unique (RouteId, DirectionCode, Version),
    constraint EX_tblRouteVariant_Validity exclude using gist (
        RouteId with =,
        DirectionCode with =,
        daterange(ValidFrom, ValidTo, '[)') with &&
    )
);

create index IX_tblRouteVariant_Route on tblRouteVariant (RouteId);

create table tblStop (
    StopId integer generated always as identity primary key,
    StopCode varchar(30) not null,
    StopName varchar(200) not null,
    StopKind varchar(15) not null,
    ParentStopId integer references tblStop (StopId),
    Latitude numeric(9, 6) not null,
    Longitude numeric(9, 6) not null,
    ZoneCode varchar(12) not null,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblStop_Kind check (StopKind in ('BUS_STOP', 'BRT_STATION', 'METRO_STATION', 'PLATFORM')),
    constraint CK_tblStop_Zone check (ZoneCode in ('RING1', 'OUTSIDE')),
    constraint UX_tblStop_Code unique (StopCode)
);

create table tblRouteVariantStop (
    RouteVariantId integer not null references tblRouteVariant (RouteVariantId),
    SeqNo smallint not null,
    StopId integer not null references tblStop (StopId),
    CumulativeDistanceM integer not null,
    IsTerminal boolean not null,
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
    VehicleId integer,
    FirmwareVersion varchar(20),
    ClockOffsetSeconds integer not null,
    LastHeartbeatAt timestamptz,
    Status varchar(12) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblAfcDevice_Type check (DeviceType in ('GATE', 'VALIDATOR', 'TVM', 'HANDHELD_POS', 'BUS_VALIDATOR')),
    constraint CK_tblAfcDevice_Status check (Status in ('ACTIVE', 'FAULTY', 'RETIRED')),
    constraint CK_tblAfcDevice_Place check (num_nonnulls(StopId, VehicleId) <= 1),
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
