-- UNI-64: clearing versions, operator confirmation, approval policy, statement evidence, locks, FINANCE_APPROVER.
-- Source: docs/specs/kien/srs-08-bu-tru.md §3.1; docs/database/08-revenue-clearing.md §3, §4.8–§4.12, §4.14;
-- docs/database/01-iam-rbac.md §7; .vibe/UNI-64/SPECS.md Q1–Q9.
-- New NOT NULL columns have no default (Q5): the four clearing tables have no writer before this task.

-- 1. Settlement run: LEVEL_1_APPROVED (Q96) and one REGULAR run per period (UP-CLR-17).
alter table tblSettlementRun drop constraint CK_tblSettlementRun_Status;
alter table tblSettlementRun add constraint CK_tblSettlementRun_Status check (Status in (
    'DRAFT', 'CALCULATED', 'PENDING_APPROVAL', 'LEVEL_1_APPROVED', 'APPROVED', 'REJECTED',
    'PAYOUT_IN_PROGRESS', 'CLOSED', 'VOID'
));

create unique index UX_tblSettlementRun_Regular
    on tblSettlementRun (PeriodType, PeriodStart)
    where RunType = 'REGULAR' and Status <> 'VOID';

-- 2. Operator statement: one per organization and run version, confirmed or disputed by the operator (08 §4.10, Q16).
-- StatementNo widened to varchar(60): <RunNo>-<OrganizationCode>-V<RunVersion> exceeds 30 characters (Q4).
alter table tblOperatorStatement
    add column RunVersion smallint not null,
    add column ConfirmedBy uuid references tblUserAccount (UserAccountId),
    add column ConfirmedAt timestamptz,
    add column ConfirmComment varchar(500),
    alter column StatementNo type varchar(60);

alter table tblOperatorStatement drop constraint CK_tblOperatorStatement_Status;
alter table tblOperatorStatement add constraint CK_tblOperatorStatement_Status check (Status in (
    'DRAFT', 'CONFIRMED', 'DISPUTED', 'SUPERSEDED', 'FINAL', 'PAYOUT_SCHEDULED', 'PAID', 'PARTIALLY_PAID'
));
alter table tblOperatorStatement add constraint CK_tblOperatorStatement_Confirmed check (
    Status not in ('CONFIRMED', 'DISPUTED') or (ConfirmedBy is not null and ConfirmedAt is not null)
);
alter table tblOperatorStatement add constraint CK_tblOperatorStatement_DisputeReason check (
    Status <> 'DISPUTED' or ConfirmComment is not null
);

alter table tblOperatorStatement drop constraint UX_tblOperatorStatement_Org;
alter table tblOperatorStatement add constraint UX_tblOperatorStatement_OrgVersion
    unique (SettlementRunId, OrganizationId, RunVersion);

create index IX_tblOperatorStatement_ConfirmedBy on tblOperatorStatement (ConfirmedBy);

-- 3. Settlement line: the run version that produced it; index of 08 §4.9 replaces the V11 one (Q8b).
alter table tblSettlementLine add column RunVersion smallint not null;

drop index IX_tblSettlementLine_Run;
create index IX_tblSettlementLine_RunVersion
    on tblSettlementLine (SettlementRunId, RunVersion, OrganizationId, RevenueClass);

-- 4. Approval policy: who must approve each step (08 §4.11, Q100). AC-FULL audit columns (Q6a).
-- UX (ApprovalPolicyId, StepNo) is the target of the composite foreign key below (Q8a).
create table tblApprovalPolicy (
    ApprovalPolicyId smallint generated always as identity primary key,
    PolicyCode varchar(40) not null,
    StepNo smallint not null,
    RequiredRoleCode varchar(50) not null,
    RequiredOrganizationType varchar(25),
    IsMandatory boolean not null,
    AppliesWhen varchar(20) not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblApprovalPolicy_Step unique (PolicyCode, StepNo, RequiredRoleCode),
    constraint UX_tblApprovalPolicy_IdStep unique (ApprovalPolicyId, StepNo),
    constraint CK_tblApprovalPolicy_AppliesWhen check (AppliesWhen in ('ALWAYS', 'HAS_SUBSIDY'))
);

