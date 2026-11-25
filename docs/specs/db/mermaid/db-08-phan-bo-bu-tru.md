| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblPassengerTicket | tblPassAllocation | PassengerTicketId | 1 - 0..* |
| tblSettlementRun | tblPassAllocation | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassAllocation | tblPassAllocationLine | PassAllocationId | 1 - 0..* |
| tblSettlementRun | tblSettlementRun | AdjustsRunId | 1 - 0..*, khóa ngoại có thể trống |
| tblSettlementRun | tblSettlementLine | SettlementRunId | 1 - 0..* |
| tblOperatorStatement | tblSettlementLine | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassAllocation | tblSettlementLine | SourcePassAllocationId | 1 - 0..*, khóa ngoại có thể trống |
| tblSettlementRun | tblOperatorStatement | SettlementRunId | 1 - 0..* |
| tblSettlementRun | tblSettlementApproval | SettlementRunId | 1 - 0..* |
| tblApprovalPolicy | tblSettlementApproval | StepNo | 1 - 0..* |
| tblApprovalPolicy | tblSettlementApproval | ApprovalPolicyId | 1 - 0..* |
| tblOperatorStatement | tblStatementEvidence | OperatorStatementId | 1 - 0..*, khóa ngoại có thể trống |
| tblSettlementRun | tblStatementEvidence | SettlementRunId | 1 - 0..*, khóa ngoại có thể trống |
| tblSettlementApproval | tblStatementEvidence | SettlementApprovalId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassengerTicket | tblPassengerTicket | SupplementOfTicketId | 1 - 0..*, khóa ngoại có thể trống |
