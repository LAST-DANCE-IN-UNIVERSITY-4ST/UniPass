Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-68
Nguồn tham chiếu: `.vibe/UNI-68/SPECS.md`, `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-06, 07, 15, 16, 22, 26, 27, 28; `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-04, 10; `docs/database/08-revenue-clearing.md` §4.8, §4.11, §4.12

# Chương 1 — Cơ sở lý thuyết và khảo sát quy trình trình duyệt và phê duyệt thanh toán bù trừ

Quy trình thanh toán quyết toán doanh thu vận tải hành khách công cộng là mắt xích pháp lý và tài chính then chốt trong chuỗi giá trị của hệ thống vé điện tử liên thông UniPass. Sau khi kỳ quyết toán được lập, tính toán phân bổ doanh thu (UNI-66) và các đơn vị vận hành (nhà xe buýt, đường sắt đô thị) đã hoàn tất đối soát, xác nhận sao kê (UNI-67), kỳ quyết toán phải trải qua quy trình kiểm soát kép (Dual Control / Maker-Checker) với sự tham gia của các cấp có thẩm quyền quản lý nhà nước trước khi được phép giải ngân chi trả.

## 1.1. Khảo sát

### 1.1.1. Căn cứ trong nước

Theo quy định quản lý tài chính công và cơ chế đặt hàng dịch vụ công ích vận tải hành khách của Ủy ban nhân dân thành phố Hà Nội (các quyết định hướng dẫn thực hiện Luật Ngân sách Nhà nước và Quyết định số 3680/QĐ-UBND), dòng tiền trợ giá và doanh thu vé liên thông nhiều phương thức bắt buộc phải chịu sự giám sát đa ngành:
1. **Đơn vị vận hành và Trung tâm điều hành**: Đối soát chi tiết sản lượng chuyến đi, cự ly vận hành thực tế và xác nhận số liệu phân bổ.
2. **Cơ quan quản lý chuyên ngành (Sở Giao thông Vận tải / Sở Giao thông vận tải)**: Thẩm định định mức kinh tế kỹ thuật, sản lượng dịch vụ vận tải công cộng theo hợp đồng đặt hàng.
3. **Cơ quan quản lý tài chính (Sở Tài chính)**: Kiểm tra dự toán, định mức trợ giá ngân sách khi kỳ quyết toán phát sinh khoản chi trợ giá từ ngân sách thành phố.

Để đảm bảo minh bạch, không để xảy ra thất thoát ngân sách hoặc xung đột lợi ích, quy trình phê duyệt quyết toán phải tuân thủ nghiêm ngặt nguyên tắc: **Người lập kỳ quyết toán tuyệt đối không được tự phê duyệt kết quả do mình tạo ra**.

### 1.1.2. Tham khảo quốc tế

- **Hệ thống Oyster / Contactless của Transport for London (TfL)**: Quy định quy trình đối soát bù trừ đa cấp độc lập. Phòng điều hành bù trừ (Clearing House) lập phương án phân bổ; các nhà vận hành xe buýt độc lập (Go-Ahead, Arriva, Stagecoach) ký biên bản xác nhận; sau đó Ban Tài chính TfL thẩm định và phê duyệt trước khi lập lệnh thanh toán qua ngân hàng trung ương.
- **Mạng lưới TransitLink ABT (Singapore)**: Áp dụng quy tắc kiểm soát hai cấp cấu hình động dựa trên chính sách (`Approval Policy`). Cấp 1 do Trung tâm điều hành giao thông (LTA Transit Operations) xác nhận tính hợp lệ của dữ liệu giao dịch; cấp 2 do Hội đồng giao thông công cộng (PTC) phê duyệt phân bổ doanh thu. Khi phát sinh trợ giá cho đối tượng chính sách (học sinh, người cao tuổi, người có thu nhập thấp), đại diện cơ quan phụ trách ngân sách bắt buộc phải tham gia phê duyệt cấp 2.

## 1.2. Mô tả bài toán

Nhiệm vụ UNI-68 giải quyết bài toán kiểm soát quy trình trình duyệt và phê duyệt đa cấp theo cấu hình động cho kỳ quyết toán doanh thu bù trừ tháng (`tblSettlementRun`), bao gồm các nghiệp vụ cốt lõi:

