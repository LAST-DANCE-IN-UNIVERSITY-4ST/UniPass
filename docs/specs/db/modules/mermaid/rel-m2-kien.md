| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblUserAccount | tblUserAccount | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblUserAccount | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblStaff | StaffId | 1 - 0..* | có |
| tblOrganization | tblStaff | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblStaff | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblStaff | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRole | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblRole | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPermission | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblPermission | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblRole | tblRolePermission | RoleId | 1 - 0..* | có |
| tblPermission | tblRolePermission | PermissionId | 1 - 0..* | có |
| tblUserAccount | tblUserRole | UserAccountId | 1 - 0..* | có |
| tblRole | tblUserRole | RoleId | 1 - 0..* | có |
| tblOrganization | tblUserRole | OrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblUserRole | GrantedBy | 1 - 0..* | có |
| tblUserAccount | tblUserRole | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblUserRole | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMfaFactor | UserAccountId | 1 - 0..* | có |
| tblUserAccount | tblMfaFactor | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblMfaFactor | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserSession | tblUserSession_ATTRIBUTES | SESSION_PRIMARY_ID | 1 - 0..* | có |
| tblSettlementRun | tblSettlementRun | AdjustsRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblSettlementRun | CalculatedBy | 1 - 0..* | có |
| tblUserAccount | tblSettlementRun | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblSettlementRun | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblSettlementRun | tblSettlementLine | SettlementRunId | 1 - 0..* | có |
| tblOperatorStatement | tblSettlementLine | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblSettlementLine | OrganizationId | 1 - 0..* | có |
| tblRoute | tblSettlementLine | RouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassAllocation | tblSettlementLine | SourcePassAllocationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblSettlementRun | tblOperatorStatement | SettlementRunId | 1 - 0..* | có |
| tblOrganization | tblOperatorStatement | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblOperatorStatement | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblOperatorStatement | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblOperatorStatement | ConfirmedBy | 1 - 0..*, khóa ngoại có thể trống | có |
| tblSettlementRun | tblSettlementApproval | SettlementRunId | 1 - 0..* | có |
| tblApprovalPolicy | tblSettlementApproval | StepNo | 1 - 0..* | có |
| tblUserAccount | tblSettlementApproval | DecidedBy | 1 - 0..* | có |
| tblApprovalPolicy | tblSettlementApproval | ApprovalPolicyId | 1 - 0..* | có |
| tblUserAccount | tblApprovalPolicy | CreatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblUserAccount | tblApprovalPolicy | UpdatedBy | 1 - 0..* | không (cột kiểm toán, giải thích trong văn bản) |
| tblOperatorStatement | tblStatementEvidence | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblStatementEvidence | UploadedBy | 1 - 0..* | có |
| tblSettlementRun | tblStatementEvidence | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblSettlementApproval | tblStatementEvidence | SettlementApprovalId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblNotificationTemplate | tblNotification | NotificationTemplateId | 1 - 0..* | có |
| tblPassenger | tblNotification | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblNotification | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblNotificationPreference | PassengerId | 1 - 0..* | có |
