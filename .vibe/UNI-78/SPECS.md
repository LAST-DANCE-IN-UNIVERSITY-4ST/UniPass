# UNI-78 — SPECS (step 1)

Task: thêm `RunProgressSteps` (tiến độ sao kê) vào trang `statements/[statementId]`, để nhà vận hành biết sao kê đã đến bước nào.

## 1. Hiện trạng (đọc từ code)

- `StatementDetailScreen.tsx` đã gọi `getSettlementRun(settlementRunId)` nhưng chỉ giữ `run.lines`.
- `RunProgressSteps` (7 bước) cần `SettlementRunDetail` (+ `approvals`); đã dùng ở `RunDetailView` và `ApprovalDetailScreen`.
- `GET /settlement-runs/{id}` (SETTLEMENT:READ): kế toán nhà vận hành chỉ nhận đầu kỳ, không tổng tiền, chỉ sao kê/dòng của đơn vị mình (docs/specs/kien/man-hinh-ky-duyet-sao-ke.md M3).

## 2. Câu hỏi

| # | Câu hỏi | Lựa chọn | Answer |
|---|---|---|---|
| Q1 | Kế toán nhà vận hành chỉ nhận sao kê của đơn vị mình, nên bước 3 chỉ hiện 1 đơn vị (không thấy đơn vị kia). Chấp nhận, hay cần backend trả trạng thái các đơn vị khác? | (a) Chỉ đơn vị mình, không đổi backend. (b) Backend trả thêm trạng thái xác nhận của mọi đơn vị (đổi API/phạm vi, cần nguồn SRS) | (a) Chỉ đơn vị mình, không đổi backend. Duyệt 06/11/2026. |
| Q2 | Danh sách `approvals` (bước 5–6) có trả cho kế toán nhà vận hành không? Nếu không, bước 5–6 chỉ suy ra từ `run.status`, không có thời điểm duyệt | (a) Suy từ status. (b) Backend trả approvals cho vai trò này | (a) Suy từ run.status; dùng approvals nếu backend có trả. Duyệt. |
| Q3 | Bước 1–2 ghi tên "Trung tâm QL&ĐH (FMC)", "Hệ thống DTi": giữ nguyên với nhà vận hành? | Giữ / ẩn bước nội bộ (1,2,4) và chỉ hiện 3,5,6,7 | Giữ nguyên. Duyệt. |
| Q4 | Vị trí trên trang: ngay dưới header, trên KPI sao kê? Hiện cho mọi vai trò xem trang, hay chỉ kế toán nhà vận hành? | Dưới header, mọi vai trò / chỉ OPERATOR_ACCOUNTANT | Dưới header, mọi vai trò. Duyệt. |
| Q5 (đã đổi, xem Q10) | Sao kê `runVersion` cũ (SUPERSEDED) mở từ lịch sử: bảng tiến độ hiển thị theo version của sao kê hay theo version hiện hành của kỳ? | Hiện hành (RunProgressSteps lọc theo `run.runVersion`) / theo sao kê | Version cũ hiển thị tiến độ của đúng version đó (user 06/11/2026): sao kê version N → tiến độ version N, không lấy trạng thái hiện hành của kỳ. |
| Q6 | Phạm vi "fix-bug": ngoài việc thêm tiến độ còn lỗi nào khác ở trang này? | Không / liệt kê | Không có lỗi khác. Duyệt. |
| Q7 | Có sửa `server/**` không (liên quan Q1, Q2)? | Chỉ frontend / có | Chỉ frontend. Duyệt. |

Nguồn khuyến nghị nếu không đổi backend: Q1(a), Q2(a), Q3 giữ nguyên, Q4 dưới header mọi vai trò, Q5 hiện hành, Q7 chỉ frontend.

## 3. Test (đề xuất, chưa có số liệu khóa)

Task không chạm giá/phân bổ nên không cần số liệu khóa. Các case: sao kê DRAFT / CONFIRMED / DISPUTED hiển thị đúng bước; run fetch lỗi thì trang vẫn hiện, ẩn bảng tiến độ.

## 4. Thay đổi sau `approve ui` lần 1 (06/11/2026)

Bảng tiến độ không hiện vì `GET /operator-statements/{id}` không trả `settlementRunId` (frontend không biết run nào để tải). Bảng so sánh phiên bản cùng lỗi gốc.