-- Every new foreign key has an index (UNI-64 Q17, F4).
create index IX_tblApprovalPolicy_CreatedBy on tblApprovalPolicy (CreatedBy);
create index IX_tblApprovalPolicy_UpdatedBy on tblApprovalPolicy (UpdatedBy);

-- Three rows of 08 §4.11: step 1 the clearing center, step 2 the construction department, and the finance department
-- only when the run has a subsidy (Q93, Q100d). Created by SYSTEM like the V17 seed.
insert into tblApprovalPolicy (PolicyCode, StepNo, RequiredRoleCode, RequiredOrganizationType, IsMandatory, AppliesWhen,
                               CreatedBy, UpdatedBy)
select 'SETTLEMENT_DUAL_CONTROL', v.StepNo, v.RequiredRoleCode, v.RequiredOrganizationType, true, v.AppliesWhen,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    (1, 'CLEARING_APPROVER', 'CLEARING_CENTER', 'ALWAYS'),
    (2, 'REGULATOR_APPROVER', 'REGULATOR', 'ALWAYS'),
    (2, 'FINANCE_APPROVER', 'FINANCE_AUTHORITY', 'HAS_SUBSIDY')
) as v (StepNo, RequiredRoleCode, RequiredOrganizationType, AppliesWhen);

-- 5. Settlement approval: run version, policy row it satisfies, reason when rejected (08 §4.12, Q84, Q100b).
alter table tblSettlementApproval
    add column RunVersion smallint not null,
    add column ApprovalPolicyId smallint not null,
    add constraint FK_tblSettlementApproval_PolicyStep foreign key (ApprovalPolicyId, StepNo)
        references tblApprovalPolicy (ApprovalPolicyId, StepNo) on delete restrict,
    add constraint CK_tblSettlementApproval_RejectReason check (Decision <> 'REJECTED' or Comment is not null);

create index IX_tblSettlementApproval_PolicyStep on tblSettlementApproval (ApprovalPolicyId, StepNo);
create unique index UX_tblSettlementApproval_Approved
    on tblSettlementApproval (SettlementRunId, RunVersion, ApprovalPolicyId)
    where Decision = 'APPROVED';

-- 6. Statement evidence: files attached when an operator disputes a statement (08 §4.14, Q94, Q6b, Q7).
-- The file lives in storage; the row keeps its key and hash.
create table tblStatementEvidence (
    StatementEvidenceId bigint generated always as identity primary key,
    OperatorStatementId uuid not null references tblOperatorStatement (OperatorStatementId) on delete restrict,
    RunVersion smallint not null,
    FileName varchar(255) not null,
    ContentType varchar(50) not null,
    SizeBytes bigint not null,
    StorageKey varchar(300) not null,
    Sha256 char(64) not null,
    UploadedBy uuid not null references tblUserAccount (UserAccountId),
    UploadedAt timestamptz not null,
    CreatedAt timestamptz not null default now(),
    constraint UX_tblStatementEvidence_StorageKey unique (StorageKey),
    constraint CK_tblStatementEvidence_Size check (SizeBytes > 0),
    constraint CK_tblStatementEvidence_ContentType check (
        ContentType in ('application/pdf', 'image/png', 'image/jpeg')
    )
);

create index IX_tblStatementEvidence_Statement on tblStatementEvidence (OperatorStatementId);
create index IX_tblStatementEvidence_UploadedBy on tblStatementEvidence (UploadedBy);

-- 7. Locks. A run is locked from APPROVED on (APPROVED, PAYOUT_IN_PROGRESS, CLOSED); its figures are already frozen
-- while it awaits approval (PENDING_APPROVAL, LEVEL_1_APPROVED). Columns are compared as jsonb minus the columns that
-- may change, so a column added later is locked too. The child triggers read the run FOR SHARE, so a write to a
-- statement or line waits for a transaction that is approving the run (UNI-64 Q17, F2).

