Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-37
Nguồn tham chiếu: Đặc tả Gợi ý vé, thiết kế cơ sở dữ liệu nhóm Trí tuệ nhân tạo, bảng hành vi và câu hỏi nghiệp vụ, kế hoạch triển khai, báo cáo đánh giá và mô tả kỹ thuật mô hình của chức năng (`.vibe/UNI-37/`, `docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md`)

# Chương 2 — Phân tích và thiết kế gợi ý gói vé rẻ hơn

Phần này nêu tác nhân và yêu cầu, quy tắc tính gợi ý kèm ví dụ số, luồng xử lý, dữ liệu liên quan và các điểm chưa chốt.

## 2.1. Tác nhân và yêu cầu

Tác nhân là một tiến trình của máy chủ, được gọi bằng tay cho một tài khoản đi lại tại một thời điểm tính; chưa có lịch chạy tự động vì môi trường demo không có bộ lập lịch [3]. Hành khách chưa tương tác trực tiếp: chức năng chưa có màn hình hay lệnh gọi để hiển thị gợi ý [3].

| Yêu cầu | Mô tả | Tác nhân | Căn cứ |
|---|---|---|---|
| UP-AI-01 | Lưu gợi ý vé trong một bảng riêng | Tiến trình gợi ý | [1] |
| UP-AI-02 | So giá các gói trên lịch sử chuyến của khách, chỉ ra gói rẻ hơn nếu có | Tiến trình gợi ý | [1] |
| UP-AI-04 | Không thêm, sửa, xóa số dư, dòng sổ, giá, vé hay kỳ bù trừ | Tiến trình gợi ý | [1] |
| UP-AI-05 | Bảng tiền không có khóa ngoại trỏ sang bảng gợi ý | Tiến trình gợi ý | [1] |
| Xác suất chấp nhận | Một mô hình học máy chỉ trả xác suất khách bấm nhận gợi ý | Dịch vụ Python | [3][4] |

## 2.2. Quy tắc nghiệp vụ và ví dụ có số

Lịch sử chuyến được đọc qua giao diện của phần đo chuyến đi, không đọc trực tiếp bảng chuyến [3][5]. Chi phí nếu chỉ mua vé lượt được tính lại bằng công thức cước, không lấy cước đã ghi trên chuyến, vì cước đó bằng 0 với vé thời gian [3][8].

Giá mỗi gói lấy từ bảng giá theo hạng khách còn hiệu lực tại thời điểm tính, không đoán hạng theo lịch sử [3]. Ba gói có số ngày hiệu lực khác nhau (1, 7, 30 ngày), nên so một gói ngày với chi phí của cả cửa sổ 30 ngày sẽ sai đơn vị. Để so cùng đơn vị, mỗi gói được nhân với số lần phải mua để phủ cửa sổ quan sát, bằng phần nguyên làm tròn lên của 30 chia số ngày hiệu lực của gói. Đây là quyết định kỹ thuật của chức năng, không phải một quy định [3].

Mức tiết kiệm ước tính bằng chi phí vé lượt trừ giá gói rẻ nhất đã nhân hệ số, và không âm [3][2]. Gợi ý chỉ ghi khi giá gói nhỏ hơn thật chi phí vé lượt; bằng nhau thì không ghi [1][3]. Gợi ý mới có trạng thái đang hiệu lực, cửa sổ quan sát 30 ngày và hạn 7 ngày [3].

Mô hình học máy là hồi quy logistic (logistic regression), dự đoán xác suất khách bấm nhận. Mô hình nhận mức tiết kiệm đã tính xong và vài con số đã tính, chỉ trả một xác suất, được ghi vào phần giải thích của gợi ý để tham khảo. Xác suất này không quyết định việc có ghi gợi ý hay số tiền [3][4][7].

Ví dụ từ kiểm thử. Lịch sử 60 lần lên tàu với tổng cự ly 540.000 m: chi phí vé lượt giả định bằng 60 nhân 8.000 đồng nhân 1.000 cộng 540.000 m nhân 850 đồng mỗi km, được tính theo đơn vị một phần nghìn đồng, tổng 939.000.000, tức 939.000 đồng. Sau khi nhân hệ số, gói tháng là 500.000 đồng, gói tuần 5 lần 200.000 đồng là 1.000.000 đồng, gói ngày 30 lần 50.000 đồng là 1.500.000 đồng. Gói rẻ nhất là vé tháng, tiết kiệm 939.000 trừ 500.000 là 439.000 đồng. Với hành khách ưu tiên, vé tháng là 250.000 đồng, tiết kiệm 689.000 đồng [6].

Phép tính trọng số dùng cùng công thức với phân bổ doanh thu, không có bản sao thứ hai. Công thức này tái lập đúng số đã chốt của dự án: tàu 2A từ ga 1 đến ga 2 là 8.595 đồng [6][7].

## 2.3. Luồng xử lý

Mỗi lần gọi đi qua các bước sau [8].

