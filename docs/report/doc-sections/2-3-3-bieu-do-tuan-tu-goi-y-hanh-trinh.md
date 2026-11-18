Kịch bản phiên bản 3 của chức năng gợi ý hành trình cho hành khách, theo use case ở Bảng 2.20, như sau. Chức năng chỉ đọc dữ liệu, không ghi sổ cái, không đổi số dư, vé hay giá. Khách chưa đăng nhập cũng dùng được, khi đó hệ thống không cá nhân hóa. Việc đọc vé thời gian và số dư ví của hành khách đã đăng nhập được nêu trong bước 11 và không vẽ thành lifeline riêng.

1. Hành khách chọn điểm đi, điểm đến trên màn hình Tìm đường rồi bấm Tìm đường.
2. Hàm search() của lớp DirectionsScreen gửi yêu cầu POST /api/v1/journeys/recommend tới lớp JourneyController, qua hàm recommendJourneys() của tầng gọi API phía giao diện.
3. Hàm recommend() của JourneyController gọi hàm recommend() của lớp JourneyRecommendationServiceImpl.
4. Hàm recommend() của JourneyRecommendationServiceImpl gọi hàm findByStatusOrderByStopId() của lớp StopRepository để nạp các trạm đang hoạt động. Cùng bước nạp này, hàm cũng nạp tuyến và các hướng tuyến còn hiệu lực trong ngày.
5. Hàm findByStatusOrderByStopId() trả về danh sách trạm.
6. Hàm recommend() đọc tên, tọa độ và mã vùng của từng trạm từ thực thể Stop.
7. Thực thể Stop trả về các giá trị đó.
8. Hàm recommend() gọi hàm resolve() để đổi điểm đi và điểm đến thành toạ độ hoặc trạm mà hành khách đã chọn.
9. Khi điểm đi trùng điểm đến, hàm recommend() trả lỗi dữ liệu đầu vào về JourneyController và dừng.
10. Hàm recommend() gọi hàm findMyOpenAccountId() của lớp PassengerAccountService để lấy tài khoản đi lại của hành khách, nếu có.
11. Hàm findMyOpenAccountId() trả về mã tài khoản. Từ đó hệ thống đọc xem hành khách có vé thời gian dùng được và số dư ví có thấp hay không, bằng phép đọc không ghi vào vé hay ví.
12. Hàm recommend() gọi hàm nearby() để tìm các trạm gần điểm đi và gần điểm đến. Hệ thống quét trong 500 m, nếu không có trạm nào thì quét trong 1.000 m.
13. Khi có trạm gần cả hai điểm, hàm recommend() gọi hàm plan() của lớp JourneyPlanner để lập các hành trình gồm chặng đi bộ, xe buýt và tàu điện, tối đa hai lần chuyển tuyến.
14. Hàm plan() trả về các hành trình thô.
15. Hàm recommend() gọi hàm rank() để định giá và xếp hạng các hành trình thô.
16. Với mỗi chặng xe, hàm rank() gọi hàm calculateFare() của lớp FareService, nên cước trong gợi ý trùng với cước khi quẹt thẻ.
17. Hàm calculateFare() trả về đối tượng FareQuoteResponse chứa cước của chặng.
18. Hàm rank() gọi hàm filter() của lớp JourneyParetoFilter để giữ các hành trình không bị hành trình khác vượt trội ở cả thời gian, cước và số lần chuyển.
19. Hàm filter() trả về các hành trình còn lại.
20. Hàm rank() xếp hạng các hành trình còn lại theo mục ưu tiên, giữ tối đa ba hành trình, đánh dấu một hành trình Gợi ý cho bạn rồi dựng hướng dẫn từng bước. Hàm recommend() trả đối tượng JourneyRecommendResponse về JourneyController.
21. Khi không có trạm nào trong 1.000 m quanh một điểm, hoặc hai nhóm trạm không nối được với nhau, hàm recommend() trả danh sách rỗng kèm lý do.
22. Hàm recommend() của JourneyController trả kết quả đóng trong ApiResponse về lớp DirectionsScreen.
23. Hàm search() hiển thị cho hành khách các hành trình cùng hướng dẫn từng bước, hoặc báo lỗi, hoặc báo không tìm thấy hành trình.

![Hình 2.20. Biểu đồ tuần tự gợi ý hành trình cho hành khách](../../specs/bao/uc/img/seq-06-goi-y-hanh-trinh.png)

Hình 2.20. Biểu đồ tuần tự gợi ý hành trình cho hành khách
