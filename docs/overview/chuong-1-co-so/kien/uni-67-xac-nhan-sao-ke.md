Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: `.vibe/UNI-67/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md` v0.3, `docs/database/08-revenue-clearing.md` §4.10, §4.12, §6, `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-11

# Chương 1 — Xác nhận sao kê và tệp bằng chứng

Phần này mô tả quy trình đối soát giữa đơn vị vận hành (nhà xe buýt, metro) và trung tâm điều hành bù trừ: cách kế toán xem sao kê theo phạm vi tổ chức của mình, tải lên hồ sơ bằng chứng số liệu, thực hiện xác nhận hoặc từ chối kèm lý do tranh chấp, và quy trình tính lại kỳ khi phát sinh sai lệch.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Quyết định số 3680/QĐ-UBND của Ủy ban nhân dân thành phố Hà Nội quy định rõ trách nhiệm của các đơn vị cung ứng dịch vụ vận tải hành khách công cộng trong việc đối soát dữ liệu doanh thu, sản lượng lượt đi và cự ly vận hành theo định kỳ đối chiếu hàng tháng (Điều 15.4 và Điều 19.1). Khi phát hiện sai lệch số liệu giữa hệ thống bán vé tập trung và nhật trình của nhà vận hành, đơn vị có quyền gửi khiếu nại đối soát kèm tài liệu kiểm chứng hợp lệ trước khi cấp có thẩm quyền phê duyệt phân bổ thanh toán.

### 1.1.2. Tham khảo quốc tế

Hệ thống thanh toán giao thông liên thông London (Transport for London - TfL) và mạng lưới đối soát bù trừ Singapore (TransitLink ABT) đều áp dụng cơ chế xác nhận sao kê đa cấp: mỗi bên đối tác vận tải (Bus Operator / Train Operating Company) có cổng thông tin riêng để tra cứu sao kê theo phạm vi đơn vị, tải lên các biên bản đối chiếu sản lượng chuyến đi (`evidence files`) dưới dạng tệp tin số có kiểm tra tính toàn vẹn chữ ký/mã băm SHA-256, và quy định nghiêm ngặt việc khóa chứng từ sau khi đã gửi tranh chấp (`dispute`).

## 1.2. Mô tả bài toán

Sau khi kỳ bù trừ tháng được lập và tính toán (UNI-66), hệ thống tạo ra các bản sao kê nhà vận hành (`tblOperatorStatement`) ở trạng thái dự thảo (`DRAFT`), mỗi tổ chức tham gia bù trừ nhận một bản sao kê. UNI-67 giải quyết các bài toán nghiệp vụ tiếp theo:

1. **Xem sao kê theo phạm vi tổ chức (`OWN_ORGANIZATION`)**:
   - Kế toán của đơn vị vận hành (vai trò `OPERATOR_ACCOUNTANT`, quyền `STATEMENT:CONFIRM`, `SETTLEMENT:READ`) chỉ được xem sao kê của chính đơn vị mình (UP-IAM-11, UP-CLR-19). Ví dụ: Kế toán Metro Hà Nội không thể xem sao kê của Transerco (bị từ chối HTTP 403 `UNAUTHORIZED`).
   - Cán bộ trung tâm bù trừ (`CLEARING_OPERATOR`, `CLEARING_APPROVER`) và cơ quan quản lý được xem toàn bộ sao kê của các đơn vị để tổng hợp số liệu.
   - Sao kê chi tiết hiển thị đầy đủ tổng hợp sản lượng theo từng tuyến vận hành: mã tuyến (`RouteCode`), tên tuyến, phương thức vận tải (Buýt/Metro), tổng lượt hành khách (`BoardingsCount`), tổng cự ly hành trình tính bằng mét và km (`TotalDistanceM`, `TotalDistanceKm`), cùng số tiền được phân bổ (`AmountVnd`).

2. **Xác nhận hoặc từ chối sao kê kèm lý do**:
   - Khi số liệu khớp đúng, kế toán thực hiện xác nhận (`CONFIRM`): sao kê chuyển sang trạng thái `CONFIRMED`, ghi nhận định danh người duyệt (`ConfirmedBy`), thời điểm duyệt (`ConfirmedAt`) và ghi chú xác nhận (`ConfirmComment`).
   - Khi phát hiện sai lệch số liệu, kế toán thực hiện từ chối/tranh chấp (`DISPUTE`): bắt buộc phải cung cấp lý do từ chối (tối đa 500 ký tự); sao kê chuyển sang trạng thái `DISPUTED`.
   - Nguyên tắc khóa an toàn: Chỉ cần có ít nhất một sao kê bị từ chối (`DISPUTED`), toàn bộ kỳ thanh toán bù trừ phải dừng lại ở trạng thái `CALCULATED`, tuyệt đối không được phép chuyển tiếp sang quy trình trình duyệt 2 cấp (UP-CLR-13, UP-CLR-14).

3. **Tính lại kỳ bù trừ (`recalculations`)**:
   - Khi có sao kê bị tranh chấp, chỉ người tạo kỳ ban đầu (`maker`, tài khoản `CLEARING_OPERATOR`) mới có quyền kích hoạt tính toán lại kỳ (UP-CLR-14).
   - Hệ thống tăng số phiên tính `RunVersion` lên 1 đơn vị (`RunVersion + 1`). Bộ sao kê và các dòng quyết toán của phiên cũ được cập nhật trạng thái `SUPERSEDED` (được bảo vệ bởi trigger cơ sở dữ liệu `TRG_tblOperatorStatement_Lock`), bảo lưu toàn bộ lịch sử tranh chấp và ý kiến từ chối.
   - Hệ thống tạo bộ sao kê và dòng chi tiết mới ở trạng thái `DRAFT` cho phiên mới. Người dùng có quyền tra cứu lại đầy đủ dữ liệu của các phiên bản cũ thông qua tham số `version`.

4. **Quản lý tệp tài liệu bằng chứng (`tblStatementEvidence`)**:
   - Cung cấp giao diện trừu tượng `EvidenceStorage` và bản triển khai lưu trữ đám mây `SupabaseEvidenceStorage` trên Supabase Storage, cấu hình linh hoạt qua biến môi trường (`SUPABASE_URL`, `SUPABASE_KEY`, `SUPABASE_STORAGE_BUCKET`, `EVIDENCE_MAX_FILE_SIZE_BYTES`, `EVIDENCE_MAX_FILES_PER_STATEMENT`).
   - Kiểm tra nghiêm ngặt tính hợp lệ của tệp: chỉ chấp nhận định dạng `application/pdf`, `image/png`, `image/jpeg` (từ chối tệp `.docx`, `.txt`); dung lượng không vượt quá 5 MB (5.242.880 bytes); tối đa 5 tệp cho mỗi bản sao kê.
   - Tự động tính toán mã băm SHA-256 chuẩn để đảm bảo tính toàn vẹn, chống chỉnh sửa giả mạo chứng từ.
   - Cơ chế bảo mật và toàn vẹn: Tệp tải lên chỉ thuộc về đơn vị đó, tổ chức khác không được tải về (`403 UNAUTHORIZED`); tệp chỉ được phép xóa khi sao kê còn ở trạng thái `DRAFT`; sau khi sao kê đã được gửi xác nhận hoặc từ chối (`DISPUTED`/`CONFIRMED`), toàn bộ tệp bằng chứng bị đóng băng (không được xóa, không được thay thế).

## 1.3. Tính cấp thiết

- Đảm bảo quyền tự chủ và bảo mật thông tin tài chính giữa các doanh nghiệp vận tải cạnh tranh trên cùng địa bàn thành phố (Transerco và Hanoi Metro).
- Tách bạch rõ ràng trách nhiệm pháp lý: mọi ý kiến phản đối số liệu phân bổ đều có chứng từ đính kèm với mã băm toàn vẹn, ngăn chặn việc chối bỏ trách nhiệm.
- Kiểm soát quy trình thanh quyết toán ngân sách nhà nước: ngăn chặn tình trạng phê duyệt thanh toán khi các bên thụ hưởng chưa đạt được thỏa thuận đối soát.
- Cơ chế bảo lưu đa phiên bản (`RunVersion`, `SUPERSEDED`) giúp kiểm toán nhà nước có thể truy vết toàn bộ quá trình biến động số liệu qua các lần tính lại.

## 1.4. Công nghệ

### 1.4.1. Server
- **Spring Boot 3.4**, Java 21, Spring Security 6 với RBAC kết hợp phân quyền theo phạm vi tổ chức (`OWN_ORGANIZATION`).
- Tách biệt kiểm tra nghiệp vụ tính toán thuần túy vào lớp `EvidenceValidator` (tính SHA-256, kiểm tra định dạng MIME, kích thước, số lượng tệp, quy đổi km), không phụ thuộc I/O.
- Lưu trữ tệp tin độc lập thông qua giao diện `EvidenceStorage` và `SupabaseEvidenceStorage` kết nối trực tiếp với Supabase Storage REST API.
- API chuẩn RESTful, trả về định dạng `ApiResponse<T>`, ghi vết chi tiết vào `tblSystemLog`.

### 1.4.2. Giao diện website
- Spec không nêu phần giao diện ở task này. Các màn hình đối soát sao kê sẽ được tích hợp vào hệ thống web sau.

### 1.4.3. Cơ sở dữ liệu
- PostgreSQL 16, sử dụng các bảng `tblOperatorStatement`, `tblSettlementLine`, `tblStatementEvidence` được định nghĩa trong Flyway migration V20.
- Tuân thủ chặt chẽ ràng buộc trigger `TRG_tblOperatorStatement_Lock` (chỉ cho phép chuyển trạng thái sang `SUPERSEDED` khi phiên bản mới ra đời) và trigger `TRG_tblStatementEvidence_Lock`.

Kết đoạn: UNI-67 hoàn thiện mắt xích đối soát tài chính quan trọng trong phân hệ Chia & Duyệt, cho phép các đơn vị vận tải chủ động xác nhận quyền lợi doanh thu, đính kèm chứng từ pháp lý và bảo vệ tính minh bạch của toàn bộ chuỗi thanh quyết toán UniPass.

