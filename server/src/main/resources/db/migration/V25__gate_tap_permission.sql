-- UNI-100 REVIEW-2 R2 / Q5 a: POST /taps is staff gate only (not passenger).
-- Permission GATE:TAP for OPERATOR_STAFF (demo /gate). Source: SPECS Q5 a; REVIEW.md F6.

insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select 'GATE:TAP', 'GATE', 'TAP', false,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
where not exists (select 1 from tblPermission where PermissionCode = 'GATE:TAP');

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'OPERATOR_STAFF'
  and p.PermissionCode = 'GATE:TAP'
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );
