-- P0 login tables. Source: docs/database/01-iam-rbac.md §4.1, §4.6, §4.7, §4.8.
-- tblStaff and tblUserRole are created after tblOrganization.

create table tblUserAccount (
    UserAccountId uuid primary key,
    UserType varchar(10) not null,
    LoginIdentifier citext not null,
    PasswordHash varchar(255),
    Status varchar(15) not null,
    FailedLoginCount smallint not null default 0,
    LockedUntil timestamptz,
    LastLoginAt timestamptz,
    PasswordChangedAt timestamptz,
    MustChangePassword boolean not null default false,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null,
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null,
    RowVersion integer not null default 1,
    constraint CK_tblUserAccount_UserType check (UserType in ('STAFF', 'PASSENGER', 'SERVICE')),
    constraint CK_tblUserAccount_Status check (Status in ('PENDING', 'ACTIVE', 'LOCKED', 'DISABLED')),
    constraint FK_tblUserAccount_CreatedBy foreign key (CreatedBy) references tblUserAccount (UserAccountId) deferrable initially deferred,
    constraint FK_tblUserAccount_UpdatedBy foreign key (UpdatedBy) references tblUserAccount (UserAccountId) deferrable initially deferred
);

create unique index UX_tblUserAccount_LoginIdentifier on tblUserAccount (LoginIdentifier);

create table tblRole (
    RoleId smallint generated always as identity primary key,
    RoleCode varchar(50) not null,
    RoleName varchar(150) not null,
    RoleScopeType varchar(15) not null,
    DataScope varchar(20) not null,
    IsSystemRole boolean not null,
    PermissionsUpdatedAt timestamptz not null default now(),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint CK_tblRole_Scope check (RoleScopeType in ('GLOBAL', 'ORGANIZATION')),
    constraint CK_tblRole_DataScope check (DataScope in ('ALL', 'OWN_ORGANIZATION', 'OWN_RECORDS')),
    constraint UX_tblRole_RoleCode unique (RoleCode)
);

create table tblPermission (
    PermissionId smallint generated always as identity primary key,
    PermissionCode varchar(80) not null,
    ResourceCode varchar(50) not null,
    ActionCode varchar(30) not null,
    IsSensitive boolean not null,
    Description varchar(300),
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint UX_tblPermission_Code unique (PermissionCode)
);

create table tblRolePermission (
    RoleId smallint not null references tblRole (RoleId),
    PermissionId smallint not null references tblPermission (PermissionId),
    GrantedAt timestamptz not null default now(),
    primary key (RoleId, PermissionId)
);

create index IX_tblRolePermission_Permission on tblRolePermission (PermissionId, RoleId);