1. **Trình duyệt kỳ quyết toán (`POST /settlement-runs/{id}/submit`)**:
   - Chỉ người tạo kỳ ban đầu (`maker`, tài khoản có quyền `SETTLEMENT:RUN` và định danh trùng khớp với `CalculatedBy`) mới có quyền trình duyệt kỳ (UP-CLR-07).
   - Điều kiện tiên quyết: Kỳ phải ở trạng thái `CALCULATED`. Toàn bộ các bản sao kê nhà vận hành (`tblOperatorStatement`) của phiên bản hiện tại (`RunVersion`) phải ở trạng thái đã xác nhận (`CONFIRMED`). Nếu còn sao kê ở trạng thái dự thảo (`DRAFT`) hoặc đang tranh chấp (`DISPUTED`), hệ thống kiên quyết từ chối với HTTP 409 Conflict (`SETTLEMENT_STATEMENTS_NOT_CONFIRMED`).
   - Kiểm tra tính toàn vẹn dữ liệu: Hệ thống tính lại mã băm đầu vào `InputDataHash` từ toàn bộ phân bổ vé tháng (`tblPassAllocation`) và vé lượt (`tblRide`). Nếu mã băm bị lệch so với thời điểm tính toán, kỳ bị giữ nguyên ở `CALCULATED` và trả về HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`).
   - Khi thỏa mãn đầy đủ điều kiện, kỳ chuyển sang trạng thái chờ duyệt `PENDING_APPROVAL`.

2. **Mô hình chính sách phê duyệt hai cấp (`tblApprovalPolicy`)**:
   - Cấu hình phê duyệt được lưu trữ trong bảng `tblApprovalPolicy`, định nghĩa rõ cấp duyệt (`StepNo`), vai trò bắt buộc (`RequiredRoleCode`), loại tổ chức (`RequiredOrganizationType`), tính chất bắt buộc (`IsMandatory`) và điều kiện áp dụng (`AppliesWhen`):
     - **Cấp 1 (Step 1)**: Trung tâm Quản lý & Điều hành giao thông công cộng (`FMC`), yêu cầu vai trò `CLEARING_APPROVER`, loại tổ chức `CLEARING_CENTER`. Áp dụng cho mọi kỳ (`ALWAYS`). Khi cấp 1 duyệt xong, kỳ chuyển sang `LEVEL_1_APPROVED`.
     - **Cấp 2 (Step 2)**: Cơ quan quản lý nhà nước gồm Sở Giao thông Vận tải (`SGTVT`), yêu cầu vai trò `REGULATOR_APPROVER`, loại tổ chức `REGULATOR` (áp dụng `ALWAYS`).
     - **Duyệt trợ giá ở cấp 2**: Khi kỳ có trợ giá ngân sách (`TotalSubsidyVnd > 0`), chính sách yêu cầu bắt buộc phải có thêm Sở Tài chính (`STC`), vai trò `FINANCE_APPROVER`, loại tổ chức `FINANCE_AUTHORITY` cùng phê duyệt (`HAS_SUBSIDY`).
   - Kỳ chỉ được chuyển sang trạng thái `APPROVED` khi toàn bộ các chính sách áp dụng của cấp 2 đều đã được phê duyệt. Khi kỳ chuyển sang `APPROVED`, toàn bộ các bản sao kê `CONFIRMED` của phiên bản hiện tại được chuyển sang trạng thái cuối cùng `FINAL` (chốt doanh thu, khóa vĩnh viễn không thể thay đổi).

3. **Nguyên tắc kiểm soát an toàn và tính toàn vẹn (Dual Control & Maker-Checker)**:
   - **Người lập không tự duyệt**: Nếu tài khoản tạo kỳ bấm duyệt hoặc từ chối, hệ thống từ chối ngay với HTTP 422 Unprocessable Entity (`MAKER_CANNOT_APPROVE`). Kiểm tra này được ưu tiên hàng đầu, chạy trước kiểm tra vai trò.
   - **Không trùng người duyệt**: Mọi người duyệt trong cùng một phiên bản kỳ (`RunVersion`) phải là các cá nhân khác nhau (`APPROVER_ALREADY_DECIDED` - 409). Một người đã duyệt cấp 1 không thể tiếp tục duyệt cấp 2.
   - **Khớp đúng thẩm quyền**: Người duyệt phải có vai trò và thuộc loại tổ chức tương ứng với chính sách của cấp hiện tại. Nếu cán bộ Sở Giao thông Vận tải duyệt cấp 1 hoặc cán bộ FMC duyệt cấp 2, hệ thống từ chối với HTTP 403 Forbidden (`APPROVAL_POLICY_NOT_MATCHED`).
   - **Tự động từ chối khi dữ liệu đầu vào biến động**: Nếu trong quá trình kỳ đang chờ duyệt (`PENDING_APPROVAL` hoặc `LEVEL_1_APPROVED`), dữ liệu đầu vào (vé, chuyến đi) bị thay đổi dẫn đến sai lệch mã băm `InputDataHash`, lượt duyệt bị từ chối; hệ thống tự động cập nhật trạng thái kỳ sang `REJECTED`, ghi nhận lý do `Notes = "dữ liệu đầu vào đã đổi"` trong một giao dịch độc lập được commit ngay (`REQUIRES_NEW`), ghi `tblSystemLog`, và trả về HTTP 409 Conflict (`SETTLEMENT_INPUT_DATA_CHANGED`).

4. **Từ chối phê duyệt (`POST /settlement-runs/{id}/reject`) và Tính lại kỳ**:
   - Cán bộ có quyền phê duyệt có quyền từ chối kỳ. Bắt buộc phải cung cấp lý do từ chối (tối đa 500 ký tự); nếu để trống, hệ thống từ chối với HTTP 400 Bad Request (`APPROVAL_REJECT_REASON_REQUIRED`).
   - Kỳ chuyển sang trạng thái `REJECTED`, trường `Notes` lưu lý do từ chối gần nhất, lịch sử được bảo lưu trong `tblSettlementApproval` và `tblSystemLog`.
   - Kỳ ở trạng thái `REJECTED` cho phép người tạo kỳ thực hiện tính toán lại (`recalculateRun`), tăng `RunVersion` lên phiên bản mới và sinh bộ sao kê dự thảo mới để rà soát lại từ đầu.

5. **Truy vết lịch sử phê duyệt (`GET /settlement-runs/{id}/approvals`)**:
   - Cung cấp API tra cứu toàn bộ tiến trình và lịch sử các lượt phê duyệt/từ chối của kỳ theo thứ tự phiên bản mới nhất. Cho phép cán bộ điều hành (`SETTLEMENT:RUN`) và cán bộ phê duyệt (`SETTLEMENT:APPROVE`) theo dõi; kế toán nhà vận hành không được cấp quyền xem.

## 1.3. Tính cấp thiết

- **Bảo vệ an toàn ngân sách thành phố**: Đảm bảo mọi khoản tiền trợ giá vận tải hành khách công cộng đều được thẩm tra chặt chẽ bởi liên ngành (Trung tâm vận hành, Sở Giao thông Vận tải, Sở Tài chính) trước khi chi trả.
- **Ngăn chặn gian lận và xung đột lợi ích**: Cơ chế phân tách trách nhiệm (Separation of Duties) loại bỏ hoàn toàn khả năng người tính toán tự hợp thức hóa số liệu thanh toán.
- **Bảo toàn dữ liệu tự động**: Cơ chế kiểm tra mã băm SHA-256 thời gian thực ngăn ngừa tình trạng số liệu bị can thiệp ngầm trong thời gian chờ duyệt.
- **Tuân thủ tiêu chuẩn kiểm toán quốc tế**: Mọi bước chuyển trạng thái, thông tin người quyết định, thời điểm và ý kiến phê duyệt/từ chối đều được lưu trữ bất biến phục vụ công tác thanh tra, kiểm toán.

## 1.4. Công nghệ

### 1.4.1. Server
- **Spring Boot 3.4**, Java 21, Spring Security với kiến trúc phân tầng inward dependencies.
- Tách biệt logic xác định chính sách phê duyệt vào lớp tính toán thuần túy `SettlementApprovalCalculator` (pure domain logic, không Spring context, không I/O).
- Xử lý giao dịch độc lập qua `SettlementRunRejectHelper` sử dụng `Propagation.REQUIRES_NEW` đảm bảo việc tự động chuyển trạng thái `REJECTED` khi lệch hash luôn được ghi nhận bền vững vào cơ sở dữ liệu kể cả khi giao dịch chính bị rollback bởi exception 409.

### 1.4.2. Cơ sở dữ liệu
- **PostgreSQL 16**, Flyway migration V01–V20. Sử dụng các bảng `tblApprovalPolicy`, `tblSettlementApproval`, `tblSettlementRun`, `tblOperatorStatement`.
- Ràng buộc toàn vẹn cơ sở dữ liệu: Khóa ngoại phức hợp `FK_tblSettlementApproval_PolicyStep`, trigger `unipass_settlement_run_lock()`, và ràng buộc duy nhất `UX_tblSettlementApproval_Approved` ngăn chặn duyệt trùng lặp ở tầng CSDL.

