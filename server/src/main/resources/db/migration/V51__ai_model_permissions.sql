-- UNI-91 part 3 (Q41): the "Mô hình AI" admin screen reads the journey-ranking model card (AI:READ) and retrains it (AI:MANAGE).
-- Both go to SYS_ADMIN only. Data rows, no table change. Source: .vibe/UNI-91 SPECS 1.32, Q41; V25 (same pattern).

insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select v.PermissionCode, split_part(v.PermissionCode, ':', 1), split_part(v.PermissionCode, ':', 2), false,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values ('AI:READ'), ('AI:MANAGE')) as v (PermissionCode)
where not exists (select 1 from tblPermission p where p.PermissionCode = v.PermissionCode);

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'SYS_ADMIN'
  and p.PermissionCode in ('AI:READ', 'AI:MANAGE')
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );
