-- UNI-73: align the clearing module with docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md (decisions of §13.1).
-- 1. Statement AUTO_CONFIRMED (an unanswered statement counts as confirmed after the deadline).
-- 2. One evidence table for statements and for approver decisions; more file types (DOCX, XLSX, CSV).
-- 3. The level-2 authority is the Department of Transport (Sở Giao thông Vận tải): organization code SXD becomes SGTVT.
-- Nothing is dropped, renamed or moved: tables and columns keep their names. Source: .vibe/UNI-73/SPECS.md Q1, Q2, Q4, Q5;
-- docs/database/08-revenue-clearing.md §9 (Nhật ký thay đổi thiết kế).

-- 1. AUTO_CONFIRMED. The confirming account is SYSTEM (Q2 (b) A), so ConfirmedBy and ConfirmedAt stay required.
alter table tblOperatorStatement drop constraint CK_tblOperatorStatement_Status;
alter table tblOperatorStatement add constraint CK_tblOperatorStatement_Status check (Status in (
    'DRAFT', 'CONFIRMED', 'AUTO_CONFIRMED', 'DISPUTED', 'SUPERSEDED', 'FINAL', 'PAYOUT_SCHEDULED', 'PAID', 'PARTIALLY_PAID'
));

alter table tblOperatorStatement drop constraint CK_tblOperatorStatement_Confirmed;
alter table tblOperatorStatement add constraint CK_tblOperatorStatement_Confirmed check (
    Status not in ('CONFIRMED', 'AUTO_CONFIRMED', 'DISPUTED') or (ConfirmedBy is not null and ConfirmedAt is not null)
);

-- Same lock as V20, plus AUTO_CONFIRMED → FINAL when the run is approved. A statement of a run that is not approved
-- still changes only its decision columns, so DRAFT → AUTO_CONFIRMED is allowed there.
-- Source: srs-08 §3.3 (UNI-73: AUTO_CONFIRMED counts as confirmed), UP-CLR-08, UP-CLR-20; 08 §4.10.
create or replace function unipass_operator_statement_lock()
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
                and (old.Status, new.Status) not in (('CONFIRMED', 'FINAL'), ('AUTO_CONFIRMED', 'FINAL'),
                                                     ('FINAL', 'PAYOUT_SCHEDULED'), ('PAYOUT_SCHEDULED', 'PAID'),
                                                     ('PAYOUT_SCHEDULED', 'PARTIALLY_PAID')) then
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

-- 2. One evidence table. A file belongs to a statement (operator dispute or confirm) or to a run (an approver's file,
-- uploaded before the decision and linked to the decision row once it is made). ContentType widens to varchar(100):
-- the DOCX type name is 71 characters (Q5 A).
alter table tblStatementEvidence
    alter column OperatorStatementId drop not null,
    alter column ContentType type varchar(100),
    add column SettlementRunId uuid references tblSettlementRun (SettlementRunId) on delete restrict,
    add column SettlementApprovalId bigint references tblSettlementApproval (SettlementApprovalId) on delete restrict;

alter table tblStatementEvidence drop constraint CK_tblStatementEvidence_ContentType;
alter table tblStatementEvidence add constraint CK_tblStatementEvidence_ContentType check (
    ContentType in ('application/pdf', 'image/png', 'image/jpeg', 'text/csv', 'application/vnd.ms-excel',
                    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
                    'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet')
);

-- Exactly one owner: a statement or a run. A decision link is only for a run file.
alter table tblStatementEvidence add constraint CK_tblStatementEvidence_Owner check (
    (OperatorStatementId is not null) <> (SettlementRunId is not null)
);
alter table tblStatementEvidence add constraint CK_tblStatementEvidence_Decision check (
    SettlementApprovalId is null or SettlementRunId is not null
);

-- Every new foreign key has an index.
create index IX_tblStatementEvidence_Run on tblStatementEvidence (SettlementRunId);
create index IX_tblStatementEvidence_Approval on tblStatementEvidence (SettlementApprovalId);

-- A file linked to a decision is final: it is never changed or deleted, and the link is set once, to a decision of its
-- own run. Source: srs-08 UP-CLR-29; docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §7 bước 3, §3 nguyên tắc 8.
create function unipass_statement_evidence_lock()
returns trigger
language plpgsql
as $$
declare
    approval_run uuid;
begin
    if tg_op = 'DELETE' then
        if old.SettlementApprovalId is not null then
            raise exception 'evidence % is linked to a decision and cannot be deleted', old.StatementEvidenceId;
        end if;
        return old;
    end if;

    if (to_jsonb(new) - 'settlementapprovalid') is distinct from (to_jsonb(old) - 'settlementapprovalid')
            or (old.SettlementApprovalId is not null and new.SettlementApprovalId is distinct from old.SettlementApprovalId) then
        raise exception 'evidence % cannot be changed; only its decision link can be set, once', old.StatementEvidenceId;
    end if;
    if new.SettlementApprovalId is not null then
        select SettlementRunId into approval_run from tblSettlementApproval
         where SettlementApprovalId = new.SettlementApprovalId;
        if approval_run is distinct from new.SettlementRunId then
            raise exception 'evidence % cannot be linked to a decision of another run', old.StatementEvidenceId;
        end if;
    end if;
    return new;
end;
$$;

create trigger TRG_tblStatementEvidence_Lock
before update or delete on tblStatementEvidence
for each row
execute function unipass_statement_evidence_lock();

-- 3. The level-2 authority is the Department of Transport. Organization code SXD becomes SGTVT, and the seeded staff
-- accounts follow (staff code, login e-mail, OTP destination, full name). New databases get SGTVT staff from
-- StaffSeeder; existing databases are updated here. Source: .vibe/UNI-73/SPECS.md Q1 (B).
update tblOrganization
   set OrganizationCode = 'SGTVT', OrganizationName = 'Sở Giao thông Vận tải thành phố Hà Nội'
 where OrganizationCode = 'SXD';

update tblRole
   set RoleName = 'Sở Giao thông Vận tải – duyệt bước 2, giám sát'
 where RoleCode = 'REGULATOR_APPROVER';

update tblStaff
   set StaffCode = replace(StaffCode, 'SXD-', 'SGTVT-'),
       FullName = replace(FullName, 'Sở Xây dựng', 'Sở Giao thông Vận tải'),
       Email = replace(Email, 'sxd.', 'sgtvt.')
 where StaffCode like 'SXD-%';

update tblUserAccount
   set LoginIdentifier = replace(LoginIdentifier::text, 'sxd.', 'sgtvt.')
 where LoginIdentifier::text like 'sxd.%';

update tblMfaFactor
   set Destination = replace(Destination, 'sxd.', 'sgtvt.')
 where Destination like 'sxd.%';
