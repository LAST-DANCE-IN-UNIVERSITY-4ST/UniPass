-- UNI-88: a settlement run can be voided from any status; VOID is final. Source: .vibe/UNI-88/SPECS.md Q1, Q7, Q10;
-- V20__clearing_approval.sql §7 (the lock this file replaces).
-- Nothing is deleted: the statements, lines, approvals and files of a voided run stay as audit evidence.

-- A run is never lowered in version. While it awaits approval its figures do not change. An approved run keeps its
-- figures and is not deleted; its status moves on to payout and close, or to VOID. A VOID run does not change at all.
-- Source: UNI-88 Q1, Q10; V20 unipass_settlement_run_lock.
create or replace function unipass_settlement_run_lock()
returns trigger
language plpgsql
as $$
declare
    changeable text[] := array['status', 'notes', 'updatedat', 'updatedby', 'rowversion'];
begin
    if tg_op = 'UPDATE' and old.Status = 'VOID' then
        raise exception 'settlement run % is void and cannot change', old.RunNo;
    end if;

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
            and (old.Status, new.Status) not in (('APPROVED', 'PAYOUT_IN_PROGRESS'), ('PAYOUT_IN_PROGRESS', 'CLOSED'))
            and new.Status <> 'VOID' then
        raise exception 'settlement run % cannot move from % to %', old.RunNo, old.Status, new.Status;
    end if;
    return new;
end;
$$;

-- Permission to void a run, held by the maker role. Sensitive like SETTLEMENT:APPROVE. Source: UNI-88 Q7;
-- pattern of V32__identity_review_permission_split.sql.
insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select 'SETTLEMENT:VOID', 'SETTLEMENT', 'VOID', true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
where not exists (select 1 from tblPermission where PermissionCode = 'SETTLEMENT:VOID');

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'CLEARING_OPERATOR'
  and p.PermissionCode = 'SETTLEMENT:VOID'
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );
