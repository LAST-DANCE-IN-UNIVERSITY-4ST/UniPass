Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên; phần ảnh giấy tờ thuộc Đo (Bảo), thẻ cứng thuộc Thu (Tuấn Anh)
Người phụ trách: Kiên
Mã Jira: UNI-86
Nguồn tham chiếu: `.vibe/UNI-86/SPECS.md`, `docs/database/03-passenger-identity-entitlement.md`, `docs/database/06-ticket-sales.md`, `docs/database/08-revenue-clearing.md` §4.14, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-29

# Chương 1 — Cơ sở và khảo sát việc lưu và xem ảnh, tài liệu tải lên

## 1.1. Khảo sát

Hệ thống nhận nhiều loại tệp: ảnh hai mặt căn cước công dân và ảnh chân dung khi xác minh và xin thẻ cứng, ảnh minh chứng đối tượng ưu tiên, tài liệu bằng chứng khi nhà vận hành từ chối sao kê, và văn bản kèm quyết định phê duyệt hoặc từ chối kỳ bù trừ. Theo thiết kế dữ liệu, tệp thật không nằm trong cơ sở dữ liệu. Các bảng chỉ giữ khóa lưu trữ và mã băm SHA-256 để chống sửa (`08-revenue-clearing.md` §4.14, `03-passenger-identity-entitlement.md`, `06-ticket-sales.md`). Tệp nằm trên một kho đối tượng ngoài, lúc đầu là Supabase Storage.

Người dùng báo tải lên, xem và thao tác với tài liệu mất vài giây, có khi lâu hơn, và đề nghị tìm cách để độ trễ thấp nhất, gần như tức thì.

## 1.2. Nguyên nhân tìm được trong mã

| Mã | Nơi | Điều xảy ra |
|---|---|---|
| C1 | Đọc tệp ở server | Server tải toàn bộ tệp từ kho vào bộ nhớ rồi mới gửi cho trình duyệt: hai chặng nối tiếp, không truyền dần |
| C2 | Các điểm tải xuống | Không có tiêu đề cache, nên mở lại cùng một ảnh là tải lại từ đầu |
| C3 | Màn xem ảnh | Tải từng ảnh một theo vòng lặp rồi mới hiện; hai mặt căn cước phải xếp hàng, và trong lúc chờ không hiện gì |
| C4 | Xem trước tài liệu | Tải cả tệp thành khối dữ liệu rồi mới hiện |
| C5, C6 | Lưu tệp | Lưu các ảnh của một lần nộp nối tiếp (thẻ cứng 3 ảnh, căn cước 2 ảnh) và đọc tệp hai lần |
| C7 | Giao diện tải lên | Chỉ form căn cước nén ảnh trước khi gửi; các form khác gửi nguyên ảnh gốc |
| C8 | Giới hạn thời gian | Chờ kho tới 30 giây khi đọc và 120 giây khi ghi trước khi báo lỗi |
| C9 | Hạ tầng | Vùng của kho và nơi đặt backend ảnh hưởng độ trễ mạng; chưa được nêu |
| C10 | Gói Free | Dự án Supabase gói Free bị tạm dừng sau một tuần không hoạt động; chỉ có CDN cơ bản |
| C11 | Sau khi tải lên | Giao diện tải lại cả trang, trong đó có mọi dòng của kỳ bù trừ và toàn bộ mạng tuyến, rồi mới hiện tệp vừa lên |

Thêm một quan sát từ nhật ký của container sau khi đổi sang kho vùng châu Á: mỗi lần gửi tệp (có nội dung) lên Supabase mất 15 đến 17 giây dù tệp chỉ 20 KB và bị từ chối ngay, trong khi lệnh xóa (không nội dung) chỉ mất 0,15 đến 0,4 giây. Đây là dấu hiệu của lỗi mạng giữa Docker và Internet, không phải của kho. Việc kiểm tra bằng cách chạy backend ngoài Docker đã được người dùng chọn làm trước nhưng chưa có kết quả.

## 1.3. Các hướng đã cân nhắc

| Hướng | Nhận xét |
|---|---|
| Trình duyệt tải thẳng lên kho rồi báo backend | Với backend ở cùng máy người dùng, chặng trình duyệt tới backend gần như không tốn thời gian, nên không nhanh hơn; lại làm mất việc kiểm chữ ký tệp, cỡ và SHA-256 trước khi lưu |
| Dùng Redis làm nơi nhận tệp rồi đẩy lên kho chạy nền | Cảm giác tải xong ngay, nhưng mất tệp nếu Redis hoặc server dừng trước khi đẩy xong; ảnh căn cước và bằng chứng quyết toán cần bền. Redis mới được duyệt làm kênh tín hiệu thông báo |
| Thay Supabase bằng kho khác miễn phí (Cloudflare R2) | R2 miễn phí 10 GB, không tính phí băng thông; chưa được duyệt và cần đổi hạ tầng, nên hoãn |
| Giữ Supabase nhưng tối ưu cách dùng; thêm Cloudinary làm kho chọn được | Hướng đã chọn |

## 1.4. Cloudinary

Cloudinary là dịch vụ lưu và phát ảnh, tệp khác lưu dạng `raw`. Gói Free cho 25 credit mỗi tháng (1 credit tương ứng 1 GB lưu trữ hoặc 1 GB băng thông). Gói Free chặn mặc định việc phát PDF và ZIP; chủ tài khoản phải bật "Allow delivery of PDF and ZIP files" trong phần bảo mật. Loại phát `authenticated` chỉ cho truy cập qua URL ký; trên gói Free chữ ký không có hạn dùng thật, token có thời hạn cần gói cao hơn. Thư viện Java chính thức là `com.cloudinary:cloudinary-http5`, bản 2.6.0 (phát hành 28/10/2026).

## 1.5. Phạm vi

Task không đổi bảng, cột hay quy tắc nghiệp vụ (quyền xem, giới hạn 5 MB và 5 tệp, định dạng cho phép, SHA-256). Tên và khóa lưu trữ trong cơ sở dữ liệu giữ nguyên. Không có số liệu tiền, đơn giá hay phân bổ doanh thu nào trong task nên không áp dụng các số liệu bắt buộc của dự án.
