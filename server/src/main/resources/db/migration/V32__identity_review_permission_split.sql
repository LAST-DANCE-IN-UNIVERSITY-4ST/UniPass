-- Split identity review from entitlement evidence review.
-- IDENTITY:REVIEW → OPERATOR_STAFF (quầy/ga). ENTITLEMENT:REVIEW stays on SUPPORT_AGENT only (FMC-005, one account).
-- Remove ENTITLEMENT:REVIEW from SYS_ADMIN (added in V27 for demo convenience).

insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select 'IDENTITY:REVIEW', 'IDENTITY', 'REVIEW', false,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
where not exists (select 1 from tblPermission where PermissionCode = 'IDENTITY:REVIEW');

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'OPERATOR_STAFF'
  and p.PermissionCode = 'IDENTITY:REVIEW'
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );

delete from tblRolePermission rp
using tblRole r, tblPermission p
where rp.RoleId = r.RoleId
  and rp.PermissionId = p.PermissionId
  and r.RoleCode = 'SYS_ADMIN'
  and p.PermissionCode = 'ENTITLEMENT:REVIEW';
