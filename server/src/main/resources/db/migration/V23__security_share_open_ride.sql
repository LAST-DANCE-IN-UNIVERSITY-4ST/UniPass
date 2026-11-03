-- UNI-100 security / clearing integrity follow-up.
-- Sources: docs/database/07-afc-events-rides.md (one OPEN ride per medium);
-- docs/database/02-organization-network.md §4.5 (ShareRatio sum = 1);
-- docs/database/01-iam-rbac.md (FRAUD:VIEW staff); docs/database/03 §4.4 RequiresEvidence.

-- 1. At most one OPEN ride per fare medium (blocks concurrent double hold).
create unique index UX_tblRide_OneOpenPerMedium
    on tblRide (FareMediumId)
    where Status = 'OPEN';

-- 2. Deferred ShareRatio sum = 1 per route on each ValidFrom sample day (§4.5).
create or replace function unipass_route_operator_share_sum()
returns trigger
language plpgsql
as $$
declare
    v_route integer;
    v_day date;
    v_sum numeric(6, 4);
begin
    v_route := coalesce(new.RouteId, old.RouteId);
    if not exists (select 1 from tblRouteOperator where RouteId = v_route) then
        return coalesce(new, old);
    end if;
    for v_day in
        select distinct ValidFrom from tblRouteOperator where RouteId = v_route
    loop
        select coalesce(sum(ShareRatio), 0) into v_sum
        from tblRouteOperator
        where RouteId = v_route
          and ValidFrom <= v_day
          and (ValidTo is null or ValidTo >= v_day);
        if v_sum <> 1 then
            raise exception
                'CK_tblRouteOperator_ShareSum: RouteId=% day=% ShareRatio sum must be 1, got %',
                v_route, v_day, v_sum;
        end if;
    end loop;
    return coalesce(new, old);
end;
$$;

create constraint trigger TRG_tblRouteOperator_ShareSum
    after insert or update or delete on tblRouteOperator
    deferrable initially deferred
    for each row
    execute function unipass_route_operator_share_sum();

-- 3. Staff-only fraud list permission (not granted to PASSENGER).
insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select 'FRAUD:VIEW', 'FRAUD', 'VIEW', true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
where not exists (select 1 from tblPermission where PermissionCode = 'FRAUD:VIEW');

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from (values
    ('SUPPORT_AGENT'),
    ('AUDITOR'),
    ('REGULATOR_APPROVER'),
    ('CLEARING_APPROVER')
) as v (RoleCode)
join tblRole r on r.RoleCode = v.RoleCode
join tblPermission p on p.PermissionCode = 'FRAUD:VIEW'
where not exists (
    select 1 from tblRolePermission rp
    where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
);

-- 4. Evidence required for non-DOB concession types already seeded.
update tblEntitlementType
set RequiresEvidence = true,
    UpdatedAt = now(),
    UpdatedBy = '00000000-0000-7000-8000-000000000001'
where EntitlementCode in ('FREE_POOR', 'PRIORITY_STUDENT', 'FREE_DISABLED', 'FREE_MERIT', 'PRIORITY_IZ_WORKER')
  and RequiresEvidence = false;
