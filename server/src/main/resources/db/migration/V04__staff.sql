-- Source: docs/database/01-iam-rbac.md §4.2 and §4.9.

create table tblStaff (
    StaffId uuid primary key references tblUserAccount (UserAccountId),
    OrganizationId integer not null references tblOrganization (OrganizationId),
    StaffCode varchar(30) not null,
    FullName varchar(150) not null,
    Email varchar,
    PhoneNumber varchar,
    JobTitle varchar(100),
    IsActive boolean not null,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblStaff_Code unique (StaffCode)
);

create index IX_tblStaff_Organization on tblStaff (OrganizationId);

create table tblUserRole (
    UserRoleId bigint generated always as identity primary key,
    UserAccountId uuid not null references tblUserAccount (UserAccountId),
    RoleId smallint not null references tblRole (RoleId),
    OrganizationId integer references tblOrganization (OrganizationId),
    ValidFrom timestamptz not null,
    ValidTo timestamptz,
    GrantedBy uuid not null references tblUserAccount (UserAccountId),
    Reason varchar(300),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1
);

create index IX_tblUserRole_User on tblUserRole (UserAccountId);
create index IX_tblUserRole_Role on tblUserRole (RoleId);
create index IX_tblUserRole_Organization on tblUserRole (OrganizationId);

create unique index UX_tblUserRole_Open
    on tblUserRole (UserAccountId, RoleId, coalesce(OrganizationId, 0))
    where ValidTo is null;

-- Source: docs/database/01-iam-rbac.md §4.9. An ORGANIZATION role needs an organization.
create function unipass_user_role_scope()
returns trigger
language plpgsql
as $$
declare
    scope_type varchar(15);
begin
    select RoleScopeType into scope_type from tblRole where RoleId = new.RoleId;
    if scope_type = 'ORGANIZATION' and new.OrganizationId is null then
        raise exception 'an organization role requires organizationid';
    end if;
    return new;
end;
$$;

create trigger TRG_tblUserRole_Scope
before insert or update on tblUserRole
for each row
execute function unipass_user_role_scope();
