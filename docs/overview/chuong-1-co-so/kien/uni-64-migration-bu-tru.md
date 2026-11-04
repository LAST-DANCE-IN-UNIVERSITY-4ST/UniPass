Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: `.vibe/UNI-64/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md` v0.3, `docs/database/08-revenue-clearing.md`, `docs/database/01-iam-rbac.md` §7, `docs/specs/kien/srs-01-dang-nhap.md`

# Chương 1 — Lược đồ dữ liệu bù trừ và duyệt hai cấp

Phần này nói vì sao phân hệ bù trừ cần thêm cột, bảng và khóa ở cơ sở dữ liệu trước khi có màn hình tính kỳ và duyệt kỳ.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định 3680/QĐ-UBND giao Trung tâm Quản lý và Điều hành giao thông thành phố tổ chức thanh toán bù trừ với các đơn vị vận hành (Điều 19.1) và yêu cầu phân chia doanh thu cho từng tuyến, từng đơn vị (Điều 15.4) ([can-cu-qd-3680.md](../../../database/can-cu-qd-3680.md)). Kết quả bù trừ là tiền thật giữa các tổ chức, nên số đã duyệt phải giữ nguyên và mọi lần tính lại phải để lại dấu vết.

### 1.1.2. Tham khảo quốc tế

Spec không nêu phần này.

## 1.2. Mô tả bài toán

Một kỳ bù trừ tháng đi qua ba bên (srs-08 §1.3, §3.3):
- **Người lập** (Trung tâm QL&ĐH) tính kỳ, ra dòng kỳ và một sao kê cho mỗi nhà vận hành.
- **Kế toán nhà vận hành** xác nhận hoặc từ chối sao kê của tổ chức mình, có thể đính kèm tệp bằng chứng khi từ chối (UP-CLR-13, UP-CLR-29).
- **Người duyệt**: cấp 1 là Trung tâm QL&ĐH; cấp 2 là Sở Giao thông Vận tải, và thêm Sở Tài chính khi kỳ có trợ giá (UP-CLR-06, Q93). Ai phải duyệt đọc từ bảng cấu hình `tblApprovalPolicy` (UP-CLR-28).

Nhà vận hành từ chối hay người duyệt từ chối thì người lập tính lại, kỳ lên version mới (UP-CLR-14). Bộ sao kê và dòng kỳ của version cũ phải còn nguyên số, người, thời điểm và lý do (UP-CLR-20). Sau khi duyệt, số của kỳ không được sửa (UP-CLR-08). Dấu vết người duyệt, thời điểm và version nằm ở `tblSettlementApproval` (srs-08 §3.3, Q97).

UNI-64 làm phần nền cho các bước trên: migration V20, tài khoản người duyệt của Sở Tài chính, và các lớp Java ánh xạ sáu bảng của phân hệ. Chưa có API hay màn hình.

## 1.3. Tính cấp thiết

- Không có cột `RunVersion` và trạng thái `SUPERSEDED` thì tính lại sẽ ghi đè sao kê nhà vận hành đã xác nhận, mất căn cứ đối soát.
- Chỉ khóa ở tầng ứng dụng thì một câu `INSERT`, `UPDATE` hay `DELETE` sai, kể cả câu chuyển dòng kỳ sang kỳ khác hay hạ version, vẫn đổi được số đã duyệt. Trigger ở cơ sở dữ liệu xét từng dòng mà câu lệnh chạm tới và từ chối các câu đó, dù câu đến từ ứng dụng hay từ người gõ SQL trực tiếp (SPECS B15, B16, B28, B29). Trigger không xét `TRUNCATE` hay việc chủ bảng tắt trigger.
- Sửa số sau khi kế toán nhà vận hành đã xác nhận, hay sau khi cấp 1 đã duyệt, làm người sau duyệt một con số người trước chưa thấy. Vì vậy số của sao kê và dòng kỳ khóa ngay khi ghi, số của kỳ khóa từ lúc trình duyệt; sai thì tính lại thành version mới (Q14).
- Nhật ký duyệt là bằng chứng ai đã duyệt version nào. Lượt duyệt chỉ được thêm, không sửa, không xóa (Q16).
- Cấp 2 có hai cơ quan duyệt độc lập. Cần bảng cấu hình và vai trò `FINANCE_APPROVER` để biết lượt duyệt nào đáp ứng dòng nào.

## 1.4. Công nghệ

### 1.4.1. Server

- **Spring Boot 3.4**, Java 21. Entity JPA dùng Lombok, enum ghi tên vào cột (`@Enumerated(STRING)`), tiền là `Long`.
- Hibernate kiểm entity khớp lược đồ lúc khởi động (`ddl-auto=validate`).

### 1.4.2. Giao diện website

Spec không nêu phần này. UNI-64 không có màn hình.

### 1.4.3. Cơ sở dữ liệu

PostgreSQL 16, lược đồ quản lý bằng Flyway. UNI-64 thêm một migration V20: cột version và xác nhận, hai bảng mới `tblApprovalPolicy` và `tblStatementEvidence`, bốn trigger PL/pgSQL (ba trigger khóa kỳ, sao kê, dòng kỳ và một trigger giữ nhật ký duyệt chỉ thêm), vai trò thứ 12.

Kết đoạn: UNI-64 đặt các luật "không sửa số đã ghi và đã duyệt", "giữ nguyên version cũ" và "nhật ký duyệt chỉ thêm" vào chính cơ sở dữ liệu, để mọi task bù trừ sau đều chạy trên một nền đã khóa.