| # | Câu hỏi | Answer |
|---|---|---|
| Q7' | Có sửa `server/**`? | **Có.** Người dùng duyệt đề xuất C (06/11/2026): backend trả tiến độ trong chính API chi tiết sao kê. Không thêm bảng, cột hay endpoint. Chủ module Chia & Duyệt là Kiên, chính người yêu cầu |
| Q8 | Dạng dữ liệu trả về | Khối `progress` là **dữ kiện thô** (trạng thái run theo version, mốc thời gian, `hasSubsidy`, sao kê và lượt duyệt của version đó), không trả nhãn 7 bước. Nhãn và i18n vẫn ở `RunProgressSteps`, dùng lại nguyên cho 3 màn hình. Khác một chút so với đề xuất "steps[]" để không nhân đôi nhãn ở backend |
| Q9 | Kế toán nhà vận hành thấy gì | Chỉ sao kê của đơn vị mình (Q1), `approvals` rỗng (Q2: không lộ lịch sử duyệt), trạng thái run suy ra ở server. Người dùng khác xem sao kê của mọi đơn vị trong version đó |
| Q10 | Sao kê version cũ `SUPERSEDED`: bước 3 hiện gì? | **Đóng (06/11/2026, người dùng):** thanh tiến độ của sao kê version cũ là thanh **hiện tại** của kỳ. Mọi sao kê, mọi version cùng hiện tiến độ hiện hành của run; không suy ra trạng thái theo version. Q5 đổi tương ứng. Không còn suy đoán DISPUTED/CONFIRMED của version cũ |

## 5. Yêu cầu thêm sau lần xem UI thứ nhất (06/11/2026, người dùng)

Người dùng chưa `approve ui` và thêm hai yêu cầu. Nguồn: lời người dùng. Các mặc định dưới đây do UniBot đề xuất, người dùng có thể đổi.

| # | Yêu cầu / câu hỏi | Answer |
|---|---|---|
| Q11 | Nhà vận hành xem được sao kê version cũ | Danh sách `statements` hiện mọi version của sao kê thuộc đơn vị mình, không chỉ version hiện hành. API đã cho phép (`GET /settlement-runs/{id}/statements?version=` và `GET /operator-statements/{id}` đều theo phạm vi đơn vị, không giới hạn version). Chỉ sửa frontend |
| Q12 | Thẻ tổng kết ở danh sách có tính sao kê version cũ không? | Mặc định: **không**. Sao kê `SUPERSEDED` hiện trong bảng (có bộ lọc trạng thái "Đã thay thế") nhưng không cộng vào tổng doanh thu và không tính "chờ xác nhận" |
| Q13 | Phần so sánh trong chi tiết sao kê | Mặc định: so sánh version **của sao kê đó với version ngay trước** (V*n*-1 → V*n*), hiện ngay trong trang (không chỉ trong cửa sổ), chỉ khi V*n* ≥ 2. Nội dung: doanh thu từng bên của đơn vị, chênh lệch theo tuyến và loại doanh thu. Nhà vận hành chỉ thấy đơn vị mình (backend đã giới hạn). Dùng `GET /settlement-runs/{id}/comparisons`, không đổi backend |
| Q14 | Lỗi có sẵn | `getSettlementComparisons` trả `organizations[].lines` lồng nhau, trong khi frontend đọc `lines` phẳng và `organizationName`, `routeCode`: cửa sổ so sánh hiện tại không hiển thị dòng nào. Chuẩn hóa ở `clearingService` để sửa cả cửa sổ cũ và phần mới |

## 6. In báo cáo PDF (06/11/2026, người dùng)

Nguồn: lời người dùng. Docs/specs chưa có yêu cầu này. Đây là mở rộng ngoài SRS, ghi để Kiên (chủ module Chia & Duyệt) theo dõi.

