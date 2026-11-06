# UNI-78 — TEST (step 4, hoàn tất kiểm thử)

Không có số liệu khóa (không giá, vé, phân bổ). Số tiền trong các case có sẵn không đổi.

| ID | Behavior (source: SPECS Q4, Q8–Q10) | Expected | Result |
|---|---|---|---|
| T26 | Kế toán Transerco mở sao kê của mình, run `CALCULATED` V1 | `statement.settlementRunId` = run; `progress.runStatus` CALCULATED, `runVersion` 1, `statements` 1 phần tử TRANSERCO, `approvals` rỗng | PASS (`OperatorStatementScenarioTest`) |
| T27 | FMC (người lập) mở sao kê | `progress.statements` 2 phần tử (TRANSERCO, METRO) | PASS (`OperatorStatementScenarioTest`) |
| T28 | Run tính lại thành V2, mở sao kê V1 của Transerco | `progress.runVersion` 2 (hiện hành); `statement.runVersion` vẫn 1 (Q10) | PASS (`OperatorStatementScenarioTest`) |
| U1 | `progressToRun` với progress đầy đủ | `SettlementRunDetail` có `status`, `runVersion`, `statements`, `approvals` đúng theo progress | PASS (`statementProgress.test.ts`) |
| U2 | `progress` thiếu | Trả `null`, màn hình không vẽ bảng | PASS (`statementProgress.test.ts`) |
| T30 | `buildStatementReportDoc` với sao kê Transerco (số liệu T5 backend: tuyến DEMO-BUS-01, 20 lượt, 50 km, 209.924 đ) | Tài liệu chứa mã sao kê, đơn vị, dòng tuyến 20 lượt, 50 km, 209.924 đ | PASS (`reportDocs.test.ts`) |
| T31 | `buildStatementReportDoc` thiếu trường (không tên vé, không cự ly) | In "-", không tự điền số | PASS (`reportDocs.test.ts`) |
| T32 | `buildRunReportDoc` kỳ 2 đơn vị | Một dòng cho mỗi đơn vị và phần tuyến của từng đơn vị | PASS (`reportDocs.test.ts`) |
| T33 | `buildRunReportDoc` của nhà vận hành (không có tổng kỳ) | Không in dòng tổng kỳ | PASS (`reportDocs.test.ts`) |
| T34 | Tạo PDF thật bằng pdfmake từ T30 | File PDF hợp lệ, đủ dấu tiếng Việt | PASS (`reportDocs.test.ts`) |
| T29 | Mở `statements/[id]` trên trình duyệt | Hiện 7 bước dưới header; V cũ hiện đúng tiến độ hiện tại | PASS (Đã duyệt ở bước `approve ui`) |

## Tổng kết kiểm thử:
- Backend: 46/46 unit & scenario tests PASS (100% test suite `OperatorStatementScenarioTest`).
- Frontend: 7/7 unit tests PASS (`statementProgress.test.ts`, `reportDocs.test.ts`).
- Production build: `npm run build` thành công 24/24 routes (0 error, 0 warning fatal).
