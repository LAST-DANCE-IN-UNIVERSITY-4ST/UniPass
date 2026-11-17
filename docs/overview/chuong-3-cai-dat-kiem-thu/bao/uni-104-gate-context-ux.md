Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Đo (Measure) - Bảo
Người phụ trách: Bảo
Mã Jira: UNI-104
Nguồn tham chiếu: Kết quả kiểm thử, kế hoạch thực hiện và bản đặc tả của chức năng ngữ cảnh cổng (`.vibe/UNI-104/TEST.md`, `.vibe/UNI-104/PLAN.md`, `.vibe/UNI-104/SPECS.md`)

# Chương 3 — Cài đặt và thử nghiệm: Ngữ cảnh cổng soát vé

## 3.1. Cách triển khai

Giao diện. Biểu mẫu ngữ cảnh gọi chuỗi điểm của tuyến để điền danh sách điểm, và một hàm thuần chọn thiết bị cho điểm: chỉ nhận thiết bị đang hoạt động gắn đúng điểm, nhiều thì lấy mã nhỏ nhất [1] [2]. Ô thiết bị chỉ để đọc, mã thiết bị nằm trong dữ liệu biểu mẫu và được gửi kèm lần quẹt [1]. Chức năng thêm thông báo thiếu thiết bị và thông báo lỗi tải chuỗi điểm, hai bản chữ vi và en [1].

Máy chủ và cơ sở dữ liệu. Chức năng không đổi máy chủ, không đổi cơ sở dữ liệu và không xuất tài liệu API mới. Lời gọi chuỗi điểm của tuyến đã có từ trước [1].

## 3.2. Giao diện và giao tiếp

Nhân viên cổng mở trang cổng, chọn tuyến và chỉ thấy điểm của tuyến đó. Khi chọn điểm, ô thiết bị hiện số hiệu thiết bị tự động. Trang chỉ có thao tác chuyến lên rồi xuống [3].

Bảng 3.1. Các lời gọi mà trang cổng đọc

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Lấy danh sách tuyến | GET /routes | Mọi người, không cần đăng nhập |
| Lấy danh sách thiết bị quẹt thẻ | GET /afc-devices | Mọi người, không cần đăng nhập |
| Lấy chuỗi điểm của một tuyến theo thứ tự | GET /routes/{id}/stop-sequence | Mọi người, không cần đăng nhập |

## 3.3. Kiểm thử

Mười ca được kiểm bằng Vitest với danh mục giả, trong 11 bài kiểm thử Vitest của hai tệp. Lần chạy ngày 06/11/2026, cả 11 bài đạt [3]. Giá trị mong đợi lấy từ câu trả lời trong bản đặc tả [1].

Bảng 3.2. Kết quả kiểm thử ngữ cảnh cổng

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Mở form cổng với danh mục giả | Không có chế độ một lần quẹt; có các bước quẹt lên | Câu trả lời về bỏ một lần quẹt [1] | Đúng như mong đợi | Đạt |
| Chọn một tuyến buýt, chuỗi điểm giả gồm hai điểm | Ô chọn điểm chỉ có hai điểm đó, không lọc theo loại trên toàn danh sách điểm | Câu trả lời về lọc điểm theo tuyến [1] | Đúng như mong đợi | Đạt |
| Chọn điểm có một thiết bị mẫu | Ô thiết bị chỉ đọc hiện số hiệu; không còn ô chọn thiết bị | Câu trả lời về thiết bị tự gắn [1] | Đúng như mong đợi | Đạt |
| Chọn điểm không có thiết bị hoạt động | Thông báo thiếu thiết bị, chưa hoàn tất ngữ cảnh quẹt | Câu trả lời về thiếu thiết bị [1] | Đúng như mong đợi | Đạt |
| Đã chọn tuyến, điểm và thiết bị rồi đổi tuyến | Điểm và thiết bị bị xóa | Câu trả lời về xóa khi đổi [1] | Đúng như mong đợi | Đạt |
| Đủ ngữ cảnh ở bước lên | Bảng quẹt nhận ngữ cảnh; không gửi quẹt khi chỉ chọn trong form | Câu trả lời về bỏ một lần quẹt và luồng quẹt thẻ [1] | Đúng như mong đợi | Đạt |
| Hàm chọn thiết bị: một thiết bị hoạt động cùng điểm | Trả thiết bị đó | Câu trả lời về thiết bị tự gắn [1] | Đúng như mong đợi | Đạt |
| Hàm chọn thiết bị: không có thiết bị cho điểm | Không trả thiết bị | [1] | Đúng như mong đợi | Đạt |
| Hàm chọn thiết bị: hai thiết bị hoạt động mã 5 và mã 3 | Trả thiết bị mã 3 | [1] | Đúng như mong đợi | Đạt |
| Hàm chọn thiết bị: thiết bị đúng điểm nhưng không hoạt động | Không trả thiết bị | [1] | Đúng như mong đợi | Đạt |

