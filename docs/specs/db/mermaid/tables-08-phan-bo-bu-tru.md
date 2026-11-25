| Bảng | Việc của bảng | Khóa chính | Khóa duy nhất | Số cột |
|---|---|---|---|---|
| tblPassAllocation | Phân bổ doanh thu của một vé thời gian trong một cửa sổ tháng. | PassAllocationId | không có | 17 |
| tblPassAllocationLine | Dòng phân bổ theo tuyến: phần tiền của vé chia cho từng tuyến. | PassAllocationLineId | không có | 13 |
| tblSettlementRun | Kỳ bù trừ doanh thu giữa các nhà vận hành. | SettlementRunId | RunNo | 24 |
| tblSettlementLine | Dòng của kỳ bù trừ theo tuyến và nhà vận hành. | SettlementLineId | không có | 16 |
| tblOperatorStatement | Sao kê của một nhà vận hành trong kỳ bù trừ. | OperatorStatementId | StatementNo | 19 |
| tblSettlementApproval | Quyết định duyệt hoặc từ chối của từng cấp trong kỳ bù trừ. | SettlementApprovalId | không có | 10 |
| tblApprovalPolicy | Chính sách duyệt: kỳ nào cần cấp duyệt nào. | ApprovalPolicyId | không có | 12 |
| tblStatementEvidence | Tệp minh chứng đính kèm sao kê hoặc quyết định duyệt. | StatementEvidenceId | StorageKey | 13 |
| tblPassengerTicket | Vé của hành khách: số vé, trạng thái, thời hạn và trạng thái phân bổ doanh thu. | PassengerTicketId | TicketNo | 29 |
