-- Published Hanoi Metro station timetables. Display and trip suggestion only.
-- Source: https://metrohanoi.vn/ snapshot on 2026-11-11. Not used by the fare formula.
-- Distances here are the site's published station spacing. They do not replace tblRouteVariantStop.

create table tblMetroLineSnapshot (
    MetroLineSnapshotId integer generated always as identity primary key,
    LineCode varchar(10) not null,
    LineName varchar(200) not null,
    OperatingHoursText varchar(40),
    Status varchar(20) not null,
    SourceUrl varchar(500) not null,
    FetchedOn date not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblMetroLineSnapshot_Code unique (LineCode)
);

create table tblMetroStationSnapshot (
    MetroStationSnapshotId integer generated always as identity primary key,
    MetroLineSnapshotId integer not null references tblMetroLineSnapshot (MetroLineSnapshotId),
    StationSlug varchar(80) not null,
    StationName varchar(120) not null,
    SortOrder smallint not null,
    Address varchar(300),
    Latitude numeric(9, 6),
    Longitude numeric(9, 6),
    PublishedDistanceM integer,
    StationType varchar(20),
    Status varchar(20) not null,
    HoursStart time,
    HoursEnd time,
    FrequencyText varchar(40),
    FrequencyMin smallint,
    FrequencyMax smallint,
    HasParking boolean not null,
    HasElevator boolean not null,
    HasWc boolean not null,
    HasWifi boolean not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblMetroStationSnapshot_LineSlug unique (MetroLineSnapshotId, StationSlug),
    constraint CK_tblMetroStationSnapshot_Sort check (SortOrder > 0)
);

create index IX_tblMetroStationSnapshot_Line on tblMetroStationSnapshot (MetroLineSnapshotId, SortOrder);

create table tblMetroStationDeparture (
    MetroStationDepartureId integer generated always as identity primary key,
    MetroStationSnapshotId integer not null references tblMetroStationSnapshot (MetroStationSnapshotId),
    DayType varchar(10) not null,
    DirectionCode varchar(10) not null,
    DepartTime time not null,
    ArriveTime time,
    DwellSeconds integer,
    OriginName varchar(120),
    DestName varchar(120),
    SortOrder integer not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblMetroStationDeparture_Day check (DayType in ('weekday', 'weekend')),
    constraint CK_tblMetroStationDeparture_Direction check (DirectionCode in ('inbound', 'outbound')),
    constraint CK_tblMetroStationDeparture_Sort check (SortOrder > 0)
);

create index IX_tblMetroStationDeparture_Lookup
    on tblMetroStationDeparture (MetroStationSnapshotId, DayType, DirectionCode, DepartTime);
