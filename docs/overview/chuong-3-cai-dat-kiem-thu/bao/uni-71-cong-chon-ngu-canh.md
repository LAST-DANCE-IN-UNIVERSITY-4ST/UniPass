Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-71
Nguồn tham chiếu: Kết quả kiểm thử, kế hoạch thực hiện và bản đặc tả của màn chọn ngữ cảnh cổng (`.vibe/UNI-71/TEST.md`, `.vibe/UNI-71/PLAN.md`, `.vibe/UNI-71/SPECS.md`)

# Chương 3 — Cài đặt và thử nghiệm: Màn chọn ngữ cảnh cổng

## 3.1. Cách triển khai

Giao diện. Trang cổng nằm trong khung ứng dụng của nhân viên. Form có bốn ô chọn tuyến, điểm dừng, chiều và thiết bị, một thẻ tóm tắt và thông báo lỗi tải. Chữ hiển thị có hai bản vi và en [1] [2].

Máy chủ. Chức năng không sửa máy chủ. Giao diện dùng ba danh sách chỉ đọc đã có [1].

Cơ sở dữ liệu. Chức năng không thay đổi cơ sở dữ liệu [1].

## 3.2. Giao diện và giao tiếp

Nhân viên đăng nhập, mở mục "Cổng soát vé", chọn tuyến, điểm dừng, chiều và thiết bị. Khi đủ bốn lựa chọn, thẻ "Ngữ cảnh đã chọn" hiện mã và tên đã chọn. Trang chưa có bước quẹt [1] [2].

Bảng 3.1. Các lời gọi của trang cổng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy danh sách tuyến | GET /routes | Mọi người, không cần đăng nhập |
| Lấy danh sách điểm dừng | GET /stops | Mọi người, không cần đăng nhập |
| Lấy danh sách thiết bị | GET /afc-devices | Mọi người, không cần đăng nhập |

## 3.3. Kiểm thử

Bảy ca màn hình và ba hành vi được kiểm bằng Vitest với dữ liệu giả và bằng Playwright trên trình duyệt Chromium. Lần chạy ngày 02/11/2026 [3]. Giá trị mong đợi lấy từ bản đặc tả chức năng [2].

Bảng 3.2. Kết quả kiểm thử màn chọn ngữ cảnh cổng

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Mở form khi ba danh sách trả dữ liệu giả | Có bốn ô chọn: tuyến, điểm, chiều, thiết bị | Câu trả lời về phạm vi màn [2] | Đúng như mong đợi | Đạt |
| Danh sách tuyến giả gồm một tuyến buýt và một tuyến metro | Ô chọn hiển thị mã và tên từ danh sách | [2] | Đúng như mong đợi | Đạt |
| Chọn đủ bốn trường | Hiện tóm tắt lựa chọn, không gửi thao tác quẹt | [2] | Đúng như mong đợi | Đạt |
| Form sau khi chọn | Không có nút quẹt hay cho đi | Câu trả lời về lời gọi quẹt [2] | Đúng như mong đợi | Đạt |
| Danh sách tuyến lỗi mạng | Hiện thông báo lỗi kết nối | [2] | Đúng như mong đợi | Đạt |
| Màn hình hẹp | Form vẫn hiển thị, các ô chọn dùng được | Câu trả lời về màn hình [2] | Đúng như mong đợi | Đạt |
| Nhân viên mở trang cổng trên trình duyệt | Thấy tiêu đề cổng và form chọn ngữ cảnh | Câu trả lời về kiểm thử trình duyệt [2] | Đúng như mong đợi | Đạt |
| Nhãn của ô chọn từ danh mục | Hiện mã cộng tên | Danh sách tuyến của chức năng mạng lưới [2] | Đúng như mong đợi | Đạt |
| Nhãn của chiều lên và xuống | Lên và Xuống bằng tiếng Việt | Luồng demo [4] | Đúng như mong đợi | Đạt |
| Trang đã mở | Không gọi lời gọi liên quan đến quẹt hoặc chuyến đi | Câu trả lời về lời gọi quẹt [2] | Đúng như mong đợi | Đạt |

Tổng: 10 đạt, 0 không đạt, 0 chưa chạy [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (bốn ô chọn từ danh mục, trong khung đăng nhập): đạt, theo ca mở form, ca nhãn và ca trình duyệt [3]. Mục tiêu 2 (tóm tắt, không có thao tác quẹt): đạt, theo ca chọn đủ bốn trường, ca không có nút quẹt và ca không gọi lời gọi quẹt [3]. Mục tiêu 3 (báo lỗi tải, màn hình hẹp): đạt, theo ca lỗi mạng và ca màn hình hẹp [3]. Playwright cần địa chỉ localhost, không dùng 127.0.0.1, vì bản Next 16 chặn nguồn khác trong chế độ phát triển [5].

## 3.5. Giới hạn

Trang chưa quét mã QR, chưa có nút cho đi và chưa ghi lần quẹt. Phần này thuộc chức năng quét camera sau đó [2].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Form chọn ngữ cảnh | GateContextForm | frontend/src/features/gate/components/GateContextForm.tsx |
| Trang cổng | gate/page.tsx | frontend/src/app/(dashboard)/gate/page.tsx |
| Gọi ba danh sách | networkCatalogService | frontend/src/services/networkCatalogService.ts |
| Nhãn chiều lên, xuống | direction.ts | frontend/src/features/gate/lib/direction.ts |
| Kiểm thử trình duyệt | gate-context.spec.ts | frontend/e2e/gate-context.spec.ts |

**Kết đoạn.** Chương này gồm cách triển khai ở giao diện, các lời gọi chỉ đọc, bảng 10 ca đạt, đối chiếu ba mục tiêu, giới hạn về thao tác quẹt và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Kế hoạch thực hiện màn chọn ngữ cảnh cổng, mục 1 và mục 2. (`.vibe/UNI-71/PLAN.md`)
[2] Bản đặc tả màn chọn ngữ cảnh cổng, mục 4 (câu trả lời duyệt ngày 02/11/2026). (`.vibe/UNI-71/SPECS.md`)
[3] Kết quả kiểm thử màn chọn ngữ cảnh cổng, lần chạy ngày 02/11/2026. (`.vibe/UNI-71/TEST.md`)
[4] Mô tả công nghệ và luồng demo, mục 4. (`docs/specs/architecture/02-cong-nghe-va-demo.md`)
[5] Bản đặc tả màn chọn ngữ cảnh cổng, mục 6 (phần review bước kiểm tra). (`.vibe/UNI-71/SPECS.md`)
