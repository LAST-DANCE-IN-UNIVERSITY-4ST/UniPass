Kịch bản phiên bản 3 của chức năng tạo kỳ và tính kỳ như sau. Người lập kỳ mở kỳ cho một tháng, rồi tính kỳ để có dòng kỳ và sao kê nháp cho từng tổ chức. Trên màn hình, sau khi mở kỳ, hệ thống gọi thêm một job phân bổ doanh thu vé thời gian trước khi tính. Job này chạy riêng và không vẽ trong biểu đồ. Việc ghi các dòng kỳ được gộp vào thông điệp ghi sao kê, vì hai việc cùng nằm trong một giao dịch.

1. Người lập kỳ chọn tháng trên hộp thoại mở kỳ rồi bấm Mở kỳ.
2. Hàm handleSubmit() của lớp CreateRunModal gửi yêu cầu POST /api/v1/settlement-runs tới lớp SettlementRunController, qua hàm createSettlementRun() của tầng gọi API phía giao diện.
3. Hàm createRun() của SettlementRunController gọi hàm createMonthlyRun() của lớp SettlementRunServiceImpl.
4. Hàm createMonthlyRun() gọi hàm existsByRunTypeAndPeriodTypeAndPeriodStartAndStatusNot() của lớp SettlementRunRepository để xem tháng đã có kỳ thường chưa bị hủy hay chưa.
5. Hàm existsByRunTypeAndPeriodTypeAndPeriodStartAndStatusNot() trả về kết quả có hoặc không.
6. Khi tháng đã bắt đầu theo giờ Việt Nam và chưa có kỳ thường, hàm createMonthlyRun() tạo thực thể SettlementRun ở trạng thái nháp, phiên bản 1, kèm mã kỳ theo mẫu CLR.
7. SettlementRun trả về kỳ vừa tạo.
8. Hàm createMonthlyRun() nhờ SettlementRunRepository lưu kỳ.
9. SettlementRunRepository trả về khi đã lưu.
10. Hàm createMonthlyRun() trả đối tượng SettlementRunDetailResponse về hàm createRun() của SettlementRunController.
11. Khi tháng chưa bắt đầu hoặc đã có kỳ thường, hàm createMonthlyRun() trả lỗi. Mỗi tháng chỉ có một kỳ thường còn hiệu lực, nên hai người mở cùng lúc thì người sau bị từ chối.
12. Hàm createRun() trả kết quả đóng trong ApiResponse về lớp CreateRunModal.
13. Hàm handleSubmit() hiển thị mã kỳ hoặc báo lỗi.
14. Khi người lập kỳ tính kỳ, hàm handleSubmit() hoặc hàm handleCalculate() của màn hình chi tiết kỳ gửi yêu cầu POST /api/v1/settlement-runs/{settlementRunId}/calculations tới SettlementRunController, qua hàm calculateSettlementRun() của tầng gọi API phía giao diện.
15. Hàm calculateRun() của SettlementRunController gọi hàm calculateRun() của SettlementRunServiceImpl.
16. Hàm calculateRun() gọi hàm findForUpdate() của SettlementRunRepository để đọc và khóa kỳ.
17. Hàm findForUpdate() trả về kỳ đã khóa.
18. Khi người gọi là người lập kỳ và kỳ đang nháp, hàm calculateRun() gọi hàm windowsForRun() của lớp PassAllocation, thuộc phân hệ Thu, để đọc các cửa sổ phân bổ vé thời gian của kỳ.
19. Hàm windowsForRun() trả về các cửa sổ phân bổ.
20. Hàm calculateRun() gọi hàm singleRideFares() của lớp RideQuery, thuộc phân hệ Đo, để đọc cước vé lượt trong kỳ.
21. Hàm singleRideFares() trả về cước vé lượt.
22. Hàm calculateRun() gọi hàm calculate() của lớp SettlementCalculator cùng các cửa sổ phân bổ, cước vé lượt và danh sách tổ chức bên quyết toán.
23. Hàm calculate() trả đối tượng SettlementCalculation gồm các dòng kỳ, sao kê và tổng tiền. Hàm chỉ làm tính trên số nguyên, không đọc cơ sở dữ liệu.
24. Hàm calculateRun() ghi một thực thể OperatorStatement nháp cho từng tổ chức bên quyết toán, kể cả khi mọi số bằng 0, cùng các dòng kỳ.
25. OperatorStatement trả về khi đã ghi.
26. Hàm calculateRun() ghi vào SettlementRun các số tổng, mã băm của dữ liệu đầu vào và đổi trạng thái sang đã tính.
27. SettlementRun trả về khi đã ghi.
28. Hàm calculateRun() gọi hàm markIncluded() của PassAllocation để đánh dấu các phân bổ đã tính vào kỳ này.
29. Hàm markIncluded() trả về. Toàn bộ các bước 24 đến 29 nằm trong một giao dịch, nên nếu một bước lỗi thì kỳ vẫn ở trạng thái nháp.
30. Hàm calculateRun() trả đối tượng SettlementRunDetailResponse về SettlementRunController.
31. Khi không tìm thấy kỳ, người gọi không phải người lập kỳ hoặc kỳ không ở trạng thái nháp, hàm calculateRun() trả lỗi tương ứng.
32. Hàm calculateRun() của SettlementRunController trả kết quả đóng trong ApiResponse về màn hình.
33. Màn hình hiển thị kỳ ở trạng thái đã tính cùng các sao kê nháp, hoặc báo lỗi.

![Hình 2.49. Biểu đồ tuần tự tạo kỳ và tính kỳ](../../specs/kien/uc/img/seq-07-tao-tinh-ky.png)

Hình 2.49. Biểu đồ tuần tự tạo kỳ và tính kỳ
