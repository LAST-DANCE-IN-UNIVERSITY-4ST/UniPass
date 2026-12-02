-- UNI-97: UniPass Guard. Quản trị model AI chống gian lận (version, người train, người duyệt), nhãn, bằng chứng cảnh báo, đặc trưng.
-- Source: .vibe/UNI-97/SPECS.md Q33 (a), Q37 (b), Q39 (a), Q19, Q26; docs/database/10-ai.md §4.1, §4.4, §4.9.
-- Chỉ THÊM cột, bảng, quyền, vai trò. Không xóa, đổi tên hay chuyển cột nào, không đổi giá trị dòng cũ.
-- 1. tblAiModelRegistry thêm 8 cột. PostgreSQL thêm cột mới sau CreatedBy, UpdatedBy nên DeletedAt, CreatedBy, UpdatedBy được đưa lại
--    về cuối bảng theo quy tắc của V48 (cùng cách làm với V49).
-- 2. Dãy số cho ModelId (cột không tự tăng; 1 và 2 đã dùng) và chỉ mục "một ACTIVE cho mỗi ModelCode".
-- 3. tblFraudAlertRide (10-ai.md §4.4), tblAiFeatureSnapshot (§4.9, không phân vùng), tblAiLabel (Q33 a, chưa có trong thiết kế).
-- 4. Ba quyền, hai vai trò, gán quyền. Mật khẩu và tài khoản do StaffSeeder tạo lúc khởi động, không ghi ở đây.

alter table tblAiModelRegistry add column TrainType varchar(10);
alter table tblAiModelRegistry add column ParentModelId integer references tblAiModelRegistry (ModelId);
alter table tblAiModelRegistry add column TrainedBy uuid references tblUserAccount (UserAccountId);
alter table tblAiModelRegistry add column ApprovedBy uuid references tblUserAccount (UserAccountId);
alter table tblAiModelRegistry add column ApprovedAt timestamptz;
alter table tblAiModelRegistry add column ArtifactSha256 char(64);
alter table tblAiModelRegistry add column ScoreType varchar(20);
alter table tblAiModelRegistry add column Threshold numeric(7, 6);

alter table tblAiModelRegistry add constraint CK_tblAiModelRegistry_TrainType check (TrainType in ('TRAIN', 'RETRAIN'));
alter table tblAiModelRegistry add constraint CK_tblAiModelRegistry_ScoreType check (ScoreType in ('PERCENTILE', 'PROBABILITY'));
alter table tblAiModelRegistry add constraint CK_tblAiModelRegistry_Threshold check (Threshold >= 0 and Threshold <= 1);
alter table tblAiModelRegistry add constraint CK_tblAiModelRegistry_Retrain check (TrainType = 'RETRAIN' or ParentModelId is null);

do $$
declare
    relid oid := 'tblaimodelregistry'::regclass;
    col text;
    attnums smallint[];
    col_type text;
    col_notnull boolean;
    col_default text;
    saved text[] := '{}';
    stmt text;
begin
    select array_agg(a.attnum) into attnums
    from pg_attribute a
    where a.attrelid = relid and a.attname in ('deletedat', 'createdby', 'updatedby') and not a.attisdropped;

    for stmt in
        select 'alter table tblAiModelRegistry add constraint ' || quote_ident(k.conname) || ' ' || pg_get_constraintdef(k.oid)
        from pg_constraint k
        where k.conrelid = relid and k.conkey && attnums
    loop
        saved := saved || stmt;
    end loop;
    for stmt in
        select pg_get_indexdef(i.indexrelid)
        from pg_index i
        where i.indrelid = relid and i.indkey::int2[] && attnums
          and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid)
    loop
        saved := saved || stmt;
    end loop;

    alter table tblAiModelRegistry disable trigger user;
    foreach col in array array['deletedat', 'createdby', 'updatedby']
    loop
        select format_type(a.atttypid, a.atttypmod), a.attnotnull, pg_get_expr(d.adbin, d.adrelid)
          into col_type, col_notnull, col_default
        from pg_attribute a
        left join pg_attrdef d on d.adrelid = a.attrelid and d.adnum = a.attnum
        where a.attrelid = relid and a.attname = col and not a.attisdropped;
        execute format('alter table tblAiModelRegistry add column %I %s', col || '_moved', col_type);
        execute format('update tblAiModelRegistry set %I = %I', col || '_moved', col);
        set constraints all immediate;
        execute format('alter table tblAiModelRegistry drop column %I', col);
        execute format('alter table tblAiModelRegistry rename column %I to %I', col || '_moved', col);
        if col_notnull then
            execute format('alter table tblAiModelRegistry alter column %I set not null', col);
        end if;
        if col_default is not null then
            execute format('alter table tblAiModelRegistry alter column %I set default %s', col, col_default);
        end if;
    end loop;
    alter table tblAiModelRegistry enable trigger user;

    foreach stmt in array saved
    loop
        execute stmt;
    end loop;
end
$$;

-- ModelId is not generated; the application takes the next value from this sequence (1 and 2 are seeded).
create sequence SEQ_AiModelRegistryModelId start with 100;

-- At most one ACTIVE version per ModelCode (the promotion swaps ACTIVE and RETIRED in one transaction).
create unique index UX_tblAiModelRegistry_OneActive on tblAiModelRegistry (ModelCode) where Status = 'ACTIVE';
create index IX_tblAiModelRegistry_Parent on tblAiModelRegistry (ParentModelId);

