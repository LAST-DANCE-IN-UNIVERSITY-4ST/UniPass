Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-73
Nguồn tham chiếu: Kế hoạch và kết quả kiểm thử của chức năng, chạy ngày 04/11/2026 và 05/11/2026 (.vibe/UNI-73/TEST.md); Đặc tả phần Bù trừ doanh thu, UP-CLR-30 đến UP-CLR-35 (docs/specs/kien/srs-08-bu-tru.md)

# Chương 3 — Cài đặt và thử nghiệm: đồng bộ quy trình lập kỳ, xác nhận sao kê và duyệt hai cấp

Chương này mô tả cách triển khai, các lời gọi giữa giao diện và máy chủ, kết quả kiểm thử đã ghi và giới hạn của chức năng.

## 3.1. Cách triển khai

Máy chủ viết bằng Spring Boot 3.4 và Java 21, chia tầng theo quy ước của dự án. Các phép tính thuần số nguyên gồm hạn xác nhận, so sánh hai phiên bản và kiểm tra tệp nằm ở tầng tính toán, kiểm thử được mà không cần khung Spring. Dịch vụ nghiệp vụ và tiến trình chạy định kỳ nằm ở tầng dịch vụ.

Tiến trình tự xác nhận quét theo chu kỳ cấu hình. Hạn xác nhận bằng thời điểm kỳ được tính cộng số ngày cấu hình (5 ngày) [1]. Mỗi sao kê quá hạn được xử lý trong một giao dịch riêng, nên một sao kê lỗi không làm hỏng các sao kê khác [1].

Cơ sở dữ liệu là PostgreSQL. Một đợt thay đổi cấu trúc thêm trạng thái tự xác nhận, mở rộng nơi lưu tệp dùng chung cho sao kê và lượt duyệt, và đổi dữ liệu mẫu sang Sở Giao thông Vận tải [2].

Việc đọc kỳ chuyển sang quyền đọc riêng. Người lập kỳ, người duyệt, kiểm toán viên và người xem tài chính thấy kỳ đầy đủ. Kế toán nhà vận hành thấy đầu kỳ không có tổng tiền, mã băm đầu vào, người lập và ghi chú, cùng sao kê và dòng của đơn vị mình. Danh sách chỉ gồm các kỳ có sao kê của đơn vị đó, kỳ khác trả lỗi 404 [3].

## 3.2. Giao diện và giao tiếp

Chức năng này chỉ làm phần máy chủ, tài liệu và kiểm thử. Màn hình web của sao kê và duyệt do công việc khác làm, dựa trên tài liệu bàn giao màn hình của chức năng này [4]. Trên máy chủ, mỗi sao kê trả thêm hạn xác nhận để phía màn hình tự đếm ngược, và một cờ cho biết sao kê do hệ thống tự xác nhận. Mỗi lượt duyệt trả danh sách tệp đã gắn [4].

Bảng 3.1. Các lời gọi mới hoặc đổi giữa màn hình và máy chủ

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Tải tệp cho lượt quyết định sắp tới | POST /settlement-runs/{id}/decision-evidence | Người duyệt |
| Xóa tệp đang chờ quyết định | DELETE /settlement-runs/{id}/decision-evidence/{tệp} | Người duyệt |
| Tải về tệp của lượt quyết định | GET /settlement-runs/{id}/decision-evidence/{tệp}/download | Người lập kỳ hoặc người duyệt |
| So sánh hai phiên bản của kỳ | GET /settlement-runs/{id}/comparisons | Người có quyền đọc kỳ |
| Danh sách việc chờ theo vai trò | GET /settlement-tasks | Kế toán nhà vận hành, người lập kỳ hoặc người duyệt |
| Từ chối kỳ, nay cần ít nhất 1 tệp đã tải | POST /settlement-runs/{id}/reject | Người duyệt |
| Từ chối sao kê, nay cần ít nhất 1 tệp đã tải | POST /operator-statements/{id}/dispute | Kế toán nhà vận hành |

## 3.3. Kiểm thử

