-- V62 copied the operator staff grants. Managers only use the dashboard and fraud review.
delete from tblRolePermission rp
using tblRole r, tblPermission p
where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  and r.RoleCode = 'OPERATOR_MANAGER'
  and p.PermissionCode not in ('RIDE:READ', 'AI:FRAUD_REVIEW');

-- Keep both features available even if the staff role was customized before V62.
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
join tblPermission p on p.PermissionCode in ('RIDE:READ', 'AI:FRAUD_REVIEW')
where r.RoleCode = 'OPERATOR_MANAGER' and p.DeletedAt is null
on conflict (RoleId, PermissionId) do nothing;
