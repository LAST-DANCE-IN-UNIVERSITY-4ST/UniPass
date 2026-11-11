Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Thu (Collect) - Tuấn Anh
Người phụ trách: Tuấn Anh
Mã Jira: UNI-80
Nguồn tham chiếu: `.vibe/UNI-80/SPECS.md`, `.vibe/UNI-80/PLAN.md`, `.vibe/UNI-80/TEST.md`, `docs/specs/tuan-anh/`

# Chương 2 — Phân tích và thiết kế lại giao diện hành khách

## 2.1. Vì sao phải thiết kế lại

Trước UNI-80, hành khách có năm mục menu (Vé, Thẻ, Ví, Lịch sử, Gợi ý) và gặp những chỗ làm việc chồng nhau:

- Hai lịch sử nằm ở hai trang khác nhau: sổ cái tiền ở Ví, chuyến đã đi ở Lịch sử.
- Số dư hiện ở cả trang Ví và trang Thẻ.
- Trang Vé có bốn tab, trong đó "Tìm chuyến" và "Tuyến & bản đồ" có hai ô tìm kiếm làm việc gần giống nhau. Trang "Gợi ý" thực chất là bản sao của tab "Tìm chuyến".
- Mọi trang đều mở bằng một banner cảnh quan lớn. Banner của trang Vé còn mang ba chip chung chung ("Nhanh chóng / Tiện lợi / An toàn") không có thông tin.
- Một số câu chữ viết theo kiểu người lập trình ("Số dư là số nguyên đồng do hệ thống trả về").

## 2.2. Đối chiếu với các hệ thống vé trên thế giới

Chỉ dùng thông tin đã đọc từ trang của từng hãng (nguồn ghi ở `.vibe/UNI-80/SESSION.md`). Không nguồn nào quy định "bố cục chuẩn"; bảng dưới là các mẫu lặp lại.

| Mẫu thấy ở nhiều hệ thống | Hệ thống | Cách UniPass dùng |
|---|---|---|
| Màn chính gồm số dư và việc hay làm (nạp, mua, mã QR) | Ventra, Transit, TfL Oyster | Trang chủ `/home` |
| Lịch sử là tính năng dùng nhiều nhất, lọc bằng nút chọn nhanh | Ventra (81% người thử dùng), SimplyGo (xem lại 180 ngày) | Chip "Tất cả / Nạp / Chi tiêu / Hoàn" ở Ví; bộ lọc ngày, loại xe, tìm tên ở lịch sử chuyến |
| Vé có ngày hết hạn và đếm ngược; vé hết hạn chuyển xuống lịch sử | Passport, Metro Transit | Nhóm "Đang dùng" kèm "Còn lại", nhóm "Đã hết hạn" |
| Nạp nhanh bằng mệnh giá gợi ý, có trần nạp | Octopus, Suica (trần 20.000 yên) | Bốn mệnh giá 50.000 / 100.000 / 200.000 / 500.000 đ trong khoảng 10.000–20.000.000 đ |
| Tự động nạp, cảnh báo số dư thấp | EZ-Link, Ventra, SimplyGo | Không làm trong đợt này (thiết kế, chưa xây). Tự động nạp cần uỷ quyền thanh toán định kỳ; ngưỡng cảnh báo chưa có nguồn |

Hạn chế của khảo sát: không tìm thấy tài liệu về OMNY; không có case study UX chính thức của TfL; báo cáo Ventra từ năm 2015; các bài về thẻ MeGO và MoMo ở Hà Nội mang tính truyền thông.

## 2.3. Thiết kế mới

### 2.3.1. Bốn mục chính và hồ sơ

| Mục | Đường dẫn | Nội dung | Icon (`@ant-design/icons`) |
|---|---|---|---|
| Trang chủ | `/home` | Ba nút (Nạp tiền, Mua vé, Chuyến đi), mã QR của thẻ ảo, vé đang dùng kèm đếm ngược; số dư chỉ hiện khi chưa có vé đang dùng | `HomeOutlined` |
| Vé | `/tickets` | Hai tab: Vé của tôi (nhóm Đang dùng và Đã hết hạn), Mua vé | `ScheduleOutlined` |
| Ví | `/wallet` | Thẻ số dư; tab Giao dịch và tab Nạp tiền | `WalletOutlined` |
| Chuyến đi | `/trips` | Tab Tìm chuyến (một ô tìm, chọn buýt/metro, xem giờ chạy hoặc bản đồ tuyến), tab Đã đi, tab Gợi ý | `CompassOutlined` |
| Hồ sơ | `/profile` | Không đổi | `UserOutlined` |

