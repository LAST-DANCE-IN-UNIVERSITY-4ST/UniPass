Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-49
Nguồn tham chiếu: `.vibe/UNI-49/SPECS.md`, `docs/database/can-cu-qd-3316.md`, `docs/database/can-cu-qd-3680.md`, `docs/database/00-danh-gia-va-pham-vi.md`, `docs/specs/kien/srs-01-dang-nhap.md`

# Chương 1 — Cơ sở xây dựng trang chính sách và quy định

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Vé liên thông xe buýt và metro ở Hà Nội dựa trên một nhóm văn bản mà hành khách ít khi đọc trọn:

- QĐ 3316/QĐ-UBND ngày 27/06/2025 ban hành phương án vé liên thông đa phương thức, gồm công thức vé lượt và bốn phụ lục giá. QĐ 3553/QĐ-UBND ngày 30/06/2025 đính chính bảng giá metro.
- Nghị quyết 07/2019/NQ-HĐND và QĐ 5290/QĐ-UBND quy định đối tượng được miễn vé và được giảm 50% vé tháng.
- QĐ 3680/QĐ-UBND ngày 16/07/2024 quy định hệ thống thu soát vé tự động (AFC) liên thông: mỗi thẻ gắn với một tài khoản (Điều 2.8), doanh thu chia cho từng tuyến và đơn vị vận hành (Điều 15).
- Thông báo của Trung tâm Quản lý và Điều hành giao thông ngày 28/08/2026 áp dụng vé điện tử liên thông từ 01/09/2026 trên toàn bộ xe buýt có trợ giá và hai tuyến metro 2A, 3.1.

Thông tin nằm rải ở nhiều quyết định và bài đăng. Hành khách muốn biết một chuyến đi tốn bao nhiêu, quên quẹt thẻ thì sao, ai được miễn vé, phải tự đọc từng văn bản.

### 1.1.2. Tham khảo

Các cổng vé điện tử thường có một trang quy định công khai, mở được trước khi đăng nhập, chia theo chủ đề (cách đi, giá, ưu đãi, quy định) và ghi nguồn văn bản.

## 1.2. Mô tả bài toán

Trang `/policy` gom các quy định trên vào một chỗ, chia 4 thẻ:

- **Liên thông**: phạm vi áp dụng, một tài khoản một thẻ đang hoạt động, QR đổi mỗi 30 giây, quẹt khi lên và khi xuống, cách chia doanh thu giữa các tuyến.
- **Giá vé**: công thức vé lượt (xe buýt 3.000 đ + 450 đ/km, metro 8.000 đ + 850 đ/km), điện tử không làm tròn, tiền mặt làm tròn lên nghìn, xe buýt trả bằng ví thì tạm giữ cước đến cuối tuyến và hoàn phần thừa khi quẹt xuống, giá ba vé đa phương thức. Kèm bảng ví dụ 8.595 đ, 18.625 đ, 3.450 đ, 4.000 đ chép từ bảng giá của QĐ 3316.
- **Miễn giảm**: đối tượng miễn vé (người cao tuổi từ đủ 60 tuổi), đối tượng giảm 50% vé tháng, miễn cước xe buýt khi lên xe trong Vành đai 1 từ 01/07/2026 đến 30/06/2027.
- **Quy định**: danh sách văn bản áp dụng và quy định tài khoản UniPass (mật khẩu, khóa 15 phút sau 5 lần sai, phiên đăng nhập).

Mỗi khối có dòng "Nguồn:" ghi số hiệu văn bản. Trang có link từ màn đăng nhập và màn đăng ký, ai cũng mở được. Trang chỉ hiển thị chữ trích văn bản: không tính cước, không gọi API, không ghi nhận đồng ý điều khoản.

## 1.3. Tính cấp thiết

- Hành khách biết trước cách tính tiền, đặc biệt là khoản tạm giữ khi đi xe buýt bằng ví và việc quên quẹt xuống thì không được hoàn.
- Người thuộc diện miễn, giảm biết mình có quyền lợi và phải nộp giấy tờ để được duyệt.
- Hội đồng và người dùng thấy căn cứ pháp lý của từng con số mà hệ thống áp dụng.

## 1.4. Công nghệ

- Next.js App Router, TypeScript strict: route `(auth)/policy`, trang tĩnh.
- Ant Design: `Tabs`, `Table`, `FloatButton.BackTop`; Tailwind CSS với token màu của hệ thống.
- i18n tiếng Việt và tiếng Anh: toàn bộ nội dung nằm trong hai từ điển `vi.json`, `en.json`.

Kết đoạn: trang chính sách đưa cách vận hành, cách tính tiền, miễn giảm và quy định của vé liên thông về một chỗ, có ghi nguồn văn bản, để hành khách đọc trước khi đăng nhập hoặc đăng ký.
