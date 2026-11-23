Phần AI của gợi ý hành trình dựa trên năm nhóm kiến thức: khoảng cách giữa hai điểm trên mặt cầu, tìm đường trên mạng giao thông công cộng, tập Pareto, mô hình lựa chọn rời rạc và các chỉ số đánh giá xếp hạng. Mục này trình bày từng nhóm và nêu chỗ nó được dùng trong hệ thống.

Khoảng cách trên mặt cầu. Để tìm trạm gần một điểm, hệ thống cần khoảng cách giữa hai cặp vĩ độ và kinh độ. Theo tài liệu thuật toán gợi ý hành trình của nhóm, hệ thống dùng công thức haversine, tính khoảng cách theo cung tròn lớn trên mặt cầu bán kính R:

d = 2R · arcsin √(sin²(Δφ/2) + cos φ₁ · cos φ₂ · sin²(Δλ/2))     (2.1)

Trong đó φ là vĩ độ, λ là kinh độ, cả hai đổi sang radian, và R = 6.371.000 m. Trong phạm vi vài kilômét của một chuyến đi bộ tới trạm, sai số do coi Trái Đất là mặt cầu không đáng kể.

Tìm đường trên mạng giao thông công cộng. Tìm đường cho xe buýt và metro khác tìm đường cho ô tô ở hai điểm. Xe chạy theo lịch, nên đến trạm mà lỡ chuyến thì phải chờ chuyến sau. Hành khách quan tâm cả số lần chuyển tuyến, không chỉ thời gian. Thuật toán Dijkstra và A* làm việc trên đồ thị đường bộ và không có khái niệm chờ chuyến kế tiếp. Thuật toán RAPTOR (Round-bAsed Public Transit Optimized Router) của Delling, Pajor và Werneck [49] giải bài toán này theo vòng, mỗi vòng ứng với một lần chuyển tuyến. Trong mỗi vòng, mỗi tuyến được duyệt nhiều nhất một lần. Thuật toán không dựa trên Dijkstra và không cần bước tiền xử lý, nên khi lịch chạy thay đổi thì không phải tính lại dữ liệu phụ nào. Kết quả là tập các hành trình tối ưu Pareto theo giờ đến và số lần chuyển. Các bước của RAPTOR theo tài liệu thuật toán của nhóm như sau:

1. Gán cho mọi trạm giờ đến sớm nhất là vô cùng, trừ các trạm xuất phát. Đánh dấu các trạm xuất phát.
2. Với mỗi vòng k từ 1 đến số lần chuyển tối đa cộng 1, duyệt mỗi tuyến đi qua ít nhất một trạm đã đánh dấu.
3. Trên mỗi tuyến, lên chuyến sớm nhất rời trạm không trước giờ đã đến trạm đó, đi tiếp đến các trạm sau. Trạm nào có giờ đến sớm hơn giá trị đã biết thì cập nhật và đánh dấu.
4. Sau khi duyệt hết các tuyến, thử đi bộ từ mỗi trạm vừa cập nhật sang các trạm lân cận. Đi bộ chuyển trạm không tính là một vòng.
5. Dừng khi không còn trạm nào được đánh dấu hoặc đã hết số vòng. Mỗi vòng cho giờ đến đích tốt nhất với đúng số lần lên xe của vòng đó.

Thuật toán quét kết nối CSA (Connection Scan Algorithm) là một cách khác cho cùng bài toán: nó quét một lần một mảng các kết nối đã sắp theo giờ khởi hành [50]. Nhóm chọn RAPTOR vì cách chia theo vòng cho ra ngay các phương án 0, 1 và 2 lần chuyển.

Tập Pareto. Khi các tiêu chí xung đột với nhau, ví dụ nhanh hơn thì đắt hơn, không có một phương án tốt nhất duy nhất. Phương án X trội hơn phương án Y khi X không kém Y ở mọi tiêu chí và tốt hơn hẳn ở ít nhất một tiêu chí. Theo định nghĩa trong tài liệu thuật toán của nhóm, các phương án không bị phương án nào trội hơn tạo thành tập Pareto. UniPass dùng ba tiêu chí, đều là càng nhỏ càng tốt: tổng thời gian, cước và số lần chuyển. Ví dụ, hành trình X mất 40 phút, cước 15.000 đồng, 1 lần chuyển, còn hành trình Y mất 55 phút, cước 9.000 đồng, không chuyển. Cả hai được giữ lại vì mỗi cái hơn cái kia ở một tiêu chí. Hành trình Z mất 60 phút, cước 16.000 đồng, 2 lần chuyển, bị loại vì X tốt hơn Z ở cả ba tiêu chí. Các số trong ví dụ này chỉ để minh họa.

Mô hình lựa chọn rời rạc. Lọc Pareto chỉ loại các phương án kém ở mọi mặt. Để chọn một phương án đề xuất cho từng hành khách, UniPass dùng mô hình logit đa thức (Multinomial Logit, MNL). Mô hình này dựa trên lý thuyết độ hữu dụng ngẫu nhiên [54]. Mỗi phương án j mang lại cho hành khách độ hữu dụng Uⱼ = Vⱼ + εⱼ, với Vⱼ là phần đo được từ đặc trưng của phương án và εⱼ là phần không đo được. Nếu các εⱼ độc lập và cùng phân phối Gumbel thì xác suất hành khách chọn phương án j là:

Pⱼ = exp(Vⱼ) / Σₖ exp(Vₖ)     (2.2)

Ben-Akiva và Lerman trình bày mô hình này cùng cách áp dụng nó vào phân tích nhu cầu đi lại [48]. Trong UniPass, phần đo được là tổng có trọng số của năm yếu tố gây bất tiện, mang dấu âm:

Vⱼ = −(β₁x₁ⱼ + β₂x₂ⱼ + β₃x₃ⱼ + β₄x₄ⱼ + β₅x₅ⱼ)     (2.3)

Trong đó x₁ⱼ, x₂ⱼ và x₃ⱼ là số phút ngồi trên xe, chờ xe và đi bộ của phương án j, x₄ⱼ là số lần chuyển tuyến, x₅ⱼ là cước hành khách phải trả tính theo nghìn đồng. Các hệ số β₁ đến β₅ không âm, mỗi hệ số đo mức bất tiện của một đơn vị yếu tố tương ứng. Các hệ số được ước lượng bằng cực đại hợp lý: chọn bộ β làm cho các lựa chọn đã quan sát có xác suất cao nhất. Hàm log hợp lý của mô hình logit lõm toàn cục theo các hệ số β [54], nên điểm cực đại mà phương pháp Newton tìm được cũng là cực đại toàn cục.

Mô hình có hai tính chất được dùng trực tiếp trong UniPass. Thứ nhất, Vⱼ là tổng tuyến tính, nên phần đóng góp của từng yếu tố, bằng β nhân giá trị của yếu tố, được tính chính xác mà không cần phương pháp giải thích xấp xỉ. Hệ thống dùng các phần đóng góp này để nói vì sao một hành trình được xếp đầu. Thứ hai, mô hình có tính chất độc lập với phương án không liên quan (Independence of Irrelevant Alternatives, IIA): hai phương án gần như giống nhau sẽ chia nhau xác suất [54]. Hệ thống giảm ảnh hưởng của tính chất này bằng cách bỏ các hành trình trùng nhau trong bước lọc Pareto và chỉ đưa tối đa năm ứng viên vào mô hình.

Các chỉ số đánh giá. Mô hình xếp hạng hành trình được đánh giá bằng vị trí mà nó xếp phương án hành khách thực sự chọn. Gọi r là vị trí đó trong một truy vấn. Tỷ lệ trúng hạng nhất (Top-1) là tỷ lệ truy vấn có r = 1. Hạng nghịch đảo trung bình (Mean Reciprocal Rank, MRR) là trung bình của 1/r trên các truy vấn [55]. Lợi ích tích lũy có chiết khấu chuẩn hóa ở ba vị trí đầu (Normalized Discounted Cumulative Gain, NDCG@3) thưởng nhiều hơn khi phương án đúng nằm gần đầu danh sách [52]. Khi mỗi truy vấn chỉ có một phương án đúng, NDCG@3 của một truy vấn bằng 1/log₂(r + 1) nếu r ≤ 3 và bằng 0 nếu ngược lại. Ngoài ba chỉ số này, mô hình còn được đo bằng log hợp lý trung bình trên tập kiểm tra, tức trung bình logarit của xác suất mô hình gán cho phương án được chọn. Giá trị này càng gần 0 thì mô hình càng khớp với dữ liệu.