-- A run never lowers its version. While it awaits approval its figures do not change. An approved run keeps its
-- figures, is not deleted, and its status only moves on to payout and close.
-- Source: 08 §3 "Bất biến"; srs-08 UP-CLR-08, UP-CLR-20; UNI-64 Q2, Q2b, Q13, Q14.
create function unipass_settlement_run_lock()
returns trigger
language plpgsql
as $$
declare
    changeable text[] := array['status', 'notes', 'updatedat', 'updatedby', 'rowversion'];
begin
    if tg_op = 'UPDATE' and new.RunVersion < old.RunVersion then
        raise exception 'settlement run % cannot lower its version from % to %', old.RunNo, old.RunVersion, new.RunVersion;
    end if;

    if old.Status in ('PENDING_APPROVAL', 'LEVEL_1_APPROVED') then
        if tg_op = 'UPDATE' and (to_jsonb(new) - changeable) is distinct from (to_jsonb(old) - changeable) then
            raise exception 'settlement run % is awaiting approval; its figures cannot change', old.RunNo;
        end if;
    end if;

    if old.Status not in ('APPROVED', 'PAYOUT_IN_PROGRESS', 'CLOSED') then
        if tg_op = 'DELETE' then
            return old;
        end if;
        return new;
    end if;

    if tg_op = 'DELETE' then
        raise exception 'settlement run % is approved and cannot be deleted', old.RunNo;
    end if;
    if (to_jsonb(new) - changeable) is distinct from (to_jsonb(old) - changeable) then
        raise exception 'settlement run % is approved; its figures cannot change', old.RunNo;
    end if;
    if new.Status <> old.Status
            and (old.Status, new.Status) not in (('APPROVED', 'PAYOUT_IN_PROGRESS'), ('PAYOUT_IN_PROGRESS', 'CLOSED')) then
        raise exception 'settlement run % cannot move from % to %', old.RunNo, old.Status, new.Status;
    end if;
    return new;
end;
$$;

create trigger TRG_tblSettlementRun_Lock
before update or delete on tblSettlementRun
for each row
execute function unipass_settlement_run_lock();

-- A statement is written only for the run's current version and never into a run awaiting or past approval, is not
-- deleted from such a run, and never moves to another run or version. Its figures never change: only the operator's
-- decision (status, confirmer, time, reason) does; a wrong figure is recalculated as a new run version. An earlier
-- version only moves to SUPERSEDED. A statement of an approved run only moves forward.
-- Source: srs-08 §3.1, UP-CLR-08, UP-CLR-14, UP-CLR-20; 08 §4.10; UNI-64 Q2, Q2b, Q2c, Q3, Q12, Q13, Q14, Q15, Q18.
create function unipass_operator_statement_lock()
returns trigger
language plpgsql
as $$
declare
    decidable text[] := array['status', 'confirmedby', 'confirmedat', 'confirmcomment', 'updatedat', 'updatedby', 'rowversion'];
    changeable text[] := array['status', 'updatedat', 'updatedby', 'rowversion'];
    run_status varchar(20);
    run_version smallint;
