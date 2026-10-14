-- Clearing. Source: docs/database/08-revenue-clearing.md §4.3, §4.4, §4.8–§4.10, §4.12.
-- DeductionRuleId and SourceFreeCalcId stay as columns. Their parent tables are not P0.
-- The settlement run is created before the allocation so SettlementRunId can reference it.
-- The operator statement is created before the settlement line for the same reason.

create table tblSettlementRun (
    SettlementRunId uuid primary key,
    RunNo varchar(30) not null,
    RunType varchar(15) not null,
    PeriodType varchar(10) not null,
    PeriodStart date not null,
    PeriodEnd date not null,
    RunVersion smallint not null,
    AdjustsRunId uuid references tblSettlementRun (SettlementRunId),
    Status varchar(20) not null,
    InputDataHash char(64) not null,
    FormulaVersion varchar(20) not null,
    TotalGrossRevenueVnd bigint not null,
    TotalCashCollectedVnd bigint not null,
    TotalDeductionVnd bigint not null,
    TotalNetPayableVnd bigint not null,
    TotalSubsidyVnd bigint not null,
    CalculatedBy uuid not null references tblUserAccount (UserAccountId),
    CalculatedAt timestamptz,
    Notes text,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblSettlementRun_Type check (RunType in ('REGULAR', 'ADJUSTMENT')),
    constraint CK_tblSettlementRun_Period check (PeriodType in ('DAILY', 'MONTHLY')),
    constraint CK_tblSettlementRun_Status check (Status in (
        'DRAFT', 'CALCULATED', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED',
        'PAYOUT_IN_PROGRESS', 'CLOSED', 'VOID'
    )),
    constraint UX_tblSettlementRun_No unique (RunNo)
);

