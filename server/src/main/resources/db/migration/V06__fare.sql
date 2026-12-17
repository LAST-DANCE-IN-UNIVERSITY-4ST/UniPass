-- P0 fare catalog. Source: docs/database/04-fare-product-catalog.md §4.2, §4.4, §4.5.
-- ModeId and LegalDocumentId stay as columns. tblTransportMode and tblLegalDocument are not P0.

create table tblFareRule (
    FareRuleId integer generated always as identity primary key,
    FareRuleCode varchar(40) not null,
    ModeId smallint not null,
    PaymentClass varchar(10) not null,
    BaseFareVnd integer not null,
    PerKmVnd integer not null,
    DistanceBasis varchar(20) not null,
    RoundingMode varchar(10) not null,
    RoundingUnitVnd integer not null,
    ValidDuring daterange not null,
    LegalDocumentId integer not null,
    Status varchar(10) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblFareRule_Payment check (PaymentClass in ('ELECTRONIC', 'CASH')),
    constraint CK_tblFareRule_Basis check (DistanceBasis in ('BOARD_TO_ALIGHT', 'BOARD_TO_TERMINAL')),
    constraint CK_tblFareRule_Rounding check (RoundingMode in ('NONE', 'HALF_UP', 'CEIL')),
    constraint CK_tblFareRule_Status check (Status in ('DRAFT', 'ACTIVE', 'RETIRED')),
    constraint UX_tblFareRule_Code unique (FareRuleCode),
    constraint EX_tblFareRule_Active exclude using gist (
        ModeId with =,
        PaymentClass with =,
        ValidDuring with &&
    ) where (Status = 'ACTIVE')
);

create table tblTicketProduct (
    TicketProductId integer generated always as identity primary key,
    ProductCode varchar(40) not null,
    ProductGroup varchar(12) not null,
    CoverageScope varchar(20) not null,
    DurationUnit varchar(6),
    DurationValue smallint,
    ValidityDays smallint,
    ActivationPolicy varchar(12) not null,
    RequiresScopeRoute boolean not null,
    RequiresIdentifiedHolder boolean not null,
    AllowsPriorityPrice boolean not null,
    AllocationMethod varchar(25) not null,
    IsActive boolean not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTicketProduct_Group check (ProductGroup in ('SINGLE', 'TIME_PASS', 'SUPPLEMENT')),
    constraint CK_tblTicketProduct_Scope check (CoverageScope in ('BUS_SINGLE_ROUTE', 'BUS_MULTI_ROUTE', 'METRO', 'MULTIMODAL')),
    constraint CK_tblTicketProduct_Duration check (DurationUnit is null or DurationUnit in ('DAY', 'WEEK', 'MONTH')),
    constraint CK_tblTicketProduct_Activation check (ActivationPolicy in ('ON_FIRST_USE', 'ON_PURCHASE')),
    constraint CK_tblTicketProduct_Allocation check (AllocationMethod in ('NONE', 'DIRECT_TO_SCOPE_ROUTE', 'PRORATA_DTI')),
    constraint UX_tblTicketProduct_Code unique (ProductCode)
);

create table tblTicketPrice (
    TicketPriceId integer generated always as identity primary key,
    TicketProductId integer not null references tblTicketProduct (TicketProductId),
    RiderClass varchar(10) not null,
    PriceVnd bigint not null,
    ValidDuring daterange not null,
    LegalDocumentId integer not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTicketPrice_Class check (RiderClass in ('STANDARD', 'PRIORITY')),
    constraint EX_tblTicketPrice_Overlap exclude using gist (
        TicketProductId with =,
        RiderClass with =,
        ValidDuring with &&
    )
);

create index IX_tblTicketPrice_Product on tblTicketPrice (TicketProductId);
