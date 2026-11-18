Kịch bản phiên bản 3 của chức năng xem chi tiết kỳ và duyệt kỳ như sau. Người duyệt mở kỳ từ việc chờ, đọc các dòng kỳ, sao kê và lịch sử duyệt, rồi bấm Duyệt. Kỳ cần hai cấp duyệt, nên một lượt duyệt chỉ đổi trạng thái kỳ khi cấp hiện tại đã đủ mọi dòng cấu hình. Việc đọc sao kê và dòng kỳ của phiên bản hiện tại nằm trong hàm dựng chi tiết kỳ và không vẽ thành lifeline riêng. Việc từ chối kỳ có biểu đồ riêng, không nằm ở đây.

1. Người duyệt mở kỳ từ danh sách việc chờ.
2. Hàm loadData() của lớp ApprovalDetailScreen gửi yêu cầu GET /api/v1/settlement-runs/{settlementRunId} tới lớp SettlementRunController, qua hàm getSettlementRun() của tầng gọi API phía giao diện.
3. Hàm getRun() của SettlementRunController gọi hàm getRun() của lớp SettlementRunServiceImpl.
4. Hàm getRun() nhờ lớp SettlementRunRepository đọc kỳ theo mã.
5. SettlementRunRepository trả về kỳ.
6. Hàm getRun() gọi hàm detailOf() để dựng chi tiết kỳ gồm đầu kỳ, các sao kê và các dòng kỳ của phiên bản hiện tại.
7. Hàm getRun() trả đối tượng SettlementRunDetailResponse về SettlementRunController.
8. Hàm getRun() của SettlementRunController trả kết quả đóng trong ApiResponse về lớp ApprovalDetailScreen.
9. Hàm loadData() gửi yêu cầu GET /api/v1/settlement-runs/{settlementRunId}/approvals, qua hàm getSettlementApprovals() của tầng gọi API phía giao diện.
10. Hàm listApprovals() của SettlementRunController gọi hàm listApprovals() của SettlementRunServiceImpl.
11. Hàm listApprovals() gọi hàm findBySettlementRunIdOrderByRunVersionDescStepNoAscDecidedAtAsc() của lớp SettlementApprovalRepository để đọc các lượt duyệt của kỳ.
12. Hàm đó trả về các lượt duyệt.
13. Hàm listApprovals() trả danh sách SettlementApprovalResponse, kèm tệp đính kèm của từng lượt, về SettlementRunController.
14. Hàm listApprovals() của SettlementRunController trả kết quả đóng trong ApiResponse về ApprovalDetailScreen.
15. Hàm loadData() hiển thị các dòng kỳ, các sao kê và lịch sử duyệt.
16. Người duyệt bấm Duyệt và có thể nhập ghi chú.
17. Hàm handleApprove() của lớp ApproveRunModal gửi yêu cầu POST /api/v1/settlement-runs/{settlementRunId}/approve tới SettlementRunController, qua hàm approveSettlementRun() của tầng gọi API phía giao diện.
18. Hàm approveRun() của SettlementRunController gọi hàm approveRun() của SettlementRunServiceImpl.
19. Hàm approveRun() nhờ SettlementRunRepository đọc kỳ theo mã.
20. SettlementRunRepository trả về kỳ.
21. Khi người duyệt không phải người lập kỳ và kỳ đang chờ duyệt hoặc đã duyệt cấp 1, hàm approveRun() gọi hàm recomputeInputDataHash() để tính lại mã băm của dữ liệu đầu vào và so với mã đã lưu.
22. Hàm approveRun() gọi hàm existsBySettlementRunIdAndRunVersionAndDecidedBy() của lớp SettlementApprovalRepository để xem người duyệt đã quyết định ở phiên bản này chưa.
23. Hàm đó trả về kết quả có hoặc chưa.
24. Hàm approveRun() gọi hàm findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc() của lớp ApprovalPolicyRepository để đọc các dòng cấu hình người duyệt.
25. Hàm đó trả về các dòng cấu hình.
26. Hàm approveRun() gọi hàm matchPolicy() của lớp SettlementApprovalCalculator để khớp vai trò và loại tổ chức của người duyệt với các dòng cấu hình của cấp hiện tại.
27. Hàm matchPolicy() trả về dòng cấu hình khớp.
28. Hàm approveRun() ghi một thực thể SettlementApproval gồm người duyệt, thời điểm, phiên bản và ghi chú.
29. SettlementApproval trả về khi đã ghi.
30. Hàm approveRun() gọi hàm isStepFullyApproved() của SettlementApprovalCalculator để xem cấp hiện tại đã đủ mọi dòng cấu hình chưa.
31. Hàm isStepFullyApproved() trả về kết quả đủ hoặc chưa đủ.
32. Khi cấp 1 đủ, hàm approveRun() chuyển SettlementRun sang đã duyệt cấp 1. Khi cấp 2 đủ, hàm chuyển kỳ sang đã duyệt và đổi các sao kê đã xác nhận sang trạng thái chốt. Khi cấp chưa đủ, kỳ giữ nguyên trạng thái.
33. SettlementRun trả về khi đã ghi.
34. Hàm approveRun() báo cho các bên liên quan biết ai vừa ký, rồi trả đối tượng SettlementRunDetailResponse về SettlementRunController.
35. Khi người duyệt là người lập kỳ, đã quyết định ở phiên bản này, kỳ không ở trạng thái chờ duyệt hoặc vai trò không khớp dòng cấu hình nào, hàm approveRun() trả lỗi tương ứng. Khi mã băm khác mã đã lưu, hàm chuyển kỳ sang bị từ chối với lý do dữ liệu đầu vào đã đổi, trả lỗi xung đột và không ghi lượt duyệt.
36. Hàm approveRun() của SettlementRunController trả kết quả đóng trong ApiResponse về lớp ApproveRunModal.
37. Hàm handleApprove() hiển thị trạng thái mới của kỳ hoặc báo lỗi.

![Hình 2.51. Biểu đồ tuần tự xem chi tiết kỳ và duyệt kỳ](../../specs/kien/uc/img/seq-09-xem-duyet-ky.png)

Hình 2.51. Biểu đồ tuần tự xem chi tiết kỳ và duyệt kỳ