-- Evidence rides of an alert (10-ai.md §4.4). Alert to ride only; no foreign key from the money tables to this table (UP-AI-05).
create table tblFraudAlertRide (
    FraudAlertId uuid not null references tblFraudAlert (FraudAlertId) on delete cascade,
    RideId bigint not null,
    RideBusinessDate date not null,
    RoleInAlert varchar(20) not null,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    primary key (FraudAlertId, RideId, RideBusinessDate),
    foreign key (RideId, RideBusinessDate) references tblRide (RideId, BusinessDate),
    constraint CK_tblFraudAlertRide_Role check (RoleInAlert in ('EVIDENCE', 'PRIMARY', 'CONTEXT'))
);

create index IX_tblFraudAlertRide_Ride on tblFraudAlertRide (RideId, RideBusinessDate);

-- Feature vector and score of one subject for one model on one day (10-ai.md §4.9). Not partitioned (CLAUDE.md).
create table tblAiFeatureSnapshot (
    FeatureSnapshotId bigint generated always as identity,
    BusinessDate date not null,
    SubjectType varchar(20) not null,
    SubjectId varchar(40) not null,
    FeatureVector jsonb not null,
    ModelId integer not null references tblAiModelRegistry (ModelId),
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    primary key (FeatureSnapshotId, BusinessDate),
    constraint CK_tblAiFeatureSnapshot_Subject check (SubjectType in ('TRANSIT_ACCOUNT', 'FARE_MEDIUM', 'ROUTE'))
);

create index IX_tblAiFeatureSnapshot_Subject on tblAiFeatureSnapshot (SubjectType, SubjectId, BusinessDate desc);
create index IX_tblAiFeatureSnapshot_Model on tblAiFeatureSnapshot (ModelId, BusinessDate);

-- Labels for training (Q33 a). SIMULATED: a simulated card. ALERT_REVIEW: staff decision on an alert. RANDOM_SAMPLE: a random
-- card below the threshold; Label is null until a staff member labels it (Q35).
create table tblAiLabel (
    LabelId bigint generated always as identity primary key,
    SubjectType varchar(20) not null,
    SubjectId varchar(40) not null,
    Label smallint,
    LabelSource varchar(20) not null,
    FraudAlertId uuid references tblFraudAlert (FraudAlertId),
    LabeledBy uuid references tblUserAccount (UserAccountId),
    LabeledAt timestamptz,
    CreatedAt timestamptz not null default now(),
    UpdatedAt timestamptz not null default now(),
    RowVersion integer not null default 1,
    DeletedAt timestamptz,
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    constraint CK_tblAiLabel_Subject check (SubjectType in ('FARE_MEDIUM')),
    constraint CK_tblAiLabel_Label check (Label in (0, 1)),
    constraint CK_tblAiLabel_Source check (LabelSource in ('SIMULATED', 'ALERT_REVIEW', 'RANDOM_SAMPLE')),
    constraint CK_tblAiLabel_Pending check (Label is not null or LabelSource = 'RANDOM_SAMPLE')
);

create index IX_tblAiLabel_Subject on tblAiLabel (SubjectType, SubjectId);
create unique index UX_tblAiLabel_Simulated on tblAiLabel (SubjectType, SubjectId) where LabelSource = 'SIMULATED';
create unique index UX_tblAiLabel_AlertReview on tblAiLabel (FraudAlertId) where LabelSource = 'ALERT_REVIEW';

-- Three permissions (Q37 b: kiểu AI:<hành động> của UNI-91).
insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select v.PermissionCode, split_part(v.PermissionCode, ':', 1), split_part(v.PermissionCode, ':', 2), v.IsSensitive,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values ('AI:FRAUD_REVIEW', true), ('AI:MODEL_TRAIN', false), ('AI:MODEL_PROMOTE', false)) as v (PermissionCode, IsSensitive)
where not exists (select 1 from tblPermission p where p.PermissionCode = v.PermissionCode);

-- Two roles (Q39 a): the person who trains and the person who approves are different people with different roles.
insert into tblRole (RoleCode, RoleName, RoleScopeType, DataScope, IsSystemRole, CreatedBy, UpdatedBy)
select v.RoleCode, v.RoleName, 'GLOBAL', 'ALL', true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('AI_TRAINER', 'Người huấn luyện AI'),
    ('AI_APPROVER', 'Người duyệt model AI')
) as v (RoleCode, RoleName)
where not exists (select 1 from tblRole r where r.RoleCode = v.RoleCode);

-- OPERATOR_STAFF reviews alerts (Q19). AI_TRAINER trains, AI_APPROVER promotes; both read the model screen (AI:READ).
-- SYS_ADMIN gets no AI:MODEL_PROMOTE (Q39 a).
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from (values
    ('OPERATOR_STAFF', 'AI:FRAUD_REVIEW'),
    ('AI_TRAINER', 'AI:READ'),
    ('AI_TRAINER', 'AI:MODEL_TRAIN'),
    ('AI_APPROVER', 'AI:READ'),
    ('AI_APPROVER', 'AI:MODEL_PROMOTE')
) as v (RoleCode, PermissionCode)
join tblRole r on r.RoleCode = v.RoleCode
join tblPermission p on p.PermissionCode = v.PermissionCode
where not exists (
    select 1 from tblRolePermission rp
    where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
);
