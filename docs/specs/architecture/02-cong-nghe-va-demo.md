# Công nghệ, kiến trúc và cách demo

Ngày chốt: 08/10/2026. Backend giữ công thức là Spring Boot. Chi tiết quyết định: [ADR-0003](adr/0003-mot-backend.md).

## 1. Làm web hay làm app

Chỉ làm **một trang web**. Không làm ứng dụng cài trên điện thoại.

Điện thoại và máy tính mở cùng một trang. Màn hình hẹp là chỗ của hành khách. Màn hình máy tính là cổng soát vé. Hội đồng nhìn hai trình duyệt là đủ.

| Máy | Ai cầm | Trang |
|---|---|---|
| Điện thoại | Hành khách | Đăng ký, mua vé, thẻ QR |
| Máy tính | Người demo, đóng vai cổng | Quét QR, báo cho đi hoặc từ chối |

Thẻ ảo là mã QR trên trang điện thoại, đổi mỗi 30 giây. Không gửi QR qua email. Ảnh trong email không đổi theo 30 giây, người khác chuyển tiếp được.

## 2. Công nghệ

| Phần | Chọn | Việc |
|---|---|---|
| Cơ sở dữ liệu | PostgreSQL | Tiền là số nguyên VND. Cự ly là mét |
| API | Spring Boot 3.4, Java 21 | Bán vé, quẹt, chia DTi. Gói gốc `vn.unipass`. Build bằng Maven Wrapper |
| AI gợi ý vé | FastAPI, Python (ngoại lệ 02/11/2026, UNI-37, ADR-0003) | Huấn luyện và phục vụ model xác suất chấp nhận gợi ý. Không tính, không ghi tiền |
| Màn hình | Next.js | Hiện đúng số API trả. Không tự tính giá |
| Chạy demo | Docker Compose | Một Postgres, một API Spring Boot, một API AI (FastAPI), một web |

Không dựng FastAPI cho công thức giá và DTi — công thức chỉ nằm trong Spring Boot, viết thêm một bản Python sẽ lệch số. Ngoại lệ duy nhất, thêm 02/11/2026 (UNI-37, ADR-0003 phần "Sửa đổi"): một service FastAPI riêng (`api/`) chỉ huấn luyện và phục vụ model xác suất chấp nhận gợi ý vé — không tính, không đọc lại, không ghi tiền.

Tiền trong Java là `long`. Số thực bị từ chối, không làm tròn hộ.

## 3. Kiến trúc

Một chương trình API, một cơ sở dữ liệu. Ba người viết ba module trong cùng chương trình đó. Module gọi nhau bằng hàm trong process, không gọi HTTP cho nhau.

Kiến trúc phân tầng (layered). Tầng nằm trên gọi tầng nằm dưới, không gọi ngược:

```text
web/                          Next.js
server/                       Spring Boot (gói gốc vn.unipass)
  controller/                 nhận HTTP, kiểm tra dữ liệu vào, trả ApiResponse. Không chứa quy tắc
  service/ + service/impl/    mỗi hàm là một nghiệp vụ: mua vé, quẹt, chốt kỳ. Giữ giao dịch, kiểm tra quyền sở hữu
  service/calculator/         công thức bằng số nguyên: giá, giữ và hoàn, điều kiện ưu tiên, thước DTi
  repository/                 truy vấn PostgreSQL
  entity/                     ánh xạ một bảng
  dto/, mapper/               kiểu vào ra và chuyển đổi
  constant/, enums/, util/    hằng số, kiểu liệt kê, hàm tiện ích tiền
  exception/                  AppException, ErrorCode, đổi lỗi nghiệp vụ thành mã trả về
```

Ba module là ba nhóm tính năng nằm trong các tầng trên (gói con `fare`, `wallet`, `ride`, `clearing`, ...), không phải ba cây thư mục riêng. Quy tắc đầy đủ: `.cursor/rules/unipass-spring-boot.mdc`.

| Module | Người | Việc trong demo |
|---|---|---|
| Thu và phân bổ: giá, ví, bán vé, thẻ, gợi ý vé, chia DTi | Tuấn Anh | Ba vé đa phương thức, QR 30 giây, gợi ý vé, chia DTi theo tuyến và tháng, Docker Compose |
| Đo: tuyến, hành khách, quẹt thẻ, cảnh báo gian lận | Bảo | Hồ sơ, điểm dừng, trang cổng soát vé, quẹt lên, quẹt xuống, một cảnh báo |
| Chia & Duyệt: đăng nhập, kỳ, sao kê, duyệt | Kiên | Đăng nhập nhân viên, chốt kỳ, sao kê, hai người duyệt |