create table tblOperatorStatement (
    OperatorStatementId uuid primary key,
    SettlementRunId uuid not null references tblSettlementRun (SettlementRunId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    StatementNo varchar(30) not null,
    GrossRevenueVnd bigint not null,
    SubsidyRevenueVnd bigint not null,
    CashCollectedVnd bigint not null,
    DeductionVnd bigint not null,
    NetPayableVnd bigint not null,
    Status varchar(20) not null, -- PAYOUT_SCHEDULED is longer than the varchar(15) in the column Note
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblOperatorStatement_Net check (
        NetPayableVnd = GrossRevenueVnd + SubsidyRevenueVnd - CashCollectedVnd - DeductionVnd
    ),
    constraint CK_tblOperatorStatement_Status check (Status in (
        'DRAFT', 'FINAL', 'PAYOUT_SCHEDULED', 'PAID', 'PARTIALLY_PAID'
    )),
    constraint UX_tblOperatorStatement_No unique (StatementNo),
    constraint UX_tblOperatorStatement_Org unique (SettlementRunId, OrganizationId)
);

create table tblPassAllocation (
    PassAllocationId uuid primary key,
    PassengerTicketId uuid not null references tblPassengerTicket (PassengerTicketId),
    WindowStart date not null,
    WindowEnd date not null,
    IsProvisional boolean not null,
    PricePaidVnd bigint not null,
    TotalWeightMilli bigint not null,
    FormulaVersion varchar(20) not null,
    AllocationBucket varchar(20) not null,
    Status varchar(24) not null, -- INCLUDED_IN_SETTLEMENT is longer than the varchar(12) in the column Note
    CalculatedAt timestamptz,
    SettlementRunId uuid references tblSettlementRun (SettlementRunId),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblPassAllocation_Bucket check (AllocationBucket in (
        'ROUTE_PRORATA', 'DIRECT_SCOPE_ROUTE', 'UNALLOCATED_POOL'
    )),
    constraint CK_tblPassAllocation_Status check (Status in (
        'CALCULATING', 'CALCULATED', 'INCLUDED_IN_SETTLEMENT', 'VOID'
    ))
);

create index IX_tblPassAllocation_Ticket on tblPassAllocation (PassengerTicketId);
create unique index UX_tblPassAllocation_Window
    on tblPassAllocation (PassengerTicketId, WindowStart, WindowEnd)
    where Status <> 'VOID';

create table tblPassAllocationLine (
    PassAllocationLineId bigint generated always as identity primary key,
    PassAllocationId uuid not null references tblPassAllocation (PassAllocationId),
    RouteId integer not null references tblRoute (RouteId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    ModeId smallint not null,
    BoardingsCount integer not null,
    TotalDistanceM bigint not null,
    BaseFareVndUsed integer not null,
    PerKmVndUsed integer not null,
    WeightMilli bigint not null,
    AllocatedAmountVnd bigint not null,
    RemainderRank smallint,
    CreatedAt timestamptz not null default now()
);

create index IX_tblPassAllocationLine_Allocation on tblPassAllocationLine (PassAllocationId);
create index IX_tblPassAllocationLine_Route on tblPassAllocationLine (RouteId);

create table tblSettlementLine (
    SettlementLineId bigint generated always as identity primary key,
    SettlementRunId uuid not null references tblSettlementRun (SettlementRunId),
    OperatorStatementId uuid references tblOperatorStatement (OperatorStatementId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    RouteId integer references tblRoute (RouteId),
    RevenueClass varchar(25) not null,
    FundingSource varchar(20) not null,
    Direction char(2) not null,
    AmountVnd bigint not null,
    SourcePassAllocationId uuid references tblPassAllocation (PassAllocationId),
    SourceFreeCalcId uuid,
    SourceRideBusinessDate date,
    DeductionRuleId integer,
    Description varchar(300),
    CreatedAt timestamptz not null default now(),
    constraint CK_tblSettlementLine_Class check (RevenueClass in (
        'SINGLE_RIDE', 'PASS_DIRECT', 'PASS_PRORATA', 'FREE_IMPUTED', 'ADJUSTMENT', 'DEDUCTION', 'CASH_OFFSET'
    )),
    constraint CK_tblSettlementLine_Funding check (FundingSource in (
        'PASSENGER_FARE', 'STATE_SUBSIDY', 'OPERATOR_CASH_KEPT'
    )),
    constraint CK_tblSettlementLine_Direction check (Direction in ('CR', 'DR')),
    constraint CK_tblSettlementLine_Amount check (AmountVnd > 0)
);

create index IX_tblSettlementLine_Run on tblSettlementLine (SettlementRunId, OrganizationId, RevenueClass);
create index IX_tblSettlementLine_Statement on tblSettlementLine (OperatorStatementId);

create table tblSettlementApproval (
    SettlementApprovalId bigint generated always as identity primary key,
    SettlementRunId uuid not null references tblSettlementRun (SettlementRunId),
    StepNo smallint not null,
    Decision varchar(10) not null,
    DecidedBy uuid not null references tblUserAccount (UserAccountId),
    DecidedAt timestamptz not null,
    Comment varchar(500),
    CreatedAt timestamptz not null default now(),
    constraint CK_tblSettlementApproval_Decision check (Decision in ('APPROVED', 'REJECTED'))
);

create index IX_tblSettlementApproval_Run on tblSettlementApproval (SettlementRunId);

-- The maker cannot approve their own run.
-- Source: docs/database/08-revenue-clearing.md §4.12.
create function unipass_settlement_maker_cannot_approve()
returns trigger
language plpgsql
as $$
declare
    maker uuid;
begin
    select CalculatedBy into maker
      from tblSettlementRun
     where SettlementRunId = new.SettlementRunId;

    if maker = new.DecidedBy then
        raise exception 'the maker cannot approve their own settlement run';
    end if;
    return new;
end;
$$;

create trigger TRG_tblSettlementApproval_Maker
before insert or update on tblSettlementApproval
for each row
execute function unipass_settlement_maker_cannot_approve();
