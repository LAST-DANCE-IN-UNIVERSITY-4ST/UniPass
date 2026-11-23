Chương II đã trình bày tính năng gợi ý hành trình xe buýt và metro, là phần AI của UniPass. Tính năng tuân theo nguyên tắc AI không ghi số tiền. Mọi số tiền do một công thức duy nhất trên máy chủ tính trước, còn dịch vụ AI chỉ trả thứ tự và không có kết nối tới cơ sở dữ liệu.

Về lý thuyết, chương đã trình bày công thức haversine, thuật toán tìm đường theo vòng RAPTOR, tập Pareto, mô hình logit đa thức và các chỉ số Top-1, MRR, NDCG@3. Về kiến trúc, chương đã mô tả ba lớp (giao diện web, máy chủ Spring Boot, dịch vụ AI FastAPI), luồng bảy bước của gợi ý hành trình và cách dự phòng bằng quy tắc khi dịch vụ AI lỗi. Phần tiền xử lý đã nêu lý do dùng dữ liệu mô phỏng, cách đổi tọa độ thành trạm gần và thời gian, và tám đầu vào của mô hình xếp hạng.

Về huấn luyện và đánh giá, chương đã mô tả cách sinh dữ liệu mô phỏng, cách ước lượng năm hệ số bằng phương pháp Newton, cách mô hình chạy khi phục vụ hành khách, cách dự phòng bằng hàm điểm quy tắc và cách so mô hình với ba cách xếp hạng làm mốc. Kết quả huấn luyện, đánh giá và kiểm thử được trình bày ở chương kết quả của luận văn.

Chương III tiếp tục với phân tích và thiết kế toàn bộ hệ thống UniPass, trong đó có các use case và biểu đồ tuần tự của chức năng gợi ý hành trình.
