Mục này mô tả nguồn dữ liệu của mô hình xếp hạng hành trình và các bước biến dữ liệu thô của hệ thống thành đầu vào của mô hình. Nguyên tắc chung là mọi con số tiền đã được máy chủ tính xong trước khi tới mô hình. Bước tiền xử lý chỉ đổi đơn vị, co giãn thang đo hoặc kiểm tra tính hợp lệ, không tính lại tiền.

Nguồn dữ liệu. Hệ thống chưa có hành khách thật, nên chưa có dữ liệu thật về việc hành khách chọn hành trình nào trong các phương án được gợi ý. Theo quyết định ngày 18/11/2026 của nhóm, mô hình xếp hạng được huấn luyện trên dữ liệu mô phỏng. Cách sinh dữ liệu này được trình bày ở mục 2.5. Riêng mạng lưới dùng để tìm đường là dữ liệu tuyến và điểm dừng đã nạp vào cơ sở dữ liệu, trong đó có tuyến metro 2A Cát Linh – Yên Nghĩa, metro 3.1 Nhổn – Ga Hà Nội và tuyến buýt nhanh BRT 01.

Các bước tiền xử lý. Đầu vào thô là hai điểm do hành khách chọn và hồ sơ của hành khách. Bước tiền xử lý gồm tám việc.

1. Đổi điểm đi và điểm đến thành tọa độ. Hành khách có thể gõ địa chỉ (tra bằng dịch vụ Photon trên dữ liệu OpenStreetMap [26]), chạm lên bản đồ, dùng vị trí hiện tại hoặc chọn một trạm theo tên. Tọa độ chỉ dùng trong yêu cầu đó và không được lưu.
2. Tìm trạm gần mỗi đầu. Khoảng cách tính bằng công thức haversine (2.1) và cắt phần lẻ thành số nguyên mét. Hệ thống quét bán kính 500 m. Không có trạm nào thì quét tiếp 1.000 m. Vẫn không có thì báo không có trạm gần. Mỗi lần quét lấy tối đa 7 trạm gần nhất. Ngưỡng 500 m lấy theo khoảng cách đi bộ tối đa tới ga, bến của quy chuẩn quy hoạch xây dựng QCVN 01:2021/BXD, mục 2.9.3.3 [1].
3. Đổi cự ly thành thời gian, làm tròn tới số nguyên phút gần nhất. Thời gian đi bộ bằng số mét chia tốc độ đi bộ 80 m mỗi phút, tối thiểu 1 phút. Thời gian trên xe bằng cự ly chặng chia tốc độ ước tính, 18 km/h cho xe buýt và 35 km/h cho metro. Thời gian chờ ở trạm lên và trạm chuyển bằng nửa giãn cách chuyến, với giãn cách 10 phút cho xe buýt và 6 phút cho metro. Hai trạm cách nhau không quá 200 m được coi là chuyển tuyến đi bộ được. Tốc độ đi bộ, tốc độ xe và giãn cách là số nhóm tự đặt cho bản demo, đọc từ cấu hình, và được gắn nhãn "ước tính" trên màn hình.
4. Tính cước từng chặng xe bằng công thức cước duy nhất. Chặng xe buýt có trợ giá mà cả điểm lên lẫn điểm xuống nằm trong Vành đai 1 được miễn cước trong thời gian áp dụng [4]. Nếu hành khách có vé thời gian dùng được thì cước phải trả của mọi chặng bằng 0. Cước luôn là số nguyên đồng.
5. Lọc Pareto theo tổng thời gian, cước và số lần chuyển, bỏ các hành trình trùng nhau, sắp theo hàm điểm quy tắc và giữ 5 ứng viên đầu.
6. Lập vectơ đặc trưng cho mỗi ứng viên và hồ sơ hành khách, như trong bảng dưới đây.
7. Kiểm tra đầu vào tại dịch vụ AI. Yêu cầu phải có từ 1 đến 10 ứng viên. Mọi đặc trưng phải là số nguyên không âm, và một số thập phân bị từ chối chứ không được làm tròn. Mức ưu tiên phải thuộc ba giá trị cho phép. Sai một điều kiện thì dịch vụ trả mã 422 và máy chủ chuyển sang dự phòng.
8. Co giãn bên trong mô hình. Cước đổi từ đồng sang nghìn đồng để cùng thang với số phút. Hệ số cước được nhân theo hồ sơ: bằng 0 khi có vé thời gian, nhân 0,5 khi ưu tiên nhanh nhất, nhân 1 khi cân bằng, nhân 2 khi tiết kiệm, và nhân thêm 1,5 khi ví thấp. Trước khi lấy hàm mũ trong công thức (2.2), mỗi độ hữu dụng được trừ đi giá trị lớn nhất. Phép trừ này không làm đổi xác suất nhưng tránh tràn số khi độ hữu dụng rất âm.

Bảng 2.3. Đầu vào của mô hình xếp hạng hành trình

| Đầu vào | Ý nghĩa | Kiểu và đơn vị | Lấy từ |
|---|---|---|---|
| Phút trên xe | Tổng thời gian ngồi trên các chặng xe buýt và metro | Số nguyên phút | Cự ly chặng chia tốc độ ước tính |
| Phút chờ | Tổng thời gian chờ ở trạm lên và trạm chuyển | Số nguyên phút | Nửa giãn cách chuyến |
| Phút đi bộ | Đi bộ tới trạm đầu, giữa hai trạm chuyển và từ trạm cuối tới đích | Số nguyên phút | Số mét chia 80 |
| Số lần chuyển | Số lần lên xe trừ 1 | Số nguyên | Kết quả RAPTOR |
| Cước phải trả | Tổng cước các chặng mà hành khách phải trả, bằng 0 với vé thời gian | Số nguyên đồng | Công thức cước của máy chủ |
| Mức ưu tiên | Nhanh nhất, cân bằng hoặc tiết kiệm | Một trong ba giá trị | Hành khách chọn trên màn hình |
| Có vé thời gian | Hành khách có vé thời gian dùng được vào giờ khởi hành hay không | Đúng hoặc sai | Phần vé của hệ thống |
| Ví thấp | Số dư ví dưới 20.000 đồng | Đúng hoặc sai | Số dư ví, chỉ đọc |

Mô hình không nhận tuổi, giới tính, mã hành khách hay số dư cụ thể của ví. Nhóm quyết định không cá nhân hóa theo tuổi trong đợt này. Ngưỡng ví thấp 20.000 đồng là số nhóm tự đặt và được đọc từ cấu hình.
