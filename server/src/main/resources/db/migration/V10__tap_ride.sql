-- Tap and ride. Partitioning is designed and not built.
-- Source: docs/database/07-afc-events-rides.md §4.2 and §4.3.
-- DeviceId, VehicleId, and RawEventId have no foreign key (logical, or the parent is not P0).
-- Tap-to-ride links are logical, so they are unique indexes without a foreign key.

create table tblTapEvent (
    TapEventId bigint generated always as identity,
    BusinessDate date not null,
    DeviceId integer not null,
    DeviceSeq bigint not null,
    TappedAt timestamptz not null,
    ReceivedAt timestamptz not null,
    IsOffline boolean not null,
    TapType varchar(10) not null,
    FareMediumId uuid not null references tblFareMedium (FareMediumId),
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    PresentedTicketId uuid references tblPassengerTicket (PassengerTicketId),
    StopId integer references tblStop (StopId),
    RouteVariantId integer references tblRouteVariant (RouteVariantId),
    VehicleId integer,
    ResultCode varchar(20) not null,
    DenyReason varchar(200),
    RawEventId bigint,
    RawReceivedDate date,
    CreatedAt timestamptz not null default now(),
    primary key (TapEventId, BusinessDate),
    constraint CK_tblTapEvent_Type check (TapType in ('IN', 'OUT', 'INSPECT')),
    constraint UX_tblTapEvent_Device unique (DeviceId, DeviceSeq, BusinessDate)
);

create index IX_tblTapEvent_Medium on tblTapEvent (FareMediumId, TappedAt desc);
create index IX_tblTapEvent_Account on tblTapEvent (TransitAccountId, TappedAt desc);
create index IX_tblTapEvent_Variant on tblTapEvent (BusinessDate, RouteVariantId);

create table tblRide (
    RideId bigint generated always as identity,
    BusinessDate date not null,
    TapInId bigint,
    TapInBusinessDate date,
    TapOutId bigint,
    TapOutBusinessDate date,
    FareMediumId uuid not null references tblFareMedium (FareMediumId),
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    PassengerId uuid references tblPassenger (PassengerId),
    PassengerTicketId uuid references tblPassengerTicket (PassengerTicketId),
    CoverageType varchar(20) not null, -- FREE_ENTITLEMENT is longer than the varchar(15) in the column Note
    RouteId integer not null references tblRoute (RouteId),
    RouteVariantId integer references tblRouteVariant (RouteVariantId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    ModeId smallint not null,
    OriginStopId integer references tblStop (StopId),
    DestinationStopId integer references tblStop (StopId),
    BoardedAt timestamptz not null,
    AlightedAt timestamptz,
    DistanceM integer,
    DistanceSource varchar(20),
    ExitInferred boolean not null,
    FareRuleId integer references tblFareRule (FareRuleId),
    BaseFareVnd integer,
    PerKmVnd integer,
    PaymentClass varchar(10),
    HeldAmountVnd bigint,
    ReleasedAmountVnd bigint,
    FareAmountVnd bigint,
    FareWeightMilli bigint,
    Status varchar(20) not null,
    FareStatus varchar(15) not null,
    LedgerEntryId bigint,
    LedgerBusinessDate date,
    MatchedAt timestamptz,
    ChargedAt timestamptz,
    MatchingVersion smallint not null,
    CreatedAt timestamptz not null default now(),
    primary key (RideId, BusinessDate),
    constraint CK_tblRide_Coverage check (CoverageType in (
        'STORED_VALUE', 'TIME_PASS', 'SINGLE_TICKET', 'FREE_ENTITLEMENT', 'UNPAID'
    )),
    constraint CK_tblRide_Distance_Source check (
        DistanceSource is null or DistanceSource in (
            'TAP_PAIR', 'TERMINAL_DEFAULT', 'GPS_ESTIMATE', 'MATRIX', 'MANUAL'
        )
    ),
    constraint CK_tblRide_Payment check (PaymentClass is null or PaymentClass in ('ELECTRONIC', 'CASH')),
    constraint CK_tblRide_Status check (Status in (
        'OPEN', 'COMPLETED', 'EXIT_INFERRED', 'CANCELLED', 'DISPUTED', 'FARE_FAILED'
    )),
    constraint CK_tblRide_Fare_Status check (FareStatus in (
        'PENDING', 'CHARGED', 'COVERED_BY_PASS', 'COVERED_BY_FREE', 'WAIVED', 'FAILED'
    )),
    constraint CK_tblRide_Open check (
        Status <> 'OPEN' or (TapOutId is null and ExitInferred = false)
    ),
    constraint CK_tblRide_Inferred check (
        ExitInferred = false or DistanceSource = 'TERMINAL_DEFAULT'
    ),
    constraint CK_tblRide_Fare check (FareAmountVnd is null or FareAmountVnd >= 0)
);

create unique index UX_tblRide_TapIn
    on tblRide (TapInId, TapInBusinessDate)
    where TapInId is not null;
create unique index UX_tblRide_TapOut
    on tblRide (TapOutId, TapOutBusinessDate)
    where TapOutId is not null;
create index IX_tblRide_Medium on tblRide (FareMediumId);
create index IX_tblRide_Account on tblRide (TransitAccountId);
create index IX_tblRide_Ticket on tblRide (PassengerTicketId, BusinessDate) where PassengerTicketId is not null;
create index IX_tblRide_Clearing on tblRide (BusinessDate, RouteId, OrganizationId);
