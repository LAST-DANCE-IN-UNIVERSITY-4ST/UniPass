Kịch bản phiên bản 3 của chức năng xem chi tiết sao kê và xác nhận sao kê như sau. Kế toán nhà vận hành xem sao kê của đơn vị mình, rồi xác nhận. Việc đọc số lượt lên và số tiền theo từng tuyến, các tệp đính kèm và tiến độ của kỳ nằm trong lời gọi đọc chi tiết và không vẽ thành lifeline riêng. Việc từ chối sao kê có biểu đồ riêng, không nằm ở đây.

1. Kế toán nhà vận hành chọn sao kê của đơn vị mình trong danh sách sao kê của kỳ.
2. Hàm loadData() của lớp StatementDetailScreen gửi yêu cầu GET /api/v1/operator-statements/{operatorStatementId} tới lớp OperatorStatementController, qua hàm getOperatorStatement() của tầng gọi API phía giao diện.
3. Hàm getStatement() của OperatorStatementController gọi hàm getStatement() của lớp OperatorStatementServiceImpl.
4. Hàm getStatement() nhờ lớp OperatorStatementRepository đọc sao kê theo mã.
5. OperatorStatementRepository trả về sao kê.
6. Hàm getStatement() gọi hàm checkOrganizationReadAccess() để kiểm tra người xem thuộc đúng tổ chức của sao kê.
7. Khi sao kê thuộc tổ chức khác, hàm getStatement() trả lỗi không đủ quyền và dừng.
8. Hàm getStatement() nhờ lớp SettlementRunRepository đọc kỳ của sao kê, để tính hạn tự xác nhận và tiến độ của kỳ.
9. SettlementRunRepository trả về kỳ.
10. Hàm getStatement() gọi hàm findBySettlementRunIdAndRunVersionAndOrganizationIdOrderBySettlementLineId() của lớp SettlementLineRepository để đọc các dòng kỳ của đơn vị.
11. Hàm đó trả về các dòng kỳ của đơn vị.
12. Hàm getStatement() trả đối tượng StatementDetailResponse, gồm sao kê, chi tiết theo tuyến, tệp đính kèm, dòng kỳ và tiến độ, về OperatorStatementController.
13. Hàm getStatement() của OperatorStatementController trả kết quả đóng trong ApiResponse về lớp StatementDetailScreen.
14. Hàm loadData() hiển thị số lượt lên, số km, số tiền theo từng tuyến và đồng hồ đếm ngược đến hạn tự xác nhận.
15. Kế toán bấm Xác nhận và có thể nhập ghi chú.
16. Hàm handleConfirm() của lớp ConfirmStatementModal gửi yêu cầu POST /api/v1/operator-statements/{operatorStatementId}/confirm tới OperatorStatementController, qua hàm confirmOperatorStatement() của tầng gọi API phía giao diện.
17. Hàm confirmStatement() của OperatorStatementController gọi hàm confirmStatement() của OperatorStatementServiceImpl.
18. Hàm confirmStatement() gọi hàm checkOrganizationWriteAccess() để kiểm tra người xác nhận thuộc đúng tổ chức của sao kê.
19. Hàm confirmStatement() nhờ SettlementRunRepository đọc kỳ của sao kê.
20. SettlementRunRepository trả về kỳ.
21. Khi kỳ đã tính và sao kê còn là bản nháp của phiên bản hiện tại, hàm confirmStatement() chuyển thực thể OperatorStatement sang đã xác nhận, ghi người xác nhận, thời điểm và ghi chú.
22. OperatorStatement trả về khi đã ghi.
23. Hàm confirmStatement() nhờ OperatorStatementRepository lưu sao kê.
24. OperatorStatementRepository trả về khi đã lưu.
25. Hàm confirmStatement() gọi hàm notifyMakerStatementConfirmed() để báo cho người lập kỳ biết sao kê đã được xác nhận.
26. Hàm confirmStatement() trả đối tượng StatementDetailResponse về OperatorStatementController.
27. Khi sao kê thuộc tổ chức khác, đã được xác nhận, đã bị từ chối hoặc đã được hệ thống tự xác nhận, hàm confirmStatement() trả lỗi tương ứng. Sao kê đã xác nhận không xác nhận hay từ chối lại được.
28. Hàm confirmStatement() của OperatorStatementController trả kết quả đóng trong ApiResponse về lớp ConfirmStatementModal.
29. Hàm handleConfirm() hiển thị sao kê đã xác nhận hoặc báo lỗi.

![Hình 3.15. Biểu đồ tuần tự xem và xác nhận sao kê](../../specs/kien/uc/img/seq-08-sao-ke.png)

Hình 3.15. Biểu đồ tuần tự xem và xác nhận sao kê
