Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: `.vibe/UNI-73/SPECS.md`, `.vibe/UNI-73/PLAN.md`, `docs/specs/kien/srs-08-bu-tru.md`, `docs/database/08-revenue-clearing.md` §4.10, §4.14, §9

# Chương 2 — Phân tích và thiết kế đồng bộ quy trình kỳ, sao kê và duyệt

## 2.1. Yêu cầu chức năng

| Ca sử dụng | Tác nhân | Yêu cầu |
|---|---|---|
| Tự xác nhận sao kê quá hạn | Hệ thống | UP-CLR-30: sao kê `DRAFT` của kỳ `CALCULATED` quá 5 ngày kể từ lúc kỳ được tính thì thành `AUTO_CONFIRMED`, do tài khoản `SYSTEM`. Tính như đã xác nhận để trình duyệt |
| Từ chối kèm tệp | Kế toán nhà vận hành, người duyệt | UP-CLR-33: từ chối bắt buộc kèm ít nhất 1 tệp; xác nhận và duyệt tùy chọn |
| So sánh phiên bản | Người lập, người duyệt, nhà vận hành | UP-CLR-31: số tiền theo tổ chức, tuyến, loại doanh thu ở hai phiên bản và chênh lệch |
| Việc chờ | Mọi vai trò | UP-CLR-32: danh sách việc chờ theo quyền, chỉ đọc |
| Đổi tên cơ quan | Quản trị | Sở Giao thông Vận tải thay Sở Xây dựng, mã tổ chức `SGTVT` |

## 2.2. Trạng thái sao kê

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> CONFIRMED : Kế toán xác nhận
    DRAFT --> AUTO_CONFIRMED : Quá 5 ngày không trả lời
    DRAFT --> DISPUTED : Từ chối kèm lý do và tệp
    CONFIRMED --> FINAL : Kỳ APPROVED
    AUTO_CONFIRMED --> FINAL : Kỳ APPROVED
    DRAFT --> SUPERSEDED : Kỳ tính lại
    CONFIRMED --> SUPERSEDED : Kỳ tính lại
    AUTO_CONFIRMED --> SUPERSEDED : Kỳ tính lại
    DISPUTED --> SUPERSEDED : Kỳ tính lại
```

## 2.3. Thiết kế dữ liệu

Không có bảng nào bị xóa, đổi tên hay chuyển. Migration V26 thêm giá trị `AUTO_CONFIRMED`, nới `tblStatementEvidence` để dùng chung cho sao kê và lượt duyệt, và cập nhật dữ liệu mẫu của Sở Giao thông Vận tải.

### Thay đổi so với thiết kế gốc

| Ngày | Bảng, cột | Thay đổi | Lý do (lời người quyết định) | Phương án |
|---|---|---|---|---|
| 04/11/2026 | `tblOperatorStatement.Status` | Thêm `AUTO_CONFIRMED`; sửa CHECK và trigger khóa | Q103 "Đồng ý" | Thêm giá trị |
| 04/11/2026 | `tblStatementEvidence` | `OperatorStatementId` cho phép NULL; thêm `SettlementRunId`, `SettlementApprovalId`; `ContentType` `varchar(100)`; thêm DOCX, XLSX, CSV; trigger khóa tệp đã gắn | Q105 "Dùng chung chỗ lưu tệp ... tối ưu cho cả 2", Q106 "Đồng ý" | Dùng chung một bảng |
| 04/11/2026 | Dữ liệu seed tổ chức, vai trò, nhân viên | `SXD` thành `SGTVT`, tên, mã nhân viên, email | Q102 "Đổi ở tất cả các tài liệu liên quan + tài khoản được seed trong server" | Đổi cả mã và tài khoản |

## 2.4. Phân tích động

```mermaid
sequenceDiagram
    participant J as Việc chạy định kỳ
    participant S as OperatorStatementService
    participant DB as PostgreSQL
    J->>S: autoConfirmOverdueStatements()
    S->>DB: Tìm sao kê DRAFT của kỳ CALCULATED, CalculatedAt <= bây giờ - 5 ngày
    S->>DB: Chuyển sang AUTO_CONFIRMED, ConfirmedBy = SYSTEM
    S->>DB: Ghi tblSystemLog
```

Mỗi sao kê quá hạn được tự xác nhận trong một giao dịch riêng, nên một sao kê lỗi không làm hỏng các sao kê khác; lượt quét sau thử lại. Nếu nhà vận hành trả lời đúng lúc đó, bên ghi sau nhận 409 `CONCURRENT_UPDATE` (mã lỗi mới `ErrorCode.CONCURRENT_UPDATE`, nhánh xử lý khóa lạc quan trong `GlobalExceptionHandler`), không mất dữ liệu (Q16, UP-CLR-34).

Hạn xác nhận là `CalculatedAt` của kỳ cộng 5 ngày theo lịch; đúng 5×24 giờ là quá hạn (Q13). Loại tệp (`ContentType`) lưu bằng chữ thường, tránh vi phạm CHECK phân biệt hoa thường. Kế toán nhà vận hành không đọc được tệp của người duyệt (Q14). Duyệt kỳ gắn mọi tệp chờ của người duyệt đó, kể cả tệp tải để định từ chối (Q15). Tệp chờ không có quyết định được giữ lại: thiết kế, chưa làm job dọn (Q17).

Người duyệt từ chối: tải tệp trước (`POST /settlement-runs/{id}/decision-evidence`), rồi gọi `reject`. Dịch vụ kiểm có ít nhất một tệp chờ của người đó, ghi lượt từ chối và gắn các tệp vào lượt đó.

## 2.5. Thiết kế thành phần

- `StatementDeadlineCalculator`: tính hạn xác nhận và quá hạn (hàm thuần).
- `SettlementVersionComparator`: so sánh hai phiên bản (hàm thuần, phép trừ số nguyên).
- `EvidenceFileStore`: kiểm tra và lưu một tệp, dùng chung cho sao kê và người duyệt.
- `StatementAutoConfirmScheduler`: gọi tự xác nhận theo chu kỳ trong `.env`.
- `SettlementTaskService`: danh sách việc chờ theo quyền.
