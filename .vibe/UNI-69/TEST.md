# Danh sách ca kiểm thử: UNI-69

## 1. Generated Test Cases

| ID | Spec | Loại | Đầu vào | Kết quả mong đợi | Kết quả |
|---|---|---|---|---|---|
| TC-01 | §1.1 B1 | function | `formatMoneyVnd(8500000000)` | Trả về `"8.500.000.000 đ"`, không làm tròn hay tính lại số tiền | PASS |
| TC-02 | §1.1 B1 | function | `formatMoneyVnd(0)` | Trả về `"0 đ"` | PASS |
| TC-03 | §1.3 B12 | screen | Mở `/settlement`, API trả về 5 task | Hiển thị đúng 5 thẻ KPI việc cần xử lý (Kỳ chờ duyệt, Sao kê chờ xác nhận, Sao kê tranh chấp, Kỳ sắp đến hạn, Kỳ đã hoàn tất) | PASS |
| TC-04 | §1.3 B14 | screen | Mở `/settlement`, API trả về danh sách 5 kỳ | Bảng danh sách kỳ hiển thị đủ các cột: Mã kỳ, Kỳ đối soát, Phiên bản, Loại kỳ, Doanh thu, Phân bổ, Sao kê, Tranh chấp, Trạng thái | PASS |
| TC-05 | §1.3 B15 | screen | Người lập bấm `+ Tạo kỳ mới` | Mở modal chọn tháng `yyyy-MM`, bấm Tạo gọi `POST /api/v1/settlement-runs` | PASS |
| TC-06 | §1.4 B17 | screen | Mở `/settlement/clr-01` | Header hiển thị Mã kỳ, Tháng đối soát, Tag trạng thái, Subtitle phiên bản | PASS |
| TC-07 | §1.4 B19 | screen | Mở `/settlement/clr-01` | 5 thẻ tổng quan hiển thị: Tổng doanh thu, Tổng phân bổ, Tổng trợ giá, Chênh lệch, Tỷ lệ sao kê | PASS |
| TC-08 | §1.4 B20 | screen | Kỳ ở trạng thái `CALCULATED` | Thanh tiến trình 6 bước hiển thị bước 1 (Lập kỳ) và bước 2 (Tính toán) đã xong, bước 3 (Trình duyệt) đang chờ | PASS |
| TC-09 | §1.4 B21 | screen | Bấm chuyển đổi giữa 6 tab | Chuyển đổi mượt mà giữa các tab: Tổng quan, Sao kê, Tính toán, Tranh chấp, Phê duyệt, Lịch sử phiên bản | PASS |
| TC-10 | §1.4 B18 | screen | Kỳ `DRAFT`, người lập mở dropdown `Thao tác` | Nút "Tính kỳ" được bật, bấm vào gọi `POST /calculations` | PASS |
| TC-11 | §1.4 B18 | screen | Kỳ `CALCULATED` có sao kê chưa xác nhận | Nút "Trình duyệt" bị vô hiệu hóa kèm chú thích | PASS |

---

## 2. Unit Behaviors

| ID | Hành vi | Oracle | Lỗi bắt được |
|---|---|---|---|
| UB-01 | Định dạng tiền nguyên VND | `formatMoneyVnd` dùng regex phân tách hàng nghìn bằng dấu chấm, kèm `đ` | Hiển thị sai định dạng tiền tệ hoặc tự cộng/chia |
| UB-02 | Đếm số lượng task theo loại | `countTasksByType` gom nhóm và đếm đúng số task `CONFIRM_STATEMENT`, `APPROVE_RUN`, v.v. | Thẻ KPI hiển thị sai số lượng |
| UB-03 | Lọc danh sách kỳ | Hàm filter lọc theo tháng, trạng thái, mã kỳ | Lọc sai hoặc mất dữ liệu khi tìm kiếm |
| UB-04 | Kiểm tra điều kiện bật nút thao tác | `canCalculate`, `canRecalculate`, `canSubmit` trả true/false theo trạng thái và sao kê | Người lập bấm nhầm thao tác không hợp lệ |

