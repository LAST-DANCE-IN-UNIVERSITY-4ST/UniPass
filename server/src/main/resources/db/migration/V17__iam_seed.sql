-- UNI-13 seed: SYSTEM account, roles, permissions, role-permission matrix, organizations.
-- Source: docs/database/01-iam-rbac.md §3, §7; docs/specs/kien/srs-01-dang-nhap.md §3.3; .vibe/UNI-13/SPECS.md Q58, Q59b, Q69, Q76.
-- Staff accounts are created by StaffSeeder, because their email and password come from .env (srs-01 UP-IAM-17).

-- SYSTEM fills CreatedBy for jobs and seeds. It cannot log in. Source: 01 §3, srs-01 UP-IAM-06, Q69.
insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy)
values ('00000000-0000-7000-8000-000000000001', 'SERVICE', 'system', null, 'DISABLED',
        '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001');

-- Eleven roles: 01 §7 plus ORG_ADMIN. RoleScopeType from srs-01 §3.3, DataScope from 01 §7.
insert into tblRole (RoleCode, RoleName, RoleScopeType, DataScope, IsSystemRole, CreatedBy, UpdatedBy)
select v.RoleCode, v.RoleName, v.RoleScopeType, v.DataScope, true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('SYS_ADMIN', 'Quản trị hệ thống', 'GLOBAL', 'ALL'),
    ('ORG_ADMIN', 'Quản trị tài khoản của một tổ chức', 'ORGANIZATION', 'OWN_ORGANIZATION'),
    ('PASSENGER', 'Hành khách', 'GLOBAL', 'OWN_RECORDS'),
    ('OPERATOR_STAFF', 'Nhân viên quầy/ga', 'ORGANIZATION', 'OWN_ORGANIZATION'),
    ('OPERATOR_ACCOUNTANT', 'Kế toán nhà vận hành', 'ORGANIZATION', 'OWN_ORGANIZATION'),
    ('CLEARING_OPERATOR', 'Trung tâm QL&ĐH – lập bù trừ (maker)', 'GLOBAL', 'ALL'),
    ('CLEARING_APPROVER', 'Trung tâm QL&ĐH – duyệt bước 1', 'GLOBAL', 'ALL'),
    ('REGULATOR_APPROVER', 'Sở Xây dựng – duyệt bước 2, giám sát', 'GLOBAL', 'ALL'),
    ('FINANCE_VIEWER', 'Sở Tài chính', 'GLOBAL', 'ALL'),
    ('SUPPORT_AGENT', 'Chăm sóc khách hàng', 'GLOBAL', 'ALL'),
    ('AUDITOR', 'Kiểm toán', 'GLOBAL', 'ALL')
) as v (RoleCode, RoleName, RoleScopeType, DataScope);

-- Seventeen permissions: thirteen in the 01 §7 matrix plus four account-admin permissions.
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
    ('STAFF:READ', false),
    ('STAFF:CREATE', false),
    ('STAFF:UPDATE', false),
    ('USER_ROLE:ASSIGN', false)
) as v (PermissionCode, IsSensitive);

-- Role-permission matrix of 01 §7 ("org" and ✔ both grant the permission; DataScope limits the rows).
-- FINANCE_VIEWER gets SETTLEMENT:READ (Q76). SYS_ADMIN and ORG_ADMIN hold no money permission (Q37).
insert into tblRolePermission (RoleId, PermissionId)
select r.RoleId, p.PermissionId
from (values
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
    ('SUPPORT_AGENT', 'RIDE:READ'),
    ('SUPPORT_AGENT', 'ENTITLEMENT:REVIEW'),
    ('SUPPORT_AGENT', 'DISPUTE:RESOLVE'),
    ('AUDITOR', 'RIDE:READ'),
    ('AUDITOR', 'SETTLEMENT:READ'),
    ('AUDITOR', 'AUDIT:READ'),
    ('FINANCE_VIEWER', 'SETTLEMENT:READ'),
    ('SYS_ADMIN', 'STAFF:READ'),
    ('SYS_ADMIN', 'STAFF:CREATE'),
    ('SYS_ADMIN', 'STAFF:UPDATE'),
    ('SYS_ADMIN', 'USER_ROLE:ASSIGN'),
    ('ORG_ADMIN', 'STAFF:READ'),
    ('ORG_ADMIN', 'STAFF:CREATE'),
    ('ORG_ADMIN', 'STAFF:UPDATE'),
    ('ORG_ADMIN', 'USER_ROLE:ASSIGN')
) as v (RoleCode, PermissionCode)
join tblRole r on r.RoleCode = v.RoleCode
join tblPermission p on p.PermissionCode = v.PermissionCode;

-- Five organizations of srs-01 §3.3. Codes from Q58, official names from Q59b (3).
-- Only the operators take part in settlement. Source: 02 §4.1.
insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, CreatedBy, UpdatedBy)
select v.OrganizationCode, v.OrganizationName, v.OrganizationType, v.IsSettlementParty, true,
       '00000000-0000-7000-8000-000000000001', '00000000-0000-7000-8000-000000000001'
from (values
    ('FMC', 'Trung tâm Quản lý và Điều hành giao thông thành phố Hà Nội', 'CLEARING_CENTER', false),
    ('SXD', 'Sở Xây dựng thành phố Hà Nội', 'REGULATOR', false),
    ('STC', 'Sở Tài chính thành phố Hà Nội', 'FINANCE_AUTHORITY', false),
    ('TRANSERCO', 'Tổng Công ty Vận tải Hà Nội (Transerco)', 'BUS_OPERATOR', true),
    ('METRO', 'Công ty TNHH MTV Đường sắt Hà Nội (Hanoi Metro)', 'METRO_OPERATOR', true)
) as v (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty);
