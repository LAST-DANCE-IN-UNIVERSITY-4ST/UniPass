-- System administrators can read network-wide dashboard statistics (docs/database/01-iam-rbac.md §7).
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
join tblPermission p on p.PermissionCode = 'RIDE:READ'
where r.RoleCode = 'SYS_ADMIN'
on conflict (RoleId, PermissionId) do nothing;