begin
    if tg_op = 'INSERT' then
        select Status, RunVersion into run_status, run_version
          from tblSettlementRun where SettlementRunId = new.SettlementRunId for share;
        if not found then
            return new; -- the foreign key reports the missing run (Q17, F3)
        end if;
        if run_status in ('APPROVED', 'PAYOUT_IN_PROGRESS', 'CLOSED') then
            raise exception 'operator statement % cannot be added to an approved run', new.StatementNo;
        end if;
        if run_status in ('PENDING_APPROVAL', 'LEVEL_1_APPROVED') then
            raise exception 'operator statement % cannot be added to a run awaiting approval', new.StatementNo;
        end if;
        if new.RunVersion <> run_version then
            raise exception 'operator statement % is for version % but the settlement run is at version %',
                new.StatementNo, new.RunVersion, run_version;
        end if;
        return new;
    end if;

    if tg_op = 'UPDATE'
            and (new.SettlementRunId is distinct from old.SettlementRunId or new.RunVersion is distinct from old.RunVersion) then
        raise exception 'operator statement % cannot move to another run or version', old.StatementNo;
    end if;

    select Status, RunVersion into run_status, run_version
      from tblSettlementRun where SettlementRunId = old.SettlementRunId for share;

    if old.RunVersion < run_version then
        if tg_op = 'DELETE' then
            raise exception 'operator statement % belongs to an earlier run version and cannot be deleted', old.StatementNo;
        end if;
        if (to_jsonb(new) - changeable) is distinct from (to_jsonb(old) - changeable)
                or (new.Status <> old.Status and new.Status <> 'SUPERSEDED') then
            raise exception 'operator statement % belongs to an earlier run version; it can only become SUPERSEDED',
                old.StatementNo;
        end if;
        return new;
    end if;

    if run_status in ('APPROVED', 'PAYOUT_IN_PROGRESS', 'CLOSED') then
        if tg_op = 'DELETE' then
            raise exception 'operator statement % belongs to an approved run and cannot be deleted', old.StatementNo;
        end if;
        if (to_jsonb(new) - changeable) is distinct from (to_jsonb(old) - changeable) then
            raise exception 'operator statement % belongs to an approved run; its figures cannot change', old.StatementNo;
        end if;
        if new.Status <> old.Status
                and (old.Status, new.Status) not in (('CONFIRMED', 'FINAL'), ('FINAL', 'PAYOUT_SCHEDULED'),
                                                     ('PAYOUT_SCHEDULED', 'PAID'), ('PAYOUT_SCHEDULED', 'PARTIALLY_PAID')) then
            raise exception 'operator statement % cannot move from % to %', old.StatementNo, old.Status, new.Status;
        end if;
        return new;
    end if;

    if tg_op = 'DELETE' then
        if run_status in ('PENDING_APPROVAL', 'LEVEL_1_APPROVED') then
            raise exception 'operator statement % belongs to a run awaiting approval and cannot be deleted', old.StatementNo;
        end if;
        return old;
    end if;
    if (to_jsonb(new) - decidable) is distinct from (to_jsonb(old) - decidable) then
        raise exception 'operator statement % keeps its figures; recalculate a new run version instead', old.StatementNo;
    end if;
    return new;
end;
$$;

create trigger TRG_tblOperatorStatement_Lock
before insert or update or delete on tblOperatorStatement
for each row
execute function unipass_operator_statement_lock();

-- A line joins only the statement of its own run, version and organization. A missing statement is left to the foreign
-- key. Source: 08 §4.9 ("Gán sau khi gom statement"), §4.10 (one statement per organization and version); UNI-64 Q19.
create function unipass_settlement_line_check_statement(line tblSettlementLine)
returns void
language plpgsql
as $$
declare
    statement_run uuid;
    statement_version smallint;
    statement_organization integer;
begin
    if line.OperatorStatementId is null then
        return;
    end if;
    select SettlementRunId, RunVersion, OrganizationId into statement_run, statement_version, statement_organization
      from tblOperatorStatement where OperatorStatementId = line.OperatorStatementId for share;
    if found and (statement_run <> line.SettlementRunId or statement_version <> line.RunVersion
                  or statement_organization <> line.OrganizationId) then
        raise exception 'settlement line % cannot join statement % of another run, version or organization',
            line.SettlementLineId, line.OperatorStatementId;
    end if;
end;
$$;

-- A settlement line is written only for the run's current version and never into a run awaiting or past approval,
-- never moves to another run or version, keeps its figures (the only change is setting its statement once, to a
-- statement of its own run, version and organization), and is never deleted. Nothing changes once its version is
-- superseded or its run is approved.
-- Source: srs-08 §3.1, UP-CLR-08, UP-CLR-20; 08 §4.9 ("chỉ thêm, không sửa, không xóa"); UNI-64 Q2, Q3, Q12, Q13, Q14,
-- Q18, Q19.
create function unipass_settlement_line_lock()
returns trigger
language plpgsql
as $$
declare
    run_status varchar(20);
    run_version smallint;
