-- UNI-91 phase 5: datasets of journey-suggestion queries and trained model versions live in the database (SPECS 1.49-1.59, Q65-Q67).
-- The AI service keeps no state. The row of a query a passenger opened is written with the passenger's click (Q56, Q70) and holds
-- no passenger id and no coordinates (Q51). Owner: Bảo (docs/report/00-phan-cong.md).

create table tblJourneyDataset (
    DatasetId varchar(40) primary key,
    DatasetName varchar(120) not null,
    Source varchar(12) not null,
    Note varchar(500),
    CardJson jsonb,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblJourneyDataset_Source check (Source in ('REAL', 'SIMULATED', 'UPLOADED'))
);

create unique index UX_tblJourneyDataset_Name on tblJourneyDataset (lower(DatasetName));

create table tblJourneyChoiceRecord (
    RecordId bigint generated always as identity primary key,
    DatasetId varchar(40) not null references tblJourneyDataset (DatasetId) on delete cascade,
    QueryId varchar(60) not null,
    SearchedAt timestamptz not null,
    Priority varchar(10) not null,
    HasPeriodTicket boolean not null,
    WalletLow boolean not null,
    Entitlements varchar(200) not null default '',
    CandidateNo smallint not null,
    DisplayRank smallint,
    InVehicleMin integer not null,
    WaitMin integer not null,
    WalkMin integer not null,
    Transfers integer not null,
    FareVnd bigint not null,
    Probability numeric(7, 6),
    RouteIds varchar(200),
    ModelCode varchar(40),
    ModelVersion varchar(40),
    RankingSource varchar(20),
    Chosen boolean not null default false,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblJourneyChoiceRecord_Priority check (Priority in ('FASTEST', 'BALANCED', 'SAVER')),
    constraint CK_tblJourneyChoiceRecord_NonNegative check (
        InVehicleMin >= 0 and WaitMin >= 0 and WalkMin >= 0 and Transfers >= 0 and FareVnd >= 0
    ),
    constraint UX_tblJourneyChoiceRecord_Candidate unique (DatasetId, QueryId, CandidateNo)
);

create index IX_tblJourneyChoiceRecord_Query on tblJourneyChoiceRecord (QueryId);
create index IX_tblJourneyChoiceRecord_DatasetSearched on tblJourneyChoiceRecord (DatasetId, SearchedAt);

create table tblJourneyModelVersion (
    VersionId varchar(40) primary key,
    VersionNo integer not null,
    Algorithm varchar(10) not null default 'LOGIT',
    DisplayName varchar(120) not null,
    Note varchar(500),
    DatasetId varchar(40) references tblJourneyDataset (DatasetId) on delete set null,
    DatasetName varchar(120),
    FromDate date,
    ToDate date,
    CardJson jsonb not null,
    ModelJson jsonb not null,
    TrainedAt timestamptz not null,
    TrainedBy uuid references tblUserAccount (UserAccountId),
    IsActive boolean not null default false,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblJourneyModelVersion_Algorithm check (Algorithm = 'LOGIT')
);

create unique index UX_tblJourneyModelVersion_Name on tblJourneyModelVersion (lower(DisplayName));
create unique index UX_tblJourneyModelVersion_No on tblJourneyModelVersion (VersionNo);
create unique index UX_tblJourneyModelVersion_Active on tblJourneyModelVersion (IsActive) where IsActive;

-- The one dataset that collects what passengers open (SPECS 1.49, Q57).
insert into tblJourneyDataset (DatasetId, DatasetName, Source, Note, CreatedBy, UpdatedBy)
values ('real', 'Dữ liệu thật', 'REAL', 'Các lượt gợi ý khách đã bấm xem, giữ 12 tháng.',
        '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001');
