Nguyên tắc chung của dự án là AI được gợi ý vé và được cảnh báo gian lận, nhưng không bao giờ ghi một số tiền. Thiết kế cơ sở dữ liệu của nhóm AI nói rõ AI phục vụ đề xuất và cảnh báo, không nằm trên đường tính tiền (thiết kế nhóm 10, mục 1). Đặc tả Gợi ý vé cụ thể hóa nguyên tắc này thành hai yêu cầu. Yêu cầu UP-AI-04: phần AI không được thêm, sửa hoặc xóa số dư, dòng sổ cái, giá, vé hay kỳ bù trừ. Yêu cầu UP-AI-05: các bảng tiền không có khóa ngoại trỏ sang bảng của phần AI. Hai yêu cầu này áp dụng cho cả gợi ý vé và cảnh báo gian lận.

Từ nguyên tắc trên, phần AI được tách khỏi phần tính toán cố định (tất định) theo bốn quy tắc.

Thứ nhất, mọi con số tiền được tính trước khi mô hình chạy. Cước một chặng, chi phí vé lượt giả định và số tiền tiết kiệm đều do một công thức duy nhất trên máy chủ Spring Boot tính ra. Quyết định kiến trúc số 0003 của nhóm giữ công thức giá ở một nơi, vì một bản sao thứ hai ở dịch vụ khác sẽ lệch dần. Mô hình chỉ nhận các số đã tính xong và trả về một xác suất hoặc một thứ hạng.

Thứ hai, dịch vụ học máy bị giới hạn quyền. Bản sửa đổi ngày 02/11/2026 của quyết định kiến trúc trên cho phép một ngoại lệ duy nhất: một dịch vụ Python dùng FastAPI [34] để huấn luyện và phục vụ mô hình gợi ý vé. Dịch vụ này chỉ nhận đầu vào không phải tiền và không có kết nối nào tới cơ sở dữ liệu, nên không có đường nào để nó ghi vào sổ cái, số dư, bảng giá hay bảng bù trừ.

Thứ ba, mô hình lỗi không làm hỏng nghiệp vụ. Khi dịch vụ chấm điểm lỗi hoặc không trả lời trong 2 giây, máy chủ vẫn ghi gợi ý và dùng xác suất mặc định 0,5. Tắt phần AI thì việc bán vé và quẹt thẻ vẫn chạy, còn bật phần AI không làm đổi số dư (đặc tả UP-SRS-10A và UP-SRS-10B, mục 3.2).

Thứ tư, câu giải thích không do mô hình ngôn ngữ lớn (Large Language Model, LLM) viết. Hướng dẫn từng bước của một hành trình được sinh từ các mẫu câu có tham số, và mọi con số trong câu lấy từ kết quả tính của máy chủ. Cách này tránh trường hợp một câu văn tự sinh ra con số không có trong kết quả tính.
