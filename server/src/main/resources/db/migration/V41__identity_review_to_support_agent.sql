-- Move IDENTITY:REVIEW from OPERATOR_STAFF (gate/counter) to SUPPORT_AGENT (FMC care),
-- same ownership as ENTITLEMENT:REVIEW.

delete from tblRolePermission rp
using tblRole r, tblPermission p
where rp.RoleId = r.RoleId
  and rp.PermissionId = p.PermissionId
  and r.RoleCode = 'OPERATOR_STAFF'
  and p.PermissionCode = 'IDENTITY:REVIEW';

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'SUPPORT_AGENT'
  and p.PermissionCode = 'IDENTITY:REVIEW'
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );
