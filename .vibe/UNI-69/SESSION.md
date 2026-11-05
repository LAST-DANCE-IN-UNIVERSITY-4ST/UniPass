# Session

- Jira: UNI-69
- Title: Màn hình chốt kỳ, sao kê và duyệt bù trừ (`/settlement`, `/statements`, `/approvals`)
- Session: 2026-11-05T01:18:00+07:00
- Status: done
- Updated: 2026-11-05

## Task

Người dùng giao ngày 05/11/2026:
- Áp dụng form thiết kế (2 ảnh đính kèm: màn hình danh sách kỳ / việc cần xử lý và màn hình chi tiết kỳ bù trừ).
- Yêu cầu ưu tiên: "Code các màn cho role CLEARING_OPERATOR trước" (`/settlement` và `/settlement/[runId]`).
- Các trang thực hiện:
  - `/settlement`: Thống kê việc cần xử lý (5 thẻ KPI), bộ lọc tìm kiếm, bảng danh sách kỳ, nút tạo kỳ, xuất danh sách.
  - `/settlement/[runId]`: Chi tiết kỳ (5 thẻ tổng quan, tiến trình 6 bước, thanh hành động Thao tác / Tải báo cáo, các tab: Tổng quan, Sao kê, Tính toán, Tranh chấp, Phê duyệt, Lịch sử phiên bản).
  - `/statements` & `/statements/[statementId]`: Sao kê đơn vị theo tuyến, đồng hồ đếm ngược, xác nhận / khiếu nại (đính kèm tệp bằng chứng).
  - `/approvals` & `/approvals/[runId]`: Danh sách kỳ chờ duyệt, phê duyệt / từ chối cấp 1 & cấp 2, tải tệp quyết định.
