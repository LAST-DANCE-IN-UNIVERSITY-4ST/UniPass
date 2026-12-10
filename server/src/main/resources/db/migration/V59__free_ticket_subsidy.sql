-- UNI-99: state-paid revenue for riders who ride free, so the operators are paid for carrying them.
-- Source: .vibe/UNI-99/SPECS.md (approve 1 of 09/12/2026): Q2 (tables join P0), Q3 (b) and Q3a, Q3b (a separate table for Ring 1),
-- Q13 (V59); docs/database/08-revenue-clearing.md §4.5, §4.6, §4.9; QĐ 3316 mục 3.3.
-- 1. tblFreeTicketMonthlyCalc and tblFreeTicketAllocationLine as designed in 08 §4.5 and §4.6. Three columns are added to the
--    header so the month can be rebuilt without rounding an average: TotalDistanceFreeM, TotalDistanceMonthPassM, MonthPassPersonsCount.
-- 2. tblRing1SubsidyCalc and tblRing1SubsidyLine for the Ring 1 waiver (NQ 68/2026 Điều 8 khoản 1), kept apart from the free
--    entitlement so each state-paid resolution reconciles on its own.
-- 3. tblSettlementLine: new class RING1_SUBSIDY, new column SourceRing1CalcId, foreign keys for the two source columns, and a
--    check that a line is state-funded exactly when its class is FREE_IMPUTED or RING1_SUBSIDY. Nothing is dropped or renamed;
--    the class check is replaced by the same check with one more value.
-- DeletedAt, CreatedBy and UpdatedBy come last in a table that has them (rule of V48).

create table tblFreeTicketMonthlyCalc (
    FreeTicketMonthlyCalcId uuid primary key,
    PeriodMonth date not null,
    CohortDefinition varchar(40) not null,
    TotalDistanceFreeM bigint not null,
    TotalDistanceMonthPassM bigint not null,
    MonthPassPersonsCount integer not null,
    AvgDistanceFreeM bigint not null,
    AvgDistanceMonthPassM bigint not null,
    AvgPriorityMonthPriceVnd bigint not null,
    ImputedValuePerTicketVnd bigint not null,
    ActiveFreeTicketsCount integer not null,
    TotalImputedRevenueVnd bigint not null,
    FormulaVersion varchar(20) not null,
    Status varchar(12) not null,
    SettlementRunId uuid references tblSettlementRun (SettlementRunId),
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblFreeTicketMonthlyCalc_Month check (extract(day from PeriodMonth) = 1),
    constraint CK_tblFreeTicketMonthlyCalc_Status check (Status in ('CALCULATED', 'VOID')),
    constraint CK_tblFreeTicketMonthlyCalc_Amounts check (
        TotalDistanceFreeM >= 0 and TotalDistanceMonthPassM >= 0 and MonthPassPersonsCount >= 0
        and AvgPriorityMonthPriceVnd >= 0 and ImputedValuePerTicketVnd >= 0
        and ActiveFreeTicketsCount >= 0 and TotalImputedRevenueVnd >= 0
    ),
    constraint CK_tblFreeTicketMonthlyCalc_Total check (
        TotalImputedRevenueVnd = ImputedValuePerTicketVnd * ActiveFreeTicketsCount
    ),
    constraint CK_tblFreeTicketMonthlyCalc_Cohort check (AvgDistanceMonthPassM > 0 or ActiveFreeTicketsCount = 0)
);

-- One live calculation per month; a recalculation marks the old one VOID first.
create unique index UX_tblFreeTicketMonthlyCalc_Month on tblFreeTicketMonthlyCalc (PeriodMonth) where Status <> 'VOID';
create index IX_tblFreeTicketMonthlyCalc_Run on tblFreeTicketMonthlyCalc (SettlementRunId);