begin
    if tg_op = 'INSERT' then
        select Status, RunVersion into run_status, run_version
          from tblSettlementRun where SettlementRunId = new.SettlementRunId for share;
        if not found then
            return new; -- the foreign key reports the missing run (Q17, F3)
        end if;
        if run_status in ('APPROVED', 'PAYOUT_IN_PROGRESS', 'CLOSED') then
            raise exception 'settlement line cannot be added to an approved run';
        end if;
        if run_status in ('PENDING_APPROVAL', 'LEVEL_1_APPROVED') then
            raise exception 'settlement line cannot be added to a run awaiting approval';
        end if;
        if new.RunVersion <> run_version then
            raise exception 'settlement line is for version % but the settlement run is at version %',
                new.RunVersion, run_version;
        end if;
        perform unipass_settlement_line_check_statement(new);
        return new;
    end if;

    if tg_op = 'UPDATE'
            and (new.SettlementRunId is distinct from old.SettlementRunId or new.RunVersion is distinct from old.RunVersion) then
        raise exception 'settlement line % cannot move to another run or version', old.SettlementLineId;
    end if;

    select Status, RunVersion into run_status, run_version
      from tblSettlementRun where SettlementRunId = old.SettlementRunId for share;

    if old.RunVersion < run_version then
        raise exception 'settlement line % belongs to an earlier run version and cannot be changed or deleted',
            old.SettlementLineId;
    end if;
    if run_status in ('APPROVED', 'PAYOUT_IN_PROGRESS', 'CLOSED') then
        raise exception 'settlement line % belongs to an approved run and cannot be changed or deleted',
            old.SettlementLineId;
    end if;

    if tg_op = 'DELETE' then
        raise exception 'settlement line % is append-only and cannot be deleted; recalculate a new run version instead',
            old.SettlementLineId;
    end if;
    if (to_jsonb(new) - 'operatorstatementid') is distinct from (to_jsonb(old) - 'operatorstatementid')
            or (old.OperatorStatementId is not null and new.OperatorStatementId is distinct from old.OperatorStatementId) then
        raise exception 'settlement line % keeps its figures; only its statement can be set, once', old.SettlementLineId;
    end if;
    perform unipass_settlement_line_check_statement(new);
    return new;
end;
$$;

create trigger TRG_tblSettlementLine_Lock
before insert or update or delete on tblSettlementLine
for each row
execute function unipass_settlement_line_lock();

-- The approval log is append-only: a decision is never changed or deleted.
-- Source: srs-08 §3.3 (Q97); 08 §4.12 "nhật ký duyệt"; UNI-64 Q16.
create function unipass_settlement_approval_append_only()
returns trigger
language plpgsql
as $$
begin
    raise exception 'settlement approval % is append-only and cannot be %', old.SettlementApprovalId,
        case tg_op when 'UPDATE' then 'changed' else 'deleted' end;
end;
$$;

create trigger TRG_tblSettlementApproval_AppendOnly
before update or delete on tblSettlementApproval
for each row
execute function unipass_settlement_approval_append_only();

-- 8. Twelfth role: the finance department approves step 2 together with the construction department when the run
-- has a subsidy. Source: 01 §7, srs-01 UP-IAM-15, Q93e (seeded like UNI-13: role in a migration).
insert into tblRole (RoleCode, RoleName, RoleScopeType, DataScope, IsSystemRole, CreatedBy, UpdatedBy)
values ('FINANCE_APPROVER', 'Sở Tài chính – cùng duyệt cấp 2 khi kỳ có trợ giá', 'GLOBAL', 'ALL', true,
        '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001');

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
join tblPermission p on p.PermissionCode in ('SETTLEMENT:READ', 'SETTLEMENT:APPROVE')
where r.RoleCode = 'FINANCE_APPROVER';
