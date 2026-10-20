-- P0 login additions and seed. Source: docs/database/01-iam-rbac.md §3, §4.1, §4.5, §5, §7;
-- docs/specs/kien/srs-01-dang-nhap.md §3.1, §3.3, UP-IAM-06, UP-IAM-15; .vibe/UNI-13/SPECS.md B1-B10, P2, P5, P6, P16, P17.
-- No password or password hash here (UP-IAM-17). Staff accounts are seeded by the API at startup.

create table tblMfaFactor (
    MfaFactorId uuid primary key,
    UserAccountId uuid not null,
    FactorType varchar(15) not null,
    SecretEnc bytea,
    Destination varchar(150),
    OtpHash varchar(255),
    OtpExpiresAt timestamptz,
    OtpFailedCount smallint not null default 0,
    IsVerified boolean not null default false,
    CreatedAt timestamptz not null default now(),
    CreatedBy uuid not null references tblUserAccount (UserAccountId),
    UpdatedAt timestamptz not null default now(),
    UpdatedBy uuid not null references tblUserAccount (UserAccountId),
    RowVersion integer not null default 1,
    constraint FK_tblMfaFactor_UserAccount foreign key (UserAccountId)
        references tblUserAccount (UserAccountId) on delete cascade,
    constraint CK_tblMfaFactor_FactorType check (FactorType in ('TOTP', 'SMS_OTP', 'EMAIL_OTP')),
    constraint CK_tblMfaFactor_Otp check (OtpHash is null or OtpExpiresAt is not null),
    -- Also serves as the index for FK_tblMfaFactor_UserAccount (leading column).
    constraint UX_tblMfaFactor_UserFactor unique (UserAccountId, FactorType)
);

-- Only a self-registered passenger waits in PENDING. Staff are seeded ACTIVE, SYSTEM is DISABLED (P17).
alter table tblUserAccount
    add constraint CK_tblUserAccount_UserType_Status check (Status <> 'PENDING' or UserType = 'PASSENGER');

-- SYSTEM account: fixed id so every CreatedBy is valid; it cannot sign in (01 §3, UP-IAM-06, P5).
insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy)
values ('00000000-0000-7000-8000-000000000001', 'SERVICE', 'system', null, 'DISABLED',
        '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001');

-- Five organizations (srs-01 §3.3, Q12, P2). Only operators take part in clearing (02 §4.1).
insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, CreatedBy, UpdatedBy)
values
    ('FMC', 'Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội', 'CLEARING_CENTER', false, true,
     '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'),
    ('SXD_HN', 'Sở Xây dựng thành phố Hà Nội', 'REGULATOR', false, true,
     '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'),
    ('STC_HN', 'Sở Tài chính thành phố Hà Nội', 'FINANCE_AUTHORITY', false, true,
     '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'),
    ('TRANSERCO', 'Tổng Công ty Vận tải Hà Nội', 'BUS_OPERATOR', true, true,
     '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'),
    ('HANOI_METRO', 'Công ty TNHH Một thành viên Đường sắt Hà Nội', 'METRO_OPERATOR', true, true,
     '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001');

-- Ten roles of 01 §7. OPERATOR_STAFF and OPERATOR_ACCOUNTANT need an organization (srs-01 §3.3).
insert into tblRole (RoleCode, RoleName, RoleScopeType, DataScope, IsSystemRole, CreatedBy, UpdatedBy)
select v.RoleCode, v.RoleName, v.RoleScopeType, v.DataScope, true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
  from (values
    ('SYS_ADMIN', 'Quản trị hệ thống', 'GLOBAL', 'ALL'),
    ('PASSENGER', 'Hành khách', 'GLOBAL', 'OWN_RECORDS'),
    ('OPERATOR_STAFF', 'Nhân viên quầy/ga', 'ORGANIZATION', 'OWN_ORGANIZATION'),
    ('OPERATOR_ACCOUNTANT', 'Kế toán nhà vận hành', 'ORGANIZATION', 'OWN_ORGANIZATION'),
    ('CLEARING_OPERATOR', 'Trung tâm QL&ĐH – lập bù trừ (maker)', 'GLOBAL', 'ALL'),
    ('CLEARING_APPROVER', 'Trung tâm QL&ĐH – duyệt bước 1', 'GLOBAL', 'ALL'),
    ('REGULATOR_APPROVER', 'Sở Xây dựng – duyệt bước 2, giám sát', 'GLOBAL', 'ALL'),
    ('FINANCE_VIEWER', 'Sở Tài chính – xem trợ giá', 'GLOBAL', 'ALL'),
    ('SUPPORT_AGENT', 'Chăm sóc khách hàng', 'GLOBAL', 'ALL'),
    ('AUDITOR', 'Kiểm toán', 'GLOBAL', 'ALL')
  ) as v (RoleCode, RoleName, RoleScopeType, DataScope);