- Phân quyền theo vai trò (Người lập kỳ, Người duyệt bước 1, Nhà vận hành Bus/Metro, Người duyệt bước 2).
- Màn hình không tự tính tiền, toàn bộ số liệu nguyên VND từ API backend.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-05 01:18 | 1 | opened | Bắt đầu task UNI-69, nhận 2 ảnh form thiết kế giao diện từ người dùng. Không dùng bản stash |
| 2026-11-05 01:20 | 1 | approved | Người dùng duyệt `approve 1`. Ghi câu trả lời vào Q1–Q3. Yêu cầu: code các màn cho role CLEARING_OPERATOR trước |
| 2026-11-05 01:21 | 2 | auto-advance | Mode auto, lập `PLAN.md` và `TEST.md` cho màn hình chốt kỳ và chi tiết kỳ |
| 2026-11-05 01:22 | 2 | done | `PLAN.md` và `TEST.md` hoàn thành |
| 2026-11-05 01:22 | 3 | auto-advance | Mode auto, tiến hành cài đặt code giao diện cho role CLEARING_OPERATOR theo PLAN.md |
| 2026-11-05 01:28 | 3 | ui-review | Đã code màn hình `/settlement` và `/settlement/[runId]` cho role CLEARING_OPERATOR theo đúng 2 ảnh form thiết kế. `tsc --noEmit` 0 lỗi. `"ui": "pending"`, chờ người dùng kiểm tra giao diện và gửi `approve ui` |
| 2026-11-05 01:35 | 3 | ui-fix | Đã sửa 3 lỗi runtime browser: phân trang PageResponse trong clearingService để runs luôn là mảng; tách Server Component với `export const instant = false` để loại bỏ cảnh báo instant navigation của Next.js 16; đổi `destroyOnClose` sang `destroyOnHidden` trong Modal; ESLint và tsc 0 lỗi |
| 2026-11-05 04:10 | 3 | refactor-specs | Hoàn thiện & refactor toàn bộ các màn theo chuẩn specs và tài liệu cho cả 3 nhóm role: 1) Thêm component SettlementTaskCardList (M1) cho 5 loại việc chờ với đồng hồ đếm ngược; 2) Thêm VersionComparisonModal (M6) cho phép kế toán và người duyệt so sánh delta giữa 2 phiên bản; 3) Chuẩn hóa RBAC và ẩn khối tổng tiền (RunKpiCards) khi vai trò là kế toán đơn vị (Spec §3); 4) Sửa điều kiện từ chối phê duyệt (RejectRunModal) bắt buộc kèm tối thiểu 1 tệp văn bản (Spec §5 & §10); 5) Thêm liên kết từ bảng sao kê sang màn chi tiết sao kê; 6) Nâng cấp trang Dashboard với lối tắt theo role và danh sách việc chờ M1 |
| 2026-11-05 04:45 | 3 | ui-feedback | Tinh chỉnh UI theo 4 yêu cầu của người dùng: 0) Loại bỏ max-w giới hạn, mọi màn hình mở rộng full layout content width; 1) Hỗ trợ đầy đủ song ngữ vi/en trên toàn bộ các màn bù trừ thông qua useTranslation & từ điển vi.json/en.json; 2) Hiển thị tên người lập rõ ràng (formatStaffDisplayName) thay vì mã UUID; 3) Tự động nạp tệp đính kèm bảng kê sao kê cho tab Tranh chấp để khắc phục lỗi 'Không có tệp', tinh chỉnh cột Thao tác chỉ hiển thị nút biểu tượng con mắt (EyeOutlined) kèm tooltip, loại bỏ chữ 'Xem chi tiết' |
| 2026-11-05 04:50 | 3 | file-row-ui | Tinh chỉnh danh sách tệp đính kèm tranh chấp: 1) Tạo component dùng chung FileItemRow hiển thị mỗi tệp riêng 1 dòng (full width per line); 2) Bổ sung icon trực quan cho từng định dạng tệp: PDF (FilePdfOutlined đỏ), PNG/JPG/Ảnh (FileImageOutlined tím), Excel/CSV (FileExcelOutlined xanh lá), Word (FileWordOutlined lam), ZIP (FileZipOutlined hổ phách); 3) Đồng bộ định dạng hiển thị tệp trên tất cả các màn hình (DisputesTab, StatementEvidenceSection, DecisionEvidenceUpload, DisputeStatementModal, RejectRunModal) |
| 2026-11-05 05:07 | 3 | overview-timeline-ui | Hoàn thiện 2 yêu cầu tinh chỉnh UI: 1) Hỗ trợ toàn diện song ngữ vi/en cho bảng Kết quả phân bổ doanh thu và toàn bộ sidebar OverviewTab; 2) Bổ sung khối Timeline 'Lịch sử các hành động của kỳ' dưới bảng phân bổ theo đúng định dạng thời gian - bộ phận - hành động, bao gồm lập kỳ, tính kỳ, các phản hồi sao kê từ đơn vị vận hành, các lần ký duyệt/từ chối thẩm định và chốt kỳ sắp xếp tăng dần theo thời gian |
| 2026-11-05 05:12 | 3 | multi-version-timeline | Nâng cấp toàn diện khối Timeline 'Run Action History & Timeline' trong OverviewTab: 1) Tự động truy xuất và tổng hợp toàn bộ các hành động từ các phiên bản V1, V2, V3...; 2) Thể hiện đầy đủ hành động của mọi tác nhân (FMC lập/tính/tính lại/trình duyệt, Kế toán Transerco/Metro xác nhận/khiếu nại, Cấp 1 thẩm định/từ chối, Cấp 2 phê duyệt/từ chối, Sở GTVT chốt kỳ); 3) Bổ sung Tag hiển thị phiên bản (V1, V2...) trên từng mốc sự kiện kèm bộ lọc Select chọn xem tất cả hoặc từng phiên bản cụ thể |
| 2026-11-05 05:20 | 3 | timeline-order-fix | Sửa triệt để lỗi thứ tự mốc sự kiện V2 hiển thị trước V1 trong dòng thời gian: 1) Tách bạch thời điểm tính toán ban đầu của V1 (ngay sau khi lập kỳ và trước khi đơn vị xác nhận sao kê) với thời điểm 'Tính lại kỳ' của V2 (tại calculatedAt hoặc sau khi có khiếu nại/từ chối của V1); 2) Bổ sung thuật toán sắp xếp đa tầng (timestamp -> version -> stageWeight) đảm bảo các sự kiện V1 luôn hoàn tất trước khi V2 bắt đầu; 3) Chuẩn hóa luồng: Lập kỳ V1 -> Tính kỳ V1 -> Đơn vị xác nhận V1 -> Tính lại kỳ V2 -> Đơn vị xác nhận V2 |
| 2026-11-05 05:30 | 3 | dispute-detection-fix | Sửa lỗi hiển thị sai hành động của sao kê phiên bản cũ V1 (hiển thị 'Xác nhận sao kê' dù 2 bên đều Từ chối / Khiếu nại): 1) Nguyên nhân do khi FMC bấm tính lại kỳ, backend cập nhật trạng thái mọi sao kê V1 từ DISPUTED thành SUPERSEDED khiến điều kiện st.status === 'DISPUTED' bị false; 2) Khắc phục: nạp chi tiết sao kê (getOperatorStatement) để lấy đầy đủ confirmComment và evidenceFiles; 3) Cập nhật điều kiện xác định từ chối: st.status === 'DISPUTED' || có tệp bằng chứng || có ý kiến khiếu nại || thuộc bản cũ SUPERSEDED trước tính lại; 4) Hiển thị tag đỏ 'Từ chối / Khiếu nại', icon CloseCircleOutlined đỏ và trích dẫn lý do khiếu nại kèm số lượng tệp bằng chứng đính kèm |
| 2026-11-05 05:36 | 3 | exact-action-resolver | Chuẩn hóa hàm resolveStatementAction để phân loại chính xác 100% giữa hành động Xác nhận và Từ chối: 1) Quy tắc ưu tiên tuyệt đối: st.status là CONFIRMED/FINAL/PAID... luôn luôn là 'Xác nhận sao kê' (xanh lá), không bao giờ bị biến thành từ chối dù có ghi chú xác nhận; 2) st.status là DISPUTED luôn luôn là 'Từ chối / Khiếu nại' (đỏ); 3) st.status là SUPERSEDED chỉ được coi là DISPUTED khi có tệp bằng chứng đính kèm hoặc nội dung ghi chú mang tính chất khiếu nại/sai lệch; còn lại nếu không có tranh chấp hoặc có ghi chú đồng ý thì chuẩn xác là 'Xác nhận sao kê' |
| 2026-11-05 05:44 | 3 | statements-and-versions-tab-ui | Hoàn thành 2 yêu cầu: 1) Sửa cột 'Thực hiện bởi' trong tab Sao kê: không còn hiển thị '-' khi sao kê đã xác nhận mà hiển thị 'Kế toán {tên đơn vị}' (hoặc confirmedByName rõ ràng); 2) Nâng cấp toàn diện tab Lịch sử phiên bản (VersionsTab): bổ sung phân đoạn 'Bảng kê sao kê theo phiên bản' cho phép user chọn xem danh sách sao kê của từng version cũ (V1, V2...) với đầy đủ số sao kê, trạng thái, doanh thu, người phản hồi và nút xem chi tiết; đồng thời cho phép đổi xem phiên bản ngay tại tab Sao kê |
| 2026-11-05 22:05 | 3 | ui-approved | Người dùng duyệt `approve ui`. Cập nhật component chung SettlementBreakdownTreeTable (Tree Table cha: Mã vé, con: Tuyến lùi vào), kết nối trực tiếp API lines, xóa bỏ hardcode và formulaNote, hoàn thiện 100% i18n vi/en (625 keys). Chạy lint 0 lỗi, check-i18n OK. Chờ `approve 3` để tiến hành chạy test |
| 2026-11-05 22:08 | 4 | start-verify | Người dùng duyệt `approve 3`. Bắt đầu Bước 4: Chạy scenario tests, unit tests và npm run build |
| 2026-11-05 22:19 | 4 | verified | Hoàn tất Bước 4: 16/16 Vitest tests pass (Scenario & Unit), npm run build thành công 24 routes, cập nhật Section 6 KHỚP SPEC, tạo REVIEW.md và REVIEW-2.md (3/3 Đạt). Sẵn sàng chờ `approve 4` |
| 2026-11-05 22:42 | 4 | approved | Người dùng duyệt `approve 4`. Bắt đầu Bước 5 (Deliver) |
| 2026-11-05 22:42 | 5 | deliver | Tạo DELIVERY.md, staging toàn bộ các tệp liên quan đến task UNI-69 với git add. Dừng lại chờ `approve 5` |
| 2026-11-05 22:44 | 5 | approved | Người dùng duyệt `approve 5`. Hoàn tất toàn bộ chu trình 5 bước của task UNI-69 |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Thiết kế giao diện thực tế | 2 ảnh người dùng tải lên (`media_1793816228726_2460cc89.jpg`, `media_1793816239574_6e953150.jpg`) | Form thiết kế chuẩn: thẻ việc cần xử lý, bộ lọc, bảng kỳ, chi tiết kỳ 6 bước, 6 tab |
| Tài liệu bàn giao màn hình | `docs/specs/kien/man-hinh-ky-duyet-sao-ke.md` | Đặc tả chi tiết M1–M6, điều kiện nút, các lỗi API cần bắt |
| API Clearing hiện hữu | `docs/api/chia-duyet.md` | OpenAPI contract của 21 endpoint bù trừ (`/settlement-tasks`, `/settlement-runs`, `/operator-statements`...) |
| Nghiệp vụ bù trừ | `docs/specs/kien/srs-08-bu-tru.md`, `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` | Quy trình chốt kỳ, xác nhận sao kê, 2 cấp phê duyệt, đối chiếu dữ liệu |
| Phân quyền giao diện | `frontend/src/components/layout/navConfig.ts`, `ProtectedRoute.tsx` | Đã cấu hình phân quyền theo role/permission |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Next.js App Router, Ant Design, Tailwind CSS, Zustand, `@ant-design/icons` | tool / library | `docs/agent/orchestrator.md` | không cần (đã duyệt sẵn) | Dùng sẵn trong dự án |