Mỗi chức năng một icon riêng. Các đường dẫn cũ `/card`, `/history`, `/recommendations` chuyển tới `/home`, `/trips?tab=history`, `/trips?tab=suggest`. Sau đăng nhập hành khách vào `/home`.

### 2.3.2. Khối chung

`PageHero` có thêm chế độ `compact` (tiêu đề và phụ đề, không ảnh cảnh quan), dùng ở mọi trang hành khách; trang nhân viên giữ nguyên. Trang chủ ẩn hàng "Trang chủ > Trang chủ".

### 2.3.3. Luồng nạp tiền

```mermaid
sequenceDiagram
    actor K as Hành khách
    participant W as Màn Ví
    participant A as API
    participant Z as ZaloPay Sandbox
    W->>A: GET số dư (có topUpChannel)
    A-->>W: GATEWAY_SANDBOX
    K->>W: Chọn mệnh giá, nhập PIN
    W->>A: POST yêu cầu nạp
    A->>Z: Tạo đơn
    A-->>W: Địa chỉ trang thanh toán
    W->>Z: Chuyển sang cổng
    Z-->>W: Quay về trang kết quả (app_trans_id)
    W->>A: GET kết quả (tối đa 1 lần / 2 giây / đơn)
    A->>Z: Hỏi trạng thái
    A-->>W: Trạng thái, số tiền, mã đơn, hạn, giờ thanh toán
```

Màn Ví biết trước kênh nạp nhờ trường `topUpChannel` của API số dư: `GATEWAY_SANDBOX` hiện nhãn "SANDBOX: tiền giả lập", `DIRECT_DEMO` hiện "Chế độ demo" và cộng tiền ngay, `NONE` ẩn biểu mẫu. Trang kết quả không bao giờ tự quyết là tiền đã vào; chỉ hiện điều máy chủ trả lời. Biên lai ghi giờ thanh toán thật (`paidAt`) và "Số dư hiện tại" (số dư lúc mở biên lai, không phải số dư tại thời điểm nạp); không in dòng phí vì chưa có nguồn nói phí nạp bằng 0.

### 2.3.4. Sổ cái và lịch sử chuyến

- Chip sổ cái là cách đọc, không phải loại bút toán. `TOPUP` là dòng nạp; `SPEND` gồm thẻ chuyến (giữ tiền và hoàn gộp một thẻ), giữ tiền chưa hoàn, trừ cước, mua vé, phụ thu; `REFUND` là hoàn đứng riêng. Điều chỉnh và đảo bút toán chỉ hiện ở "Tất cả". Việc lọc diễn ra sau khi gộp thẻ nên thẻ chuyến không bị tách đôi.
- Lịch sử chuyến lọc theo khoảng ngày (cả ngày theo giờ Việt Nam), loại xe và một ô tìm (2–100 ký tự) so khớp mã tuyến, tên tuyến, điểm lên, điểm xuống mà không phân biệt hoa thường.

## 2.4. Ranh giới an toàn

Đường nạp tiền qua cổng chỉ chạy khi máy chủ khởi động được: nếu địa chỉ ZaloPay không phải `sb-openapi.zalopay.vn`, tiến trình từ chối khởi động, trừ khi bật cờ `ZALOPAY_ALLOW_PRODUCTION`. Hai việc về cấu hình khoá `ZALOPAY_*` và vị trí lời gọi `createOrder` (trong giao dịch DB) còn chờ người quyết, xem chương 3 mục 3.5. Mọi nhãn "tiền giả lập" lấy từ câu trả lời của máy chủ, không viết cứng trong giao diện. Trạng thái "chuyển khoản thật" ở môi trường sản xuất cần giấy phép trung gian thanh toán và hợp đồng thương nhân riêng; tài liệu này không đánh giá pháp lý.

## 2.5. Chưa làm

Tìm hành trình điểm đi → điểm đến đa phương tiện, giá chuyển tuyến, hoàn tiền vé đã dùng, tự động nạp, cảnh báo số dư thấp, trang Gợi ý chuyến đi (hiện chỉ có thẻ "đang phát triển").
