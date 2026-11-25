| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblRole | tblRolePermission | RoleId | 1 - 0..* |
| tblPermission | tblRolePermission | PermissionId | 1 - 0..* |
| tblUserAccount | tblUserRole | UserAccountId | 1 - 0..* |
| tblRole | tblUserRole | RoleId | 1 - 0..* |
| tblOrganization | tblUserRole | OrganizationId | 1 - 0..*, khóa ngoại có thể trống |
| tblUserAccount | tblUserRole | GrantedBy | 1 - 0..* |
| tblUserAccount | tblStaff | StaffId | 1 - 0..* |
| tblOrganization | tblStaff | OrganizationId | 1 - 0..* |
| tblUserAccount | tblMfaFactor | UserAccountId | 1 - 0..* |
| tblOrganization | tblOrganization | ParentOrganizationId | 1 - 0..*, khóa ngoại có thể trống |
