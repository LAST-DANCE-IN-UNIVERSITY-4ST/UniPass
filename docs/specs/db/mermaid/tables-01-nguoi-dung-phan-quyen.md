| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblUserAccount | Tài khoản đăng nhập của mọi người dùng, gồm hành khách và nhân viên. | UserAccountId | LoginIdentifier | 15 |
| tblRole | Danh mục vai trò, ví dụ hành khách, nhân viên quầy, kế toán nhà vận hành. | RoleId | RoleCode | 12 |
| tblPermission | Danh mục quyền, mỗi quyền là một việc được phép làm. | PermissionId | PermissionCode | 11 |
| tblRolePermission | Nối vai trò với các quyền của vai trò đó. | RoleId, PermissionId | không có | 3 |
| tblUserRole | Nối tài khoản với các vai trò được gán. | UserRoleId | không có | 13 |
| tblStaff | Hồ sơ nhân viên: tổ chức công tác, họ tên, email và trạng thái. | StaffId | StaffCode | 13 |
| tblMfaFactor | Yếu tố xác thực hai lớp của một tài khoản. | MfaFactorId | không có | 18 |
| tblOrganization | Tổ chức: nhà vận hành, trung tâm điều hành và các cơ quan duyệt, có thể lồng nhau. | OrganizationId | OrganizationCode | 13 |