1. Tiến trình đọc các chuyến của tài khoản trong 30 ngày tính đến thời điểm tính, qua giao diện của phần đo chuyến đi. Giao diện này có thêm một chữ ký đọc theo tài khoản, vì giao diện cũ chỉ đọc theo một vé [3].
2. Tiến trình tính cước của từng tuyến bằng dịch vụ giá, rồi cộng dồn trọng số theo đơn vị một phần nghìn đồng để không mất tiền do làm tròn từng tuyến [3][6].
3. Tiến trình hỏi bảng giá để lấy giá của ba gói theo hạng khách và nhân hệ số [3].
4. Lớp tính toán thuần chọn gói rẻ nhất và tính mức tiết kiệm [3].
5. Tiến trình gọi dịch vụ Python qua HTTP để lấy xác suất chấp nhận. Nếu lỗi mạng hoặc quá thời gian chờ thì xác suất mặc định là 0,5, ghi một dòng cảnh báo, và việc ghi gợi ý vẫn tiếp tục [6].
6. Nếu mức tiết kiệm lớn hơn 0, tiến trình ghi một gợi ý [1][3].

Lời gọi HTTP nằm ngoài giao dịch cơ sở dữ liệu. Chỉ bước ghi cuối cùng giữ giao dịch riêng, để không giữ kết nối cơ sở dữ liệu trong lúc chờ mạng; đây là sửa theo vòng đánh giá thứ nhất [7].

## 2.4. Dữ liệu liên quan

Một gợi ý lưu tài khoản và hành khách, cửa sổ quan sát, sản phẩm và hạng khách được gợi ý, mức tiết kiệm ước tính, chi phí đã nhân hệ số của từng gói, phần giải thích kèm xác suất chấp nhận, trạng thái, hạn và mô hình đã dùng [2][3]. Một tài khoản có nhiều gợi ý, mỗi gợi ý thuộc một tài khoản [2].

Một bảng đăng ký mô hình lưu tên, thuật toán, mục đích, trạng thái, đường dẫn tệp mô hình và các chỉ số đo; mỗi gợi ý trỏ đến một mô hình qua khóa ngoại thật. Bảng đăng ký không liên quan đến bảng tiền [2][3]. Không cột nào đã có bị sửa hay xóa [3].

## 2.5. Điểm chưa chốt

Thiết kế yêu cầu gợi ý chỉ sinh khi hành khách có sự đồng ý cá nhân hóa còn hiệu lực. Bảng ghi sự đồng ý nằm ngoài phạm vi mã nguồn, nên người phụ trách quyết định ngày 02/11/2026 coi mọi tài khoản trong bản demo đã đồng ý [2][3]. Mô hình học trên dữ liệu demo tự sinh, không phải hành vi khách thật; cần thay bằng dữ liệu nhận hoặc bỏ gợi ý thật khi hệ thống có người dùng [3]. Thời hạn gợi ý 7 ngày và cửa sổ 30 ngày là đề xuất đã được chấp nhận, không có văn bản nào chốt số này [3].

**Kết đoạn.** Phần này nêu năm yêu cầu, các quy tắc tính gợi ý kèm ví dụ 439.000 đồng và 689.000 đồng, sáu bước xử lý, dữ liệu liên quan và các điểm chưa chốt của gợi ý gói vé rẻ hơn.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Gợi ý vé, yêu cầu UP-AI-01, 02, 04, 05. (docs/specs/tuan-anh/srs-10a-goi-y-ve.md)
[2] Thiết kế cơ sở dữ liệu nhóm 10, Trí tuệ nhân tạo, mục 4.1 và 4.2. (docs/database/10-ai.md)
[3] Bảng hành vi và câu hỏi nghiệp vụ của chức năng gợi ý vé, các câu trả lời ngày 02/11/2026. (.vibe/UNI-37/SPECS.md)
[4] Quyết định kiến trúc 0003, một máy chủ, phần sửa đổi ngày 02/11/2026. (docs/specs/architecture/adr/0003-mot-backend.md)
[5] Tài liệu giao diện giữa các module, mục 3. (docs/specs/architecture/03-giao-dien-module.md)
[6] Báo cáo kiểm thử của chức năng, bảng ca kịch bản và hàng đơn vị. (.vibe/UNI-37/TEST.md)
[7] Quy tắc nghiệp vụ đã chốt của dự án, và báo cáo đánh giá vòng một của chức năng. (CLAUDE.md, .vibe/UNI-37/REVIEW.md)
[8] Thiết kế cơ sở dữ liệu nhóm 07, Sự kiện AFC, chuyến đi và tính cước (cước cuối bằng 0 với vé thời gian); mô tả kỹ thuật mô hình gợi ý, mục 5 (sơ đồ tuần tự). (docs/database/07-afc-events-rides.md, docs/specs/tuan-anh/uni-37-model-goi-y-mo-ta-ky-thuat.md)
