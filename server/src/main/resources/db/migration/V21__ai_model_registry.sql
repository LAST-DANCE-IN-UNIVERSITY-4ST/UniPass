-- UNI-37: tblAiModelRegistry enters P0 (was "paper only", docs/database/00-danh-gia-va-pham-vi.md, until 02/11/2026).
-- Source: docs/database/10-ai.md §4.1; ADR-0003 "Sửa đổi 2026-11-02" (one Python/FastAPI exception, scoring only, never money).
-- Audit columns follow the repo convention (BaseEntity), like every other P0 table, even though 10-ai.md §4.1 does not list them.

create table tblAiModelRegistry (
    ModelId integer primary key,
    ModelCode varchar(40) not null,
    ModelVersion varchar(20) not null,
    ModelPurpose varchar(30) not null,
    Algorithm varchar(40) not null,
    ArtifactUri varchar(300),
    Metrics jsonb,
    Status varchar(12) not null,
    ActivatedAt timestamptz,
    RetiredAt timestamptz,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblAiModelRegistry_CodeVersion unique (ModelCode, ModelVersion),
    constraint CK_tblAiModelRegistry_Status check (Status in ('SHADOW', 'ACTIVE', 'RETIRED'))
);

-- ModelId had no FK (V12 comment: "tblAiModelRegistry is not P0"). Now it does.
alter table tblTicketRecommendation
    add constraint FK_tblTicketRecommendation_Model foreign key (ModelId) references tblAiModelRegistry (ModelId);

create index IX_tblTicketRecommendation_Model on tblTicketRecommendation (ModelId);

-- One row: the acceptance-probability model trained by api/scripts/train_recommendation_model.py.
-- Metrics copied from the real training run (TEST.md "Train model"), not invented.
insert into tblAiModelRegistry (ModelId, ModelCode, ModelVersion, ModelPurpose, Algorithm, ArtifactUri, Metrics, Status,
                                 ActivatedAt, CreatedBy, UpdatedBy)
values (
    1, 'TICKET_ACCEPT_LOGREG', '1.0.0', 'RECOMMENDATION', 'LOGISTIC_REGRESSION',
    'api/models/ticket_accept_logreg.joblib',
    '{"nSamples": 2000, "trainAccuracy": 0.75, "testAccuracy": 0.775, "testAucRoc": 0.8467, "trainedAt": "2026-11-02", "note": "Synthetic demo data, not real passenger ACCEPTED/DISMISSED history (UNI-37 SPECS.md §2 item 13)."}',
    'ACTIVE', now(),
    '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
);