Kiểm thử gồm kiểm thử đơn vị không cần cơ sở dữ liệu và kiểm thử kịch bản trên một cơ sở dữ liệu PostgreSQL riêng, chạy bằng Maven ngày 04/11/2026, bổ sung ngày 05/11/2026 cho quyền đọc kỳ [5]. Giá trị mong đợi lấy từ quy trình nghiệp vụ và đặc tả bù trừ, không tính lại [5].

Bảng 3.2. Ca kiểm thử và kết quả

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Sao kê chờ xác nhận quá 5 ngày kể từ lúc kỳ được tính | Chuyển sang tự xác nhận, người xác nhận là tài khoản hệ thống, kỳ vẫn ở trạng thái đã tính | Quy trình mục 13.2; yêu cầu UP-CLR-30 [1] | Đạt, 04/11/2026 | Đạt |
| Sao kê mới 4 ngày 23 giờ, hoặc đã bị từ chối quá 5 ngày | Không đổi | Quy trình mục 13.2 [5] | Đạt, 04/11/2026 | Đạt |
| Tính lại kỳ sau 6 ngày rồi chạy tiến trình ngay | Bộ sao kê mới không tự xác nhận | Quy trình mục 13.2 [5] | Đạt, 04/11/2026 | Đạt |
| Hạn tính từ 00:00 ngày 01/11 | Quá hạn lúc 00:00 ngày 06/11, chưa quá hạn lúc 23:59 ngày 05/11 | Quy trình mục 13.2 [5] | Đạt, 04/11/2026 | Đạt |
| Một sao kê đã xác nhận, một sao kê tự xác nhận, người lập trình duyệt | Kỳ chuyển sang chờ duyệt | Yêu cầu UP-CLR-14 và UP-CLR-30 [1] | Đạt, 04/11/2026 | Đạt |
| Hai cấp duyệt xong khi có sao kê tự xác nhận | Kỳ được duyệt, cả hai sao kê thành chốt | Quy trình mục 6.2 [5] | Đạt, 04/11/2026 | Đạt |
| Sao kê đã tự xác nhận, kế toán gọi từ chối hoặc xác nhận | Lỗi 409 | Yêu cầu UP-CLR-30 [1] | Đạt, 04/11/2026 | Đạt |
| Tải lên tệp DOCX, XLSX, CSV hợp lệ | Nhận cả ba | Yêu cầu UP-CLR-33 [1] | Đạt, 04/11/2026 | Đạt |
| Tải lên tệp có macro (XLSM), tệp 6 MB, tệp thứ sáu | Từ chối, mỗi trường hợp lỗi 400 | Yêu cầu UP-CLR-33 [1] | Đạt, 04/11/2026 | Đạt |
| Kế toán từ chối có lý do nhưng chưa có tệp | Lỗi 400, sao kê vẫn chờ xác nhận | Yêu cầu UP-CLR-33 [1] | Đạt, 04/11/2026 | Đạt |
| Người duyệt từ chối có lý do nhưng chưa tải tệp | Lỗi 400, kỳ vẫn chờ duyệt | Yêu cầu UP-CLR-33 [1] | Đạt, 04/11/2026 | Đạt |
| Người duyệt tải 1 tệp rồi từ chối | Kỳ bị từ chối, lịch sử duyệt có tệp | Yêu cầu UP-CLR-33 [1] | Đạt, 04/11/2026 | Đạt |
| Người lập kỳ tải tệp quyết định; tải tệp khi kỳ mới ở trạng thái đã tính | Lỗi 422; lỗi 409 | Yêu cầu UP-CLR-33 và UP-CLR-22 [1] | Đạt, 04/11/2026, sau khi sửa quyền | Đạt |
| So sánh phiên bản 1 với 2 | Chênh lệch từng tổ chức bằng phiên bản 2 trừ phiên bản 1; kế toán Metro chỉ thấy Metro; kỳ chỉ có phiên bản 1 trả lỗi 404 | Yêu cầu UP-CLR-31 [1] | Đạt, 04/11/2026 | Đạt |
| Danh sách việc chờ của kế toán, người lập, người duyệt cấp 1 và cấp 2 | Mỗi người chỉ thấy việc của mình; cấp 2 không thấy kỳ ở cấp 1 | Yêu cầu UP-CLR-32 [1] | Đạt, 04/11/2026 | Đạt |
| Đăng nhập tài khoản Sở Giao thông Vận tải duyệt cấp 2 kỳ không trợ giá; kiểm tra tổ chức sau chuyển dữ liệu | Kỳ được duyệt; tổ chức mới đúng tên và loại, không còn mã cũ | Quy trình mục 13.1 [5] | Đạt, 04/11/2026 | Đạt |
| Kế toán Transerco đọc kỳ | Chỉ thấy đầu kỳ không có tổng tiền, một sao kê, hai dòng; kỳ nháp trả lỗi 404 | Yêu cầu UP-CLR-35 [3] | Đạt, 05/11/2026 | Đạt |

