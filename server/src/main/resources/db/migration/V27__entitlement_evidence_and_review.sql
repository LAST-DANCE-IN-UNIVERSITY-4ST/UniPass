-- UNI-102: entitlement evidence table (P0 via SPECS Q3 b) + SYS_ADMIN gets ENTITLEMENT:REVIEW (Q7 c).
-- Source: docs/database/03-passenger-identity-entitlement.md §4.6; .vibe/UNI-102/SPECS.md Q3 b, Q7 c.

create table tblEntitlementEvidence (
    EvidenceId bigint generated always as identity primary key,
    PassengerEntitlementId uuid not null references tblPassengerEntitlement (PassengerEntitlementId),
    DocumentType varchar(30) not null,
    StorageKey varchar(300) not null,
    Sha256 char(64) not null,
    UploadedAt timestamptz not null,
    RetentionUntil date,
    CreatedAt timestamptz not null default now()
);

create index IX_tblEntitlementEvidence_Entitlement on tblEntitlementEvidence (PassengerEntitlementId);

insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from tblRole r
cross join tblPermission p
where r.RoleCode = 'SYS_ADMIN'
  and p.PermissionCode = 'ENTITLEMENT:REVIEW'
  and not exists (
      select 1 from tblRolePermission rp
      where rp.RoleId = r.RoleId and rp.PermissionId = p.PermissionId
  );
