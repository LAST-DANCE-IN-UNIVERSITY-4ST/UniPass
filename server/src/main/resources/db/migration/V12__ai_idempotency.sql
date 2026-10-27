-- Ticket suggestion, one fraud alert (slim), and the money idempotency key.
-- Source: docs/database/10-ai.md §4.2–§4.3 and docs/database/11-system-audit.md §4.3.
-- ModelId on recommendation has no foreign key: tblAiModelRegistry is not P0.
-- Reset local DB after changing this file (same as V03 slim note).

create table tblTicketRecommendation (
    RecommendationId uuid primary key,
    TransitAccountId uuid not null references tblTransitAccount (TransitAccountId),
    PassengerId uuid references tblPassenger (PassengerId),
    ModelId integer not null,
    ObservationStart date not null,
    ObservationEnd date not null,
    BaselineCostVnd bigint not null,
    CandidateCosts jsonb not null,
    RecommendedProductId integer not null references tblTicketProduct (TicketProductId),
    RecommendedRiderClass varchar(10) not null,
    EstimatedSavingVnd bigint not null,
    Explanation jsonb not null,
    Status varchar(12) not null,
    ValidUntil timestamptz not null,
    GeneratedAt timestamptz not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblTicketRecommendation_Status check (Status in ('ACTIVE', 'ACCEPTED', 'DISMISSED', 'EXPIRED'))
);

create index IX_tblTicketRecommendation_Account on tblTicketRecommendation (TransitAccountId);

-- Fraud alert P0 slim 26/10/2026. Source: docs/database/10-ai.md §4.3.
-- RideId1 / RideId2 are logical refs to tblRide (no FK: fact may stay after alert).

create table tblFraudAlert (
    FraudAlertId uuid primary key,
    AlertType varchar(30) not null,
    FareMediumId uuid references tblFareMedium (FareMediumId),
    RideId1 bigint,
    RideId2 bigint,
    Status varchar(15) not null,
    Note varchar(300),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblFraudAlert_Type check (AlertType in ('IMPOSSIBLE_TRAVEL')),
    constraint CK_tblFraudAlert_Status check (Status in ('NEW', 'CONFIRMED', 'DISMISSED'))
);

create index IX_tblFraudAlert_Medium on tblFraudAlert (FareMediumId);

create table tblIdempotencyKey (
    IdempotencyKey varchar(120) primary key,
    UserAccountId uuid references tblUserAccount (UserAccountId),
    RequestHash char(64) not null,
    ResponseCode integer,
    ResponseBody jsonb,
    Status varchar(12) not null,
    CreatedAt timestamptz not null default now(),
    ExpiresAt timestamptz not null,
    constraint CK_tblIdempotencyKey_Status check (Status in ('IN_PROGRESS', 'COMPLETED', 'FAILED'))
);

create index IX_tblIdempotencyKey_User on tblIdempotencyKey (UserAccountId);
create index IX_tblIdempotencyKey_Expires on tblIdempotencyKey (ExpiresAt);