Giao diện giữa ba module: [03-giao-dien-module.md](03-giao-dien-module.md).

`tblFareRule` không phải một loại vé bán thêm. Khách mua vé tháng trả một lần. Khi đi, hệ thống không trừ ví. Cuối kỳ, thước giá mở cửa và giá một km (buýt 3.000 + 450, metro 8.000 + 850) chỉ để chia số tiền vé ấy cho từng tuyến.

Sản phẩm bán trong demo chỉ có ba vé, dùng chung buýt và metro, không giới hạn tuyến:

| Vé | Giá |
|---|---|
| Ngày | 50.000 đồng |
| Tuần | 200.000 đồng |
| Tháng | 500.000 đồng phổ thông, 250.000 đồng ưu tiên |

## 4. Luồng demo

Chuẩn bị trước: một tuyến buýt, một tuyến metro, vài điểm dừng, một thiết bị cổng đã đăng ký trên máy tính. Trang cổng xác thực bằng token thiết bị, không đăng nhập bằng tài khoản ([srs-01](../kien/srs-01-dang-nhap.md) UP-IAM-07).

1. Điện thoại mở trang đăng ký. Tạo hồ sơ và một thẻ ảo.
2. Chọn vé tháng đa phương thức và thanh toán. Vé chưa chạy hạn. Hạn bắt đầu từ lần quẹt đầu.
3. Mở trang «Thẻ của tôi». Màn hình vẽ QR. Hết 30 giây thì QR đổi.
4. Máy tính mở trang «Cổng soát vé». Chọn tuyến metro, điểm lên, chiều «lên». Camera laptop nhìn vào điện thoại.
5. API ghi lần quẹt. Vé hợp lệ thì cổng hiện «Cho đi». Không trừ ví. Vé chuyển sang đang dùng và bắt đầu đếm 30 ngày.
6. Đổi cổng sang điểm xuống, chiều «xuống», quét lại. Hai lần quẹt ghép thành một chuyến. Vẫn không trừ ví.
7. Đổi cổng sang một điểm buýt, quét lên rồi quét xuống. Cùng QR, cùng vé.
8. Bấm «Chốt kỳ» trên máy tính. Tiền vé chia theo DTi. Hai tài khoản khác nhau duyệt. Người bấm chốt kỳ không duyệt được kỳ của mình.
9. Màn hình hiện tổng các dòng bằng đúng giá vé đã mua.

Ba số này phải ra đúng khi kiểm tra công thức, kể cả khi đường demo chính là vé tháng:

| Bài | Kết quả |
|---|---|
| Metro ga 1 → ga 2 tuyến 2A | 8.595 đồng |
| Metro ga 1 → ga 12 | 18.625 đồng |
| Vé 300.000 đồng, thước metro 651.200 và buýt 250.800 | 216.585 + 83.415 = 300.000 |

Camera cần đèn sáng và điện thoại cách ống kính khoảng một gang tay. Nếu phòng làm camera lỗi, trang cổng có một ô dán đúng chuỗi đang hiện dưới QR. Ô này gọi cùng API quẹt. Chỉ dùng khi camera hỏng trong buổi bảo vệ.

## 5. Cách chạy lúc bảo vệ

Một máy tính chạy Docker Compose. Điện thoại và máy tính vào cùng địa chỉ Wi-Fi. Điện thoại mở trang web bằng địa chỉ IP của máy tính.

Không cần đầu đọc NFC, không cần cửa hàng ứng dụng, không cần máy chủ mail.

## 6. Không làm trong đợt này

Ứng dụng cài trên điện thoại, FastAPI nhiều service cho nghiệp vụ chính (trừ ngoại lệ hẹp ở §2: một FastAPI chỉ train/serve model gợi ý vé, UNI-37, ADR-0003 "Sửa đổi 2026-11-02"), Kubernetes, vé lượt, vé chỉ buýt, vé chỉ metro, vé dài hạn, vé tập thể, thẻ chip NFC.