create table tblFreeTicketAllocationLine (
    FreeTicketAllocationLineId bigint generated always as identity primary key,
    FreeTicketMonthlyCalcId uuid not null references tblFreeTicketMonthlyCalc (FreeTicketMonthlyCalcId),
    RouteId integer not null references tblRoute (RouteId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    BoardingsCount integer not null,
    TotalDistanceM bigint not null,
    WeightMilli bigint not null,
    AllocatedAmountVnd bigint not null,
    CreatedAt timestamptz not null default now(),
    DeletedAt timestamptz,
    constraint CK_tblFreeTicketAllocationLine_Amounts check (
        BoardingsCount >= 0 and TotalDistanceM >= 0 and WeightMilli >= 0 and AllocatedAmountVnd >= 0
    ),
    constraint UX_tblFreeTicketAllocationLine_Route unique (FreeTicketMonthlyCalcId, RouteId, OrganizationId)
);

create index IX_tblFreeTicketAllocationLine_Calc on tblFreeTicketAllocationLine (FreeTicketMonthlyCalcId);

create table tblRing1SubsidyCalc (
    Ring1SubsidyCalcId uuid primary key,
    PeriodMonth date not null,
    RidesCount integer not null,
    TotalDistanceM bigint not null,
    TotalSubsidyVnd bigint not null,
    OpenRidesExcludedCount integer not null,
    FormulaVersion varchar(20) not null,
    Status varchar(12) not null,
    SettlementRunId uuid references tblSettlementRun (SettlementRunId),
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblRing1SubsidyCalc_Month check (extract(day from PeriodMonth) = 1),
    constraint CK_tblRing1SubsidyCalc_Status check (Status in ('CALCULATED', 'VOID')),
    constraint CK_tblRing1SubsidyCalc_Amounts check (
        RidesCount >= 0 and TotalDistanceM >= 0 and TotalSubsidyVnd >= 0 and OpenRidesExcludedCount >= 0
    )
);

create unique index UX_tblRing1SubsidyCalc_Month on tblRing1SubsidyCalc (PeriodMonth) where Status <> 'VOID';
create index IX_tblRing1SubsidyCalc_Run on tblRing1SubsidyCalc (SettlementRunId);

create table tblRing1SubsidyLine (
    Ring1SubsidyLineId bigint generated always as identity primary key,
    Ring1SubsidyCalcId uuid not null references tblRing1SubsidyCalc (Ring1SubsidyCalcId),
    RouteId integer not null references tblRoute (RouteId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    RidesCount integer not null,
    TotalDistanceM bigint not null,
    AllocatedAmountVnd bigint not null,
    CreatedAt timestamptz not null default now(),
    DeletedAt timestamptz,
    constraint CK_tblRing1SubsidyLine_Amounts check (RidesCount >= 0 and TotalDistanceM >= 0 and AllocatedAmountVnd >= 0),
    constraint UX_tblRing1SubsidyLine_Route unique (Ring1SubsidyCalcId, RouteId, OrganizationId)
);

create index IX_tblRing1SubsidyLine_Calc on tblRing1SubsidyLine (Ring1SubsidyCalcId);

alter table tblSettlementLine add column SourceRing1CalcId uuid references tblRing1SubsidyCalc (Ring1SubsidyCalcId);
alter table tblSettlementLine add constraint FK_tblSettlementLine_FreeCalc
    foreign key (SourceFreeCalcId) references tblFreeTicketMonthlyCalc (FreeTicketMonthlyCalcId);

alter table tblSettlementLine drop constraint CK_tblSettlementLine_Class;
alter table tblSettlementLine add constraint CK_tblSettlementLine_Class check (RevenueClass in (
    'SINGLE_RIDE', 'PASS_DIRECT', 'PASS_PRORATA', 'FREE_IMPUTED', 'RING1_SUBSIDY', 'ADJUSTMENT', 'DEDUCTION', 'CASH_OFFSET'
));
alter table tblSettlementLine add constraint CK_tblSettlementLine_StateFunded check (
    RevenueClass not in ('FREE_IMPUTED', 'RING1_SUBSIDY') or FundingSource = 'STATE_SUBSIDY'
);
alter table tblSettlementLine add constraint CK_tblSettlementLine_SubsidySource check (
    ((RevenueClass = 'FREE_IMPUTED') = (SourceFreeCalcId is not null))
    and ((RevenueClass = 'RING1_SUBSIDY') = (SourceRing1CalcId is not null))
);