-- Fifteen permissions: 01 §7 matrix plus USER_ROLE:ASSIGN (Q22) and SUBSIDY:READ (P6).
insert into tblPermission (PermissionCode, ResourceCode, ActionCode, IsSensitive, CreatedBy, UpdatedBy)
select v.PermissionCode, split_part(v.PermissionCode, ':', 1), split_part(v.PermissionCode, ':', 2), v.IsSensitive,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
  from (values
    ('TICKET:PURCHASE', false),
    ('TICKET:SELL_COUNTER', false),
    ('WALLET:TOPUP', false),
    ('RIDE:READ_OWN', false),
    ('RIDE:READ', false),
    ('ENTITLEMENT:REVIEW', false),
    ('SETTLEMENT:RUN', false),
    ('SETTLEMENT:READ', false),
    ('STATEMENT:CONFIRM', false),
    ('SETTLEMENT:APPROVE', true),
    ('FAREPOLICY:MANAGE', true),
    ('DISPUTE:RESOLVE', false),
    ('AUDIT:READ', false),
    ('USER_ROLE:ASSIGN', true),
    ('SUBSIDY:READ', false)
  ) as v (PermissionCode, IsSensitive);

-- Role-permission matrix of 01 §7 plus P6. SYS_ADMIN has no money approval (UP-IAM-15).
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
  from (values
    ('SYS_ADMIN', 'USER_ROLE:ASSIGN'),
    ('PASSENGER', 'TICKET:PURCHASE'),
    ('PASSENGER', 'WALLET:TOPUP'),
    ('PASSENGER', 'RIDE:READ_OWN'),
    ('OPERATOR_STAFF', 'TICKET:PURCHASE'),
    ('OPERATOR_STAFF', 'TICKET:SELL_COUNTER'),
    ('OPERATOR_STAFF', 'WALLET:TOPUP'),
    ('OPERATOR_ACCOUNTANT', 'RIDE:READ'),
    ('OPERATOR_ACCOUNTANT', 'SETTLEMENT:READ'),
    ('OPERATOR_ACCOUNTANT', 'STATEMENT:CONFIRM'),
    ('CLEARING_OPERATOR', 'RIDE:READ'),
    ('CLEARING_OPERATOR', 'SETTLEMENT:RUN'),
    ('CLEARING_OPERATOR', 'SETTLEMENT:READ'),
    ('CLEARING_APPROVER', 'RIDE:READ'),
    ('CLEARING_APPROVER', 'SETTLEMENT:READ'),
    ('CLEARING_APPROVER', 'SETTLEMENT:APPROVE'),
    ('REGULATOR_APPROVER', 'RIDE:READ'),
    ('REGULATOR_APPROVER', 'SETTLEMENT:READ'),
    ('REGULATOR_APPROVER', 'SETTLEMENT:APPROVE'),
    ('REGULATOR_APPROVER', 'FAREPOLICY:MANAGE'),
    ('FINANCE_VIEWER', 'SUBSIDY:READ'),
    ('FINANCE_VIEWER', 'SETTLEMENT:READ'),
    ('SUPPORT_AGENT', 'RIDE:READ'),
    ('SUPPORT_AGENT', 'ENTITLEMENT:REVIEW'),
    ('SUPPORT_AGENT', 'DISPUTE:RESOLVE'),
    ('AUDITOR', 'RIDE:READ'),
    ('AUDITOR', 'SETTLEMENT:READ'),
    ('AUDITOR', 'AUDIT:READ')
  ) as v (RoleCode, PermissionCode)
  join tblRole r on r.RoleCode = v.RoleCode
  join tblPermission p on p.PermissionCode = v.PermissionCode;
