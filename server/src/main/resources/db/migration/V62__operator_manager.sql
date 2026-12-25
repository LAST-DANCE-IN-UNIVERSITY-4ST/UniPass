-- Operators have one manager role scoped to the account's own organization.
insert into tblRole (RoleCode, RoleName, RoleScopeType, DataScope, IsSystemRole, CreatedBy, UpdatedBy)
values ('OPERATOR_MANAGER', 'Quản lý vận hành', 'ORGANIZATION', 'OWN_ORGANIZATION', true,
        '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001')
on conflict (RoleCode) do nothing;

-- Gate staff retain operational permissions only, including on installations with a local dashboard grant.
delete from tblRolePermission rp
using tblRole r, tblPermission p
where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  and r.RoleCode = 'OPERATOR_STAFF' and p.PermissionCode = 'RIDE:READ';

-- Managers can perform every staff task and read dashboard statistics.
insert into tblRolePermission (RoleId, PermissionId)
select manager.RoleId, p.PermissionId
from tblRole manager
cross join tblPermission p
where manager.RoleCode = 'OPERATOR_MANAGER'
  and p.DeletedAt is null
  and (p.PermissionCode = 'RIDE:READ' or p.PermissionId in (
      select rp.PermissionId
      from tblRolePermission rp
      join tblRole staff on staff.RoleId = rp.RoleId
      where staff.RoleCode = 'OPERATOR_STAFF' and rp.DeletedAt is null
  ))
on conflict (RoleId, PermissionId) do nothing;