| # | Câu hỏi | Answer |
|---|---|---|
| Q15 | Màn và role | Duyệt đề xuất: (1) báo cáo chi tiết sao kê một đơn vị ở `statements/[id]`; (2) báo cáo chi tiết kỳ toàn bộ đơn vị ở `settlement/[id]` và `approvals/[id]`. Mỗi role chỉ in dữ liệu API trả cho role đó (nhà vận hành chỉ thấy đơn vị mình). Dashboard không làm |
| Q16 | Nội dung | Người dùng: hiện đầy đủ tuyến, đơn vị, cự ly… thống kê chi tiết. Báo cáo gồm: thông tin kỳ/đơn vị/version, số liệu tổng, bảng theo tuyến (mã vé, chủ vé, tuyến, đơn vị vận hành, số lượt, cự ly km, đơn giá, số tiền), ngày giờ in, người in. Trường API không có thì in "-", không bịa số |
| Q17 | Cách tạo PDF | Người dùng chọn B: thư viện. **Duyệt `pdfmake@0.3.12`** (MIT, ghim đúng phiên bản, phát hành 17/10/2026), font Roboto kèm `vfs_fonts` của gói (đủ dấu tiếng Việt và ký hiệu đồng, đã kiểm tra glyph). Nạp động khi bấm nút. Không thêm `@types/pdfmake`; khai báo kiểu tối thiểu trong repo. Cập nhật bảng thư viện được duyệt ở `docs/agent/orchestrator.md` |
| Q18 | Dấu "Bản nháp"/trạng thái | Duyệt đề xuất: không dấu mờ; ghi trạng thái kỳ và tiến độ dạng chữ ở đầu báo cáo |

| Q19 | Mẫu báo cáo và cách mở (người dùng, 06/11/2026 sau lần xem UI) | Báo cáo phải có mẫu chuẩn kèm logo; bấm "In" phải mở **xem trước**, không tải xuống ngay. Làm: đầu trang có logo (`/images/fmc-logo.svg`, cùng logo ở header ứng dụng), tên hệ thống, nhãn báo cáo, đường kẻ màu chủ đạo lấy từ design token lúc in; tiêu đề căn giữa; bảng có tiêu đề màu chủ đạo; cuối báo cáo có ngày lập và hai khối ký ("Người lập báo cáo" ghi tên người in, "Xác nhận của đơn vị" để trống); chân trang có giờ in, người in, số trang. Bấm nút mở cửa sổ xem trước (PDF trong khung), có "Tải xuống", "In", "Đóng". Tên hai khối ký là mẫu do UniBot đề xuất, chưa có quy định trong SRS: người dùng đổi nếu cần |