Kiểm thử đơn vị: 51 ca đạt, gồm 7 ca về hạn xác nhận, 5 ca về so sánh phiên bản, 22 ca về kiểm tra tệp và 17 ca về chính sách duyệt [5]. Kiểm thử kịch bản: 191 ca đạt ngày 04/11/2026, gồm 9, 74, 41, 32 và 35 ca ở năm bộ kiểm thử [5]. Lần chạy ngày 05/11/2026 cho 38, 32 và 43 ca đạt, không lỗi [5]. Số ca không đạt: 0. Số ca chưa chạy: 0.

Lần chạy đầu phát hiện một lỗi thật: người lập kỳ tải tệp quyết định nhận mã 403 thay vì 422. Nguyên nhân là quyền của lời gọi tải tệp hẹp hơn quyền của hai lời gọi duyệt và từ chối. Lỗi đã sửa cho cùng quyền [5]. Các lỗi khác của lần chạy đầu thuộc môi trường chạy thử (tệp cấu trúc cũ còn trong thư mục biên dịch, dữ liệu mẫu trong cơ sở dữ liệu dùng chung, phiên đăng nhập hết hạn khi chỉnh đồng hồ) và đã xử lý trong cách chạy [5].

## 3.4. Kết quả đối chiếu với đặc tả

1. Tự xác nhận sao kê quá hạn: đạt, theo các ca về hạn xác nhận và trình duyệt ở bảng 3.2 [5].
2. Từ chối bắt buộc có tệp, sáu loại tệp được nhận: đạt, theo các ca về tệp ở bảng 3.2 [5].
3. So sánh hai phiên bản: đạt, theo ca so sánh ở bảng 3.2 [5].
4. Danh sách việc chờ theo vai trò: đạt, theo ca danh sách việc chờ ở bảng 3.2 [5].
5. Tên Sở Giao thông Vận tải: đạt, theo ca đăng nhập và kiểm tra tổ chức ở bảng 3.2 [5].

## 3.5. Giới hạn

Chưa có ca riêng cho cơ chế khóa tệp đã gắn vào lượt duyệt ở tầng cơ sở dữ liệu, và cho trường hợp kế toán và hệ thống ghi cùng lúc (lỗi xung đột 409) [5]. Hạn 5 ngày đếm liên tục theo lịch, chưa có lịch làm việc [6]. Tệp đã tải nhưng không có quyết định được giữ lại, chưa có việc dọn [3]. Màn hình web của sao kê và duyệt do công việc khác làm [4].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Tính hạn xác nhận và quá hạn | StatementDeadlineCalculator | server/src/main/java/vn/unipass/service/calculator/ |
| So sánh hai phiên bản | SettlementVersionComparator | server/src/main/java/vn/unipass/service/calculator/ |
| Kiểm tra loại, kích thước, số lượng tệp | EvidenceValidator | server/src/main/java/vn/unipass/service/calculator/ |
| Lưu một tệp, dùng chung cho sao kê và người duyệt | EvidenceFileStore | server/src/main/java/vn/unipass/service/impl/ |
| Tiến trình tự xác nhận định kỳ | StatementAutoConfirmScheduler | server/src/main/java/vn/unipass/service/impl/ |
| Tự xác nhận từng sao kê | OperatorStatementServiceImpl.autoConfirmOverdueStatements | server/src/main/java/vn/unipass/service/impl/ |
| Dịch vụ kỳ: tải tệp quyết định, từ chối, duyệt, so sánh | SettlementRunServiceImpl | server/src/main/java/vn/unipass/service/impl/ |
| Danh sách việc chờ | SettlementTaskServiceImpl, SettlementTaskController | server/src/main/java/vn/unipass/ |
| Trạng thái tự xác nhận | AUTO_CONFIRMED | server/src/main/resources/db/migration/V26__clearing_process_sync.sql |
| Nơi lưu tệp dùng chung | tblStatementEvidence | server/src/main/resources/db/migration/V26__clearing_process_sync.sql |
| Lỗi xung đột khi ghi cùng lúc | CONCURRENT_UPDATE | server/src/main/java/vn/unipass/exception/ErrorCode.java, GlobalExceptionHandler.java |
| Lỗi thiếu tệp khi từ chối | STATEMENT_DISPUTE_EVIDENCE_REQUIRED, APPROVAL_REJECT_EVIDENCE_REQUIRED | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Số ngày hạn và chu kỳ quét | STATEMENT_AUTO_CONFIRM_DAYS, STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL | .env.example, server/src/main/java/vn/unipass/config/ClearingProperties.java |
| Giới hạn tệp | EVIDENCE_MAX_FILE_SIZE_BYTES, EVIDENCE_MAX_FILES_PER_STATEMENT | .env.example |
| Quyền duyệt, đọc kỳ, xác nhận sao kê | SETTLEMENT:APPROVE, SETTLEMENT:READ, SETTLEMENT:RUN, STATEMENT:CONFIRM | Bảng quyền của phân hệ đăng nhập |
| Danh sách thư mẫu của nhân viên | demoStaffEmails | frontend/src/features/auth/lib/demoStaffEmails.ts |
| Dữ liệu mẫu nhân viên | StaffSeeder | server/src/main/java/vn/unipass/database/StaffSeeder.java |
| Bộ kiểm thử đơn vị | StatementDeadlineCalculatorTest, SettlementVersionComparatorTest, EvidenceValidatorTest, SettlementApprovalCalculatorTest | server/src/test/java/vn/unipass/service/calculator/ |
| Bộ kiểm thử kịch bản | IamSeedScenarioTest, ClearingSchemaScenarioTest, OperatorStatementScenarioTest, SettlementApprovalScenarioTest, SettlementRunScenarioTest | server/src/test/java/vn/unipass/ |

**Kết đoạn.** Mục 3.1 đến 3.6 gồm cách triển khai, bảng lời gọi, bảng kết quả kiểm thử với số ca đạt, đối chiếu năm mục tiêu, các giới hạn và bảng tham chiếu mã nguồn.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-14, UP-CLR-22 và UP-CLR-30 đến UP-CLR-34. (docs/specs/kien/srs-08-bu-tru.md)

[2] Đặc tả yêu cầu phần Bù trừ doanh thu, mục 4 (thay đổi dữ liệu) ; Thiết kế dữ liệu doanh thu và bù trừ, mục 9 (nhật ký thay đổi thiết kế). (docs/specs/kien/srs-08-bu-tru.md; docs/database/08-revenue-clearing.md)

[3] Đặc tả yêu cầu phần Bù trừ doanh thu, yêu cầu UP-CLR-35 (05/11/2026) và mục 5.1, quyết định về tệp chờ ngày 04/11/2026. (docs/specs/kien/srs-08-bu-tru.md)

[4] Đặc tả yêu cầu phần Bù trừ doanh thu, mục 5.1, quyết định về phạm vi màn hình ngày 04/11/2026; Đặc tả màn hình ký duyệt sao kê. (docs/specs/kien/srs-08-bu-tru.md; docs/specs/kien/man-hinh-ky-duyet-sao-ke.md)

[5] Kế hoạch và kết quả kiểm thử của chức năng, các lần chạy ngày 04/11/2026 và 05/11/2026; Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 6.2, 13.1, 13.2. (.vibe/UNI-73/TEST.md; docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)

[6] Quy trình nghiệp vụ lập kỳ bù trừ, xác nhận sao kê và phê duyệt hai cấp, mục 13.2, quyết định ngày 04/11/2026. (docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md)
