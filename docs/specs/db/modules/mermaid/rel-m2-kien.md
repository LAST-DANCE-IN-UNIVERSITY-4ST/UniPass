| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ | Vẽ trên sơ đồ |
|---|---|---|---|---|
| tblUserAccount | tblUserAccount | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblUserAccount | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblStaff | StaffId | 1 - 0..* | có |
| tblOrganization | tblStaff | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblStaff | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblStaff | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRole | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblRole | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPermission | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblPermission | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblRole | tblRolePermission | RoleId | 1 - 0..* | có |
| tblPermission | tblRolePermission | PermissionId | 1 - 0..* | có |
| tblUserAccount | tblUserRole | UserAccountId | 1 - 0..* | có |
| tblRole | tblUserRole | RoleId | 1 - 0..* | có |
| tblOrganization | tblUserRole | OrganizationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblUserRole | GrantedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblUserRole | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblUserRole | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMfaFactor | UserAccountId | 1 - 0..* | có |
| tblUserAccount | tblMfaFactor | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblMfaFactor | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserSession | tblUserSession_ATTRIBUTES | SESSION_PRIMARY_ID | 1 - 0..* | có |
| tblSettlementRun | tblSettlementRun | AdjustsRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblSettlementRun | CalculatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblSettlementRun | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblSettlementRun | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblSettlementRun | tblSettlementLine | SettlementRunId | 1 - 0..* | có |
| tblOperatorStatement | tblSettlementLine | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblOrganization | tblSettlementLine | OrganizationId | 1 - 0..* | có |
| tblRoute | tblSettlementLine | RouteId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassAllocation | tblSettlementLine | SourcePassAllocationId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblSettlementRun | tblOperatorStatement | SettlementRunId | 1 - 0..* | có |
| tblOrganization | tblOperatorStatement | OrganizationId | 1 - 0..* | có |
| tblUserAccount | tblOperatorStatement | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblOperatorStatement | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblOperatorStatement | ConfirmedBy | 1 - 0..*, khóa ngoại có thể trống | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblSettlementRun | tblSettlementApproval | SettlementRunId | 1 - 0..* | có |
| tblApprovalPolicy | tblSettlementApproval | StepNo | 1 - 0..* | có |
| tblUserAccount | tblSettlementApproval | DecidedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblApprovalPolicy | tblSettlementApproval | ApprovalPolicyId | 1 - 0..* | có |
| tblUserAccount | tblApprovalPolicy | CreatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblUserAccount | tblApprovalPolicy | UpdatedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblOperatorStatement | tblStatementEvidence | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblStatementEvidence | UploadedBy | 1 - 0..* | ERD có; sơ đồ lớp không (khóa chỉ người thao tác, là thuộc tính) |
| tblSettlementRun | tblStatementEvidence | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblSettlementApproval | tblStatementEvidence | SettlementApprovalId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblNotificationTemplate | tblNotification | NotificationTemplateId | 1 - 0..* | có |
| tblPassenger | tblNotification | PassengerId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblUserAccount | tblNotification | UserAccountId | 1 - 0..*, khóa ngoại có thể trống | có |
| tblPassenger | tblNotificationPreference | PassengerId | 1 - 0..* | có |
