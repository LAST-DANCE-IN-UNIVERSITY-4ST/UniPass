Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-66
Nguồn tham chiếu: `.vibe/UNI-66/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md` v0.3, `docs/database/08-revenue-clearing.md` §4.3–§4.10, §6, §7, `docs/specs/architecture/03-giao-dien-module.md`

# Chương 1 — Tạo và tính kỳ bù trừ tháng

Phần này nói kỳ bù trừ tháng lấy tiền từ đâu, gom thành sao kê thế nào, và vì sao kỳ chỉ cộng số chứ không chia lại.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3680/QĐ-UBND giao Trung tâm Quản lý và Điều hành giao thông tổ chức thanh toán bù trừ (Điều 19.1) và yêu cầu chia doanh thu cho từng tuyến, từng đơn vị vận hành (Điều 15.4) ([can-cu-qd-3680.md](../../../database/can-cu-qd-3680.md)). Quyết định 3316/QĐ-UBND, Phụ lục I mục 3.4, cho công thức DTi chia giá vé thời gian về các tuyến ([can-cu-qd-3316.md](../../../database/can-cu-qd-3316.md)). Theo hai văn bản này, mỗi kỳ phải ra được số tiền của từng nhà vận hành, kèm căn cứ theo tuyến.

### 1.1.2. Tham khảo quốc tế

Spec không nêu phần này.

## 1.2. Mô tả bài toán

Tiền của một tháng vào kỳ theo hai đường (srs-08 §1, 08 §6):

- **Vé lượt** trả bằng ví ghi thẳng cho tuyến đã đi, không chia DTi. Mỗi (tổ chức, tuyến, ngày vận hành) một dòng `SINGLE_RIDE` (UP-CLR-02, Q83). Số liệu do phân hệ Đo cung cấp qua giao diện `RideQuery`.
- **Vé thời gian** đã được phân hệ Thu chia theo DTi và theo tháng thành các dòng phân bổ theo tuyến. Kỳ tháng nhận mọi cửa sổ có ngày cuối trong tháng và chưa thuộc kỳ nào, qua giao diện `PassAllocation` (UP-CLR-11, Q81). Mỗi dòng phân bổ thành một dòng `PASS_PRORATA`.

Kỳ gom các dòng thành một sao kê cho mỗi nhà vận hành tham gia bù trừ, kể cả khi mọi số bằng 0 (UP-CLR-25). Phải trả ròng = doanh thu + trợ giá − tiền mặt đã thu − khấu trừ (08 §4.10). Ở phạm vi P0, trợ giá, tiền mặt và khấu trừ bằng 0 (UP-CLR-18, Q11). Kỳ lưu một mã băm của tập đầu vào (`InputDataHash`) để các bước duyệt sau biết dữ liệu có bị đổi không (UP-CLR-21).

Người lập kỳ (`CLEARING_OPERATOR`, tài khoản `FMC-003`) tạo kỳ tháng, rồi tính kỳ. Mỗi tháng chỉ có một kỳ thường (UP-CLR-17). Số kỳ có dạng `CLR-<ngày đầu kỳ>-<số thứ tự>`, ví dụ kỳ tháng 10/2026 là `CLR-20261001-001` (UP-CLR-23).

Khi task này làm, hai phân hệ cung cấp chưa xong. UNI-66 viết chữ ký của hai giao diện và một bản cài tạm cho mỗi giao diện. Một bộ dữ liệu demo tạm chứa hai bài phân bổ đã chốt: vé 300.000đ (216.585 + 83.415) và vé 500.000đ (209.924 + 290.076).

## 1.3. Tính cấp thiết

- Kỳ chỉ đọc và cộng số của phân hệ Thu, không chia lại. Nhờ vậy công thức DTi chỉ có ở một nơi, tổng dòng `PASS_PRORATA` của mỗi nhà vận hành bằng đúng tổng tiền đã phân bổ cho họ, và không lệch đồng lẻ nào (UP-CLR-12, ADR-0003).
- Một nhà vận hành không có doanh thu trong tháng vẫn có sao kê bằng 0, nên kế toán của họ vẫn xác nhận được kỳ (UP-CLR-25, Q87).
- Mã băm đầu vào cho phép các bước duyệt sau phát hiện phân bổ hay chuyến bị thêm, bớt sau khi tính (UP-CLR-21, UP-CLR-26).
- Phân bổ đã vào kỳ được đánh dấu, nên một cửa sổ không bị tính vào hai kỳ (Q81).
- Bản cài tạm và dữ liệu demo giúp Kiên làm tiếp phần duyệt và màn hình mà không phải chờ hai phân hệ còn lại (Q89–Q91).

## 1.4. Công nghệ

### 1.4.1. Server

- **Spring Boot 3.4**, Java 21. Phân tầng controller → service → calculator và repository. Phép cộng tiền nằm trong một lớp thuần `SettlementCalculator`, kiểu `long`, cộng bằng `Math.addExact`.
- Mã băm SHA-256 dùng `java.security.MessageDigest` của JDK. Task không thêm thư viện nào.
- API REST trả `ApiResponse<T>`, có chú thích OpenAPI, phân quyền `SETTLEMENT:RUN`.

### 1.4.2. Giao diện website

Spec không nêu phần này. UNI-66 chưa có màn hình chốt kỳ.

### 1.4.3. Cơ sở dữ liệu

PostgreSQL 16, Flyway V01–V20. UNI-66 không thêm migration. Kỳ ghi vào ba bảng của Kiên (`tblSettlementRun`, `tblOperatorStatement`, `tblSettlementLine`). Trigger của V20 (UNI-64) vẫn giữ số đã ghi.

Kết đoạn: UNI-66 nối hai nguồn tiền (vé lượt và phân bổ vé thời gian) vào kỳ bù trừ tháng, ra sao kê cho từng nhà vận hành mà không tính lại công thức của phân hệ khác.
