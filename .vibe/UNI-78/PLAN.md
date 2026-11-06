# UNI-78 — PLAN (step 2, bản 2: phương án C, Q10)

Source: SPECS.md §2 (approve 1) và §4 (Q7'–Q10, 06/11/2026). Có sửa `server/**`; không thêm bảng, cột hay endpoint.

## Backend (`server/src/main/java/vn/unipass/`)

| File | Change |
|---|---|
| `dto/response/clearing/OperatorStatementResponse.java` | Thêm `settlementRunId` (UUID) |
| `dto/response/clearing/StatementProgressResponse.java` (new) | Tiến độ hiện tại của run: `runVersion`, `runStatus`, `createdAt`, `calculatedAt`, `hasSubsidy`, `statements[]` (`organizationCode`, `organizationName`, `status`, `confirmedAt`), `approvals[]` (`stepNo`, `decision`, `decidedAt`) |
| `dto/response/clearing/StatementDetailResponse.java` | Thêm `progress` |
| `mapper/SettlementRunMapper.java` | `settlementRunId` vào `toStatement`; `toProgressStatement`, `toProgressApproval`, `toProgress` |
| `service/impl/OperatorStatementServiceImpl.java` | `getStatement` điền `progress`. Nhà vận hành: sao kê của đơn vị mình, `approvals` rỗng. Người khác: mọi sao kê và lượt duyệt của version hiện hành |
| `docs/api/` | Xuất lại ở step 4 (`unipass docs`) |

## Frontend (`frontend/src/`)

| File | Change |
|---|---|
| `types/clearing.ts` | `StatementProgress` và `progress?` trong `StatementDetailResponse`; `settlementRunId` đã có |
| `features/statements/lib/statementProgress.ts` | Viết lại: `progressToRun(statement, progress)` dựng `SettlementRunDetail` từ `progress` để dùng lại `RunProgressSteps` |
| `features/statements/components/StatementDetailScreen.tsx` | Bỏ state `progressRun`; vẽ từ `data.progress`; ẩn khi thiếu |
| `features/statements/lib/statementProgress.test.ts` | Vitest cho `progressToRun` |

## Frontend bổ sung (SPECS §5, Q11–Q14)

| File | Change |
|---|---|
| `services/clearingService.ts` | `getSettlementComparisons` chuẩn hóa `organizations[].lines` thành `lines` phẳng có `organizationCode` (Q14) |
| `features/clearing/components/VersionComparisonTables.tsx` (new) | Hai bảng chênh lệch (theo đơn vị, theo tuyến) tách từ `VersionComparisonModal` để dùng chung |
| `features/clearing/components/VersionComparisonModal.tsx` | Dùng `VersionComparisonTables`, không đổi hành vi |
| `features/statements/components/StatementVersionComparison.tsx` (new) | Phần so sánh V*n*-1 → V*n* trong chi tiết sao kê (Q13) |
| `features/statements/components/StatementDetailScreen.tsx` | Chèn `StatementVersionComparison` khi `runVersion` ≥ 2 |
| `features/statements/components/StatementListScreen.tsx` | Tải sao kê của mọi version (1..`runVersion` của kỳ), loại `SUPERSEDED` khỏi tổng doanh thu và "chờ xác nhận" (Q11, Q12) |

## In báo cáo PDF (SPECS §6, Q15–Q18)

| File | Change |
|---|---|
| `frontend/package.json`, `package-lock.json` | Thêm `pdfmake` 0.3.12, ghim đúng phiên bản |
| `frontend/src/types/pdfmake.d.ts` (new) | Khai báo kiểu tối thiểu cho `pdfmake/build/pdfmake` và `pdfmake/build/vfs_fonts` (không dùng `any`) |
| `features/clearing/lib/pdfReport.ts` (new) | `downloadPdfReport(fileName, definition)`: nạp động pdfmake và font, tải file |
| `features/clearing/lib/reportDocs.ts` (new) | Hai hàm thuần dựng nội dung: `buildStatementReportDoc`, `buildRunReportDoc` (nhận dữ liệu và hàm `t`, không gọi API) |
| `features/clearing/components/PrintReportButton.tsx` (new) | Nút dùng chung: tạo `ReportMeta` (người in, giờ in), gọi hàm dựng và `downloadPdfReport`, báo lỗi bằng `message` (thêm so với bản kế hoạch đầu để không lặp mã ở 3 màn) |
| `features/statements/components/StatementDetailScreen.tsx` | Nút "In báo cáo PDF" |
| `features/clearing/components/RunDetailView.tsx` | Nút "In báo cáo PDF" cạnh "Xuất báo cáo" |
| `features/approvals/components/ApprovalDetailScreen.tsx` | Nút "In báo cáo PDF" cạnh "Xuất hồ sơ" |
| `lib/i18n/dictionaries/vi.json`, `en.json` | Khóa `report.*` |
| `docs/agent/orchestrator.md` | Ghi `pdfmake@0.3.12` vào bảng thư viện được duyệt (người dùng duyệt 06/11/2026) |
| `features/clearing/lib/reportDocs.test.ts` (new) | Vitest cho hai hàm dựng (T30–T34), chạy ở step 4 |

Cập nhật theo Q22 (bỏ in tab): xóa `RunTabPrintButton.tsx` và `tabBarExtraContent`; `runReportDocs.ts` chỉ còn báo cáo sao kê cả hai đơn vị (tổng hợp, mỗi đơn vị một trang, lượt duyệt); nhãn nút "In báo cáo sao kê". Các dòng dưới đây về in tab và so sánh phiên bản trong báo cáo kỳ không còn hiệu lực.

Bổ sung sau lần xem UI (Q19–Q21): `features/clearing/lib/reportBasis.ts` (căn cứ, công thức, nguồn), `features/clearing/lib/runReportDocs.ts` (báo cáo kỳ toàn bộ và từng tab, chuyển từ `reportDocs.ts`), `features/clearing/components/RunTabPrintButton.tsx` (nút in tab, gắn vào `tabBarExtraContent` của `RunDetailView` và `ApprovalDetailScreen`), `PrintReportButton.tsx` có cửa sổ xem trước, `pdfReport.ts` đọc logo và màu, từ điển `report.*` (vi, en). Font Roboto không có ký tự chỉ số dưới (ᵢ) và mũi tên (→): báo cáo dùng a_i, b_i và dấu gạch ngang.

Giới hạn: bảng tuyến chỉ in các dòng API trả; màn hình hiện có điền giá trị mặc định khi thiếu dữ liệu (mã vé `TK-…`, số lượt mặc định) còn PDF thì không.

## Tests (backend)

`OperatorStatementScenarioTest`: thêm case tiến độ (T26–T28 trong TEST.md). Chạy ở step 4.

## Limits

- Bước 5–7 của nhà vận hành suy ra từ `runStatus`, không có mốc thời gian duyệt (Q9).
- `settlementRunId` xuất hiện nên nút "So sánh phiên bản trước" và việc tải `lines` từ run bắt đầu hoạt động (trước đó luôn ẩn). Kiểm tra ở `approve ui`.
