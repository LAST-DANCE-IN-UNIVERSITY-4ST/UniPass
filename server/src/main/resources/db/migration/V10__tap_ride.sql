-- Tap and ride P0 (slim 26/10/2026). Source: docs/database/07-afc-events-rides.md §4.2–§4.3.
-- Partitioning is designed and not built. DeviceId has no FK (logical → tblAfcDevice).

create table tblTapEvent (
    TapEventId bigint generated always as identity primary key,
    BusinessDate date not null,
    DeviceId integer not null,
    DeviceSeq bigint not null,
    TappedAt timestamptz not null,
    TapType varchar(10) not null,
    FareMediumId uuid not null references tblFareMedium (FareMediumId),
    StopId integer references tblStop (StopId),
    ResultCode varchar(20) not null,
    CreatedAt timestamptz not null default now(),
    constraint CK_tblTapEvent_Type check (TapType in ('IN', 'OUT')),
    constraint UX_tblTapEvent_Device unique (DeviceId, DeviceSeq, BusinessDate)
);

create index IX_tblTapEvent_Medium on tblTapEvent (FareMediumId, TappedAt desc);

create table tblRide (
    RideId bigint generated always as identity primary key,
    BusinessDate date not null,
    FareMediumId uuid not null references tblFareMedium (FareMediumId),
    PassengerTicketId uuid references tblPassengerTicket (PassengerTicketId),
    RouteId integer not null references tblRoute (RouteId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    OriginStopId integer references tblStop (StopId),
    DestinationStopId integer references tblStop (StopId),
    BoardedAt timestamptz not null,
    DistanceM integer,
    HeldAmountVnd bigint,
    FareAmountVnd bigint,
    Status varchar(20) not null,
    CreatedAt timestamptz not null default now(),
    constraint CK_tblRide_Status check (Status in ('OPEN', 'COMPLETED', 'MISSED_OUT')),
    constraint CK_tblRide_Open check (
        Status <> 'OPEN'
        or (DestinationStopId is null and DistanceM is null)
    ),
    constraint CK_tblRide_Fare check (FareAmountVnd is null or FareAmountVnd >= 0)
);

create index IX_tblRide_Medium on tblRide (FareMediumId);
create index IX_tblRide_Ticket on tblRide (PassengerTicketId, BusinessDate) where PassengerTicketId is not null;
create index IX_tblRide_Clearing on tblRide (BusinessDate, RouteId, OrganizationId);
