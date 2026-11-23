Kết quả huấn luyện mô hình xếp hạng hành trình. Kết quả ước lượng năm hệ số β trên 3.200 truy vấn huấn luyện, so với bộ hệ số thật của thí nghiệm, được nêu trong bảng dưới đây.

Bảng 2.4. Hệ số β ước lượng của mô hình xếp hạng hành trình

| Yếu tố | Đơn vị | β thật (giả định) | β ước lượng |
|---|---|---|---|
| Thời gian trên xe (β₁) | mỗi phút | 0,05 | 0,0505 |
| Thời gian chờ (β₂) | mỗi phút | 0,09 | 0,0950 |
| Thời gian đi bộ (β₃) | mỗi phút | 0,14 | 0,1475 |
| Chuyển tuyến (β₄) | mỗi lần | 0,9 | 0,8616 |
| Cước (β₅) | mỗi 1.000 đồng | 0,12 | 0,1137 |

Bộ hệ số ước lượng gần với bộ hệ số thật ở cả năm yếu tố. Log hợp lý trung bình trên 800 truy vấn kiểm tra là −1,0154. Theo bộ hệ số ước lượng, một lần chuyển tuyến tương đương khoảng 17 phút ngồi trên xe, và một phút đi bộ tương đương gần 3 phút ngồi trên xe. Bộ hệ số này được ghi vào tệp mô hình với mã mô hình và phiên bản 1.0.0.

Kết quả đánh giá mô hình xếp hạng. Bốn cách xếp hạng được so trên cùng 800 truy vấn kiểm tra. Kết quả được nêu trong bảng dưới đây.

Bảng 2.5. So sánh bốn cách xếp hạng trên 800 truy vấn kiểm tra

| Cách xếp hạng | Top-1 | MRR | NDCG@3 |
|---|---|---|---|
| Luôn chọn nhanh nhất | 0,481 | 0,687 | 0,720 |
| Luôn chọn rẻ nhất | 0,438 | 0,657 | 0,692 |
| Hàm điểm quy tắc | 0,579 | 0,750 | 0,784 |
| Mô hình học | 0,588 | 0,755 | 0,793 |

Hai cách xếp có xét đồng thời nhiều yếu tố cao hơn hai cách chỉ xét một yếu tố khoảng 10 đến 15 điểm phần trăm ở chỉ số Top-1. Mô hình học cao hơn hàm điểm quy tắc chưa tới 1 điểm phần trăm. Khoảng cách nhỏ này là hợp lý, vì hệ số của hàm quy tắc sau khi quy đổi có cùng bậc độ lớn với bộ hệ số thật của thí nghiệm. Kết quả cũng có giới hạn rõ: hành khách ảo chọn theo đúng dạng mô hình mà bộ ước lượng giả định, nên thí nghiệm có lợi cho mô hình học.

Để xem mô hình chịu được sai lệch giả định tới đâu, script tạo thêm 1.000 truy vấn với hạt giống 7 cho mỗi trường hợp, trong đó một nhóm hệ số thật bị đổi đi 30%. Mô hình học vẫn dùng bộ hệ số đã ước lượng. Kết quả chỉ số Top-1 được nêu trong bảng dưới đây.

Bảng 2.6. Chỉ số Top-1 khi hành vi thật lệch 30% so với giả định

| Nhóm hệ số thật bị đổi | Nhanh nhất | Rẻ nhất | Hàm điểm quy tắc | Mô hình học |
|---|---|---|---|---|
| Thời gian × 0,7 | 0,413 | 0,406 | 0,500 | 0,499 |
| Thời gian × 1,3 | 0,506 | 0,431 | 0,573 | 0,586 |
| Chuyển tuyến × 0,7 | 0,467 | 0,421 | 0,514 | 0,519 |
| Chuyển tuyến × 1,3 | 0,455 | 0,421 | 0,563 | 0,575 |
| Cước × 0,7 | 0,462 | 0,395 | 0,522 | 0,540 |
| Cước × 1,3 | 0,467 | 0,448 | 0,559 | 0,562 |

Ở cả sáu trường hợp, hai cách xếp nhiều yếu tố vẫn cao hơn hai cách xếp một yếu tố. Mô hình học cao hơn hàm điểm quy tắc ở năm trường hợp. Riêng trường hợp thời gian bị giảm 30%, mô hình học thấp hơn 0,001. Khi hành vi thật lệch khỏi giả định, mọi cách xếp đều giảm Top-1, rõ nhất khi hệ số thời gian giảm (từ 0,588 xuống 0,499 với mô hình học).

Kiểm chứng thuật toán tìm đường. Phần tìm đường được rà soát độc lập trong một task riêng. Lượt rà soát dùng 42 ca kiểm thử: các bài tập có lời giải trong tài liệu thuật toán của nhóm, và một bộ tìm kiếm vét cạn làm chuẩn đối chiếu trên 300 mạng lưới sinh ngẫu nhiên. Có 35 ca đạt, trong đó có các ca cước tái lập đúng ba số đã chốt: metro 2A từ ga 1 đến ga 2 là 8.595 đồng, từ ga 1 đến ga 12 là 18.625 đồng, và xe buýt trả tiền mặt 1 km là 4.000 đồng. Bảy ca còn lại được để đỏ có chủ đích, gom thành bốn phát hiện. Phát hiện thứ nhất là một lỗi mã: khi hai cách đến một trạm có cùng dấu hiệu nhận dạng, bộ tìm đường giữ cách tìm thấy trước thay vì cách nhanh hơn. Lỗi này làm lệch kết quả ở 23 lượt trên 300 mạng thử. Phát hiện thứ hai là một giới hạn thiết kế: mỗi trạm chỉ giữ một nhãn đến sớm nhất, nên tiêu chí cước trong lọc Pareto ít tác dụng, và 19 trên 141 mạng thiếu một hành trình rẻ hơn. Phát hiện thứ ba và thứ tư liên quan tới hệ số của hàm điểm quy tắc và tới cách làm tròn trong tài liệu bài tập. Tại thời điểm viết, bốn phát hiện này chưa được xử lý.

Kiểm thử phần mở rộng AI. Kế hoạch kiểm thử của phần mở rộng AI có 8 ca kịch bản và 9 ca đơn vị. Các ca này kiểm tra những điểm sau: thứ tự theo dịch vụ AI, dự phòng khi dịch vụ lỗi hoặc trả thiếu ứng viên, việc cước 8.595 và 18.625 đồng không đổi khi mô hình xếp hạng, việc hành khách có vé thời gian không bị phạt theo cước, việc từ chối số thập phân, và việc huấn luyện lại với cùng hạt giống cho cùng hệ số. Tại thời điểm viết, các ca này đã được thiết kế nhưng chưa được chạy tự động. Nhật ký task ghi rằng mã mới chỉ qua bước kiểm tra kiểu và biên dịch, còn hai script huấn luyện và đánh giá đã chạy và sinh ra các số liệu trong mục này.
