-- Ticket suggestion, one fraud alert, and the money idempotency key.
-- Source: docs/database/10-ai.md §4.2–§4.3 and docs/database/11-system-audit.md §4.3.
-- ModelId has no foreign key: tblAiModelRegistry is not P0.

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

create table tblFraudAlert (
    FraudAlertId uuid primary key,
    ModelId integer not null,
    AlertType varchar(30) not null,
    Severity varchar(10) not null,
    RiskScore numeric(6, 5) not null,
    FareMediumId uuid references tblFareMedium (FareMediumId),
    TransitAccountId uuid references tblTransitAccount (TransitAccountId),
    PassengerId uuid,
    Explanation jsonb not null,
    Status varchar(15) not null,
    ReviewedBy uuid references tblUserAccount (UserAccountId),
    ReviewedAt timestamptz,
    ResolutionAction varchar(30),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblFraudAlert_Type check (AlertType in (
        'PASS_SHARING', 'IMPOSSIBLE_TRAVEL', 'DUPLICATE_TAP',
        'EXCESSIVE_INFERRED_EXIT', 'BALANCE_MISMATCH', 'VELOCITY'
    )),
    constraint CK_tblFraudAlert_Severity check (Severity in ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    constraint CK_tblFraudAlert_Score check (RiskScore >= 0 and RiskScore <= 1),
    constraint CK_tblFraudAlert_Status check (Status in (
        'NEW', 'UNDER_REVIEW', 'CONFIRMED', 'FALSE_POSITIVE', 'DISMISSED'
    ))
);

create index IX_tblFraudAlert_Medium on tblFraudAlert (FareMediumId);
create index IX_tblFraudAlert_Account on tblFraudAlert (TransitAccountId);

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