| Q20 | Căn cứ, công thức, nguồn ở đầu báo cáo (người dùng, 06/11/2026) | Dưới tiêu đề, mọi báo cáo có ba khối: **Căn cứ pháp lý** (QĐ 3316/QĐ-UBND ngày 27/06/2025 và QĐ 3553/QĐ-UBND ngày 30/06/2025: `docs/database/can-cu-qd-3316.md` §1; QĐ 3680/QĐ-UBND ngày 16/07/2024: `docs/overview/chuong-1-co-so/kien/uni-13-dang-nhap.md`; NQ 07/2019/NQ-HĐND ngày 10/07/2019: `can-cu-qd-3316.md` §2.5; Luật Giao dịch điện tử 20/2023/QH15 và Luật Kế toán 88/2015/QH13: `docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md` §2.1), **Công thức áp dụng** (giá vé lượt, Phụ lục I mục 3.2.1: `can-cu-qd-3316.md` §2.3; DTi và quy tắc phần dư lớn nhất: `docs/database/08-revenue-clearing.md`; báo cáo kỳ thêm quy tắc hai cấp duyệt: `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-06, UP-CLR-15), **Nguồn số liệu** (lượt và cự ly từ cửa AFC, số tiền do UniPass tính). Chỉ chép nội dung đã có trong tài liệu, các số 3.000/450/8.000/850 là số khóa được trích, không tính lại. Ghi chú: đặc tả UP-CLR-06 ghi cấp 2 là Sở Giao thông Vận tải, còn CLAUDE.md ghi "department of construction"; báo cáo theo đặc tả, chờ chủ module xác nhận tên cấp 2 |
| Q22 | Báo cáo sao kê cả hai bên (người dùng, 06/11/2026) | Với người lập kỳ, người duyệt cấp 1, Sở Tài chính, Sở GTVT: một văn bản gồm sao kê của **cả hai đơn vị vận hành**. Làm: nút "In báo cáo sao kê" ở đầu `settlement/[id]` và `approvals/[id]` (các role này dùng hai màn đó). Nội dung: căn cứ, công thức, nguồn; thông tin kỳ; số liệu tổng; bảng sao kê hai đơn vị cạnh nhau; mỗi đơn vị một trang riêng (số liệu, thống kê theo tuyến, chi tiết theo vé và tuyến); lượt duyệt. Dùng dữ liệu `run.statements` và `run.lines` mà màn đã tải, không thêm API. Kế toán nhà vận hành mở cùng nút chỉ có sao kê đơn vị mình (API đã giới hạn). **Q21 bị thay thế: bỏ chức năng in từng tab** theo yêu cầu người dùng, đã xóa nút "In tab này", file `RunTabPrintButton.tsx` và các khóa từ điển của tab |
| Q23 | Thay mọi chỗ "tải báo cáo" bằng in (người dùng, 06/11/2026) | Đã thay năm chỗ tải CSV bằng nút in (xem trước PDF): "Tải báo cáo" ở chi tiết kỳ (bỏ, đã có "In báo cáo sao kê"); "Xuất hồ sơ" ở màn duyệt (bỏ); "Xuất bảng kê" ở chi tiết sao kê (bỏ, đã có "In báo cáo PDF"); "Xuất CSV" ở bảng chi tiết theo vé và tuyến (đổi thành in chi tiết theo vé và tuyến, phạm vi đơn vị khi bảng ở chi tiết sao kê); "Xuất danh sách" ở danh sách kỳ (đổi thành "In danh sách" kỳ đang lọc). Giữ nguyên nút tải **tệp đính kèm bằng chứng** (`FilePreviewModal`, `FileItemRow`): đó là tệp người dùng đã đính, không phải báo cáo. Hàm `exportToCsv` không còn nơi dùng ở các màn này |
| Q21 (đã bỏ, xem Q22) | In cho màn chi tiết kỳ và các tab (người dùng, 06/11/2026) | Ở `settlement/[id]` và `approvals/[id]`, thanh tab có nút "In tab này": in đúng tab đang mở (Tổng quan, Sao kê, Tính toán, Khiếu nại, Duyệt, Phiên bản). Mỗi báo cáo có logo, căn cứ, công thức, nguồn và phần dữ liệu của tab. Tab Phiên bản tải so sánh V*n*-1 và V*n* trước khi in. Nút "In báo cáo PDF" ở đầu trang vẫn in toàn bộ kỳ. Danh sách kỳ và danh sách sao kê chưa có nút in: chưa được yêu cầu |

`progress` (Q8) vì vậy là tiến độ hiện tại của run: `runVersion` hiện hành, `runStatus`, `createdAt`, `calculatedAt`, `hasSubsidy`, sao kê của version hiện hành (nhà vận hành: chỉ của mình), lượt duyệt của version hiện hành (nhà vận hành: rỗng).

---

## 7. Đối chiếu spec

Kết luận: `KHỚP SPEC`

| Spec | Mã nguồn triển khai | Ca test | Kết quả bước 3 | Kết quả bước 4 |
|---|---|---|---|---|
| B1 (Tiến độ sao kê `progress` backend) | `OperatorStatementResponse.java`, `StatementProgressResponse.java`, `StatementDetailResponse.java`, `SettlementRunMapper.java`, `OperatorStatementServiceImpl.java` | T26..T28 | Đã hoàn thành code | PASS (46/46 Maven tests) |
| B2 (Tiến độ sao kê frontend) | `types/clearing.ts`, `statementProgress.ts`, `StatementDetailScreen.tsx` | U1, U2, T29 | Đã hoàn thành code & UI | PASS (Vitest & UI verified) |
| B3 (So sánh phiên bản sao kê) | `VersionComparisonTables.tsx`, `VersionComparisonModal.tsx`, `StatementVersionComparison.tsx`, `clearingService.ts` | Q13, Q14 | Đã hoàn thành code & UI | PASS (UI verified & build OK) |
| B4 (Danh sách sao kê đa phiên bản) | `StatementListScreen.tsx` | Q11, Q12 | Đã hoàn thành code & UI | PASS (UI verified & build OK) |
| B5 (In báo cáo PDF) | `pdfmake.d.ts`, `pdfReport.ts`, `reportDocs.ts`, `reportBasis.ts`, `runReportDocs.ts`, `PrintReportButton.tsx` | T30..T34 | Đã hoàn thành code & UI | PASS (5/5 report unit tests) |