Tổng: 10 đạt, 0 không đạt, 0 chưa chạy [3].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1 (điểm theo tuyến): đạt, theo ca chọn tuyến [3]. Mục tiêu 2 (thiết bị tự gắn, chỉ đọc): đạt, theo ca chọn điểm và bốn ca của hàm chọn thiết bị [3]. Mục tiêu 3 (thiếu thiết bị, nhiều thiết bị): đạt, theo ca thiếu thiết bị và ca hai thiết bị [3]. Mục tiêu 4 (chỉ luồng lên rồi xuống): đạt, theo ca mở form [3]. Mục tiêu 5 (xóa khi đổi tuyến): đạt, theo ca đổi tuyến [3]. Bản đặc tả ghi kết luận đối chiếu là khớp, không có phát hiện mức nghiêm trọng hay lớn [1].

## 3.5. Giới hạn

Dữ liệu mẫu chưa gắn thiết bị cho mọi điểm, nên một số điểm hiện thông báo thiếu thiết bị [1]. Chức năng chỉ kiểm bằng Vitest với danh mục giả, không có kiểm thử trên trình duyệt thật [3]. Lỗi tải chuỗi điểm chưa có câu trả lời riêng trong bản đặc tả [4].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Biểu mẫu ngữ cảnh cổng | GateContextForm | frontend/src/features/gate/components/GateContextForm.tsx |
| Hàm chọn thiết bị cho điểm | pickDeviceForStop | frontend/src/features/gate/lib/routeStopFilter.ts |
| Lấy chuỗi điểm của tuyến | fetchRouteStopSequence | frontend/src/services/networkCatalogService.ts |
| Thông báo thiếu thiết bị | gate.deviceMissing | frontend/src/lib/i18n/dictionaries |
| Thông báo lỗi tải chuỗi điểm | gate.sequenceLoadError | frontend/src/lib/i18n/dictionaries |
| Lớp kiểm thử | GateContextForm.test.tsx, pickDeviceForStop.test.ts | frontend/tests |

**Kết đoạn.** Chương này gồm cách triển khai ở giao diện, ba lời gọi chỉ đọc, bảng 10 ca đạt, đối chiếu năm mục tiêu, giới hạn và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Bản đặc tả chức năng "Lọc điểm theo tuyến, tự gán thiết bị quẹt thẻ, bỏ chế độ một lần quẹt", mục 1, mục 4 và mục 6 (câu trả lời duyệt ngày 06/11/2026). (`.vibe/UNI-104/SPECS.md`)
[2] Kế hoạch thực hiện chức năng, mục 2 (các hàm). (`.vibe/UNI-104/PLAN.md`)
[3] Kết quả kiểm thử của chức năng, lần chạy ngày 06/11/2026. (`.vibe/UNI-104/TEST.md`)
[4] Bản đánh giá vòng một của chức năng, đề xuất về lỗi tải chuỗi điểm. (`.vibe/UNI-104/REVIEW.md`)
