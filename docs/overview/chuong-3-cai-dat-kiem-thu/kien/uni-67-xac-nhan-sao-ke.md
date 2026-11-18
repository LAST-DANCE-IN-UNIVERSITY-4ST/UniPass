Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-67
Nguồn tham chiếu: Bản ghi kết quả kiểm thử ngày 01/11/2026 (.vibe/UNI-67/TEST.md); Đặc tả yêu cầu phần Chia doanh thu và duyệt v0.4 (docs/specs/kien/srs-08-bu-tru.md); Tài liệu API phân hệ Chia và Duyệt (docs/api/chia-duyet.md)

# Chương 3 — Cài đặt và thử nghiệm: xác nhận sao kê và tệp bằng chứng

Chương này nêu cách cài đặt chức năng, các lời gọi giữa máy khách và máy chủ, kết quả 49 ca kiểm thử ghi nhận ngày 01/11/2026, và bảng đối chiếu tên khái niệm với tên trong mã nguồn.

## 3.1. Cách triển khai

Giao diện. Chức năng chưa có màn hình, vì phạm vi đã duyệt chỉ gồm phần máy chủ [3].

Máy chủ. Máy chủ viết bằng Spring Boot, chia tầng điều khiển, dịch vụ, tính toán thuần túy và truy xuất dữ liệu. Tầng điều khiển nhận các lời gọi xem, xác nhận, từ chối, tải lên, tải xuống, xóa tệp và tính lại kỳ. Tầng dịch vụ kiểm tra quyền theo tổ chức của người gọi rồi áp dụng các quy tắc ở mục 2.2 của chương 2. Phần kiểm tra tệp (loại, dung lượng, số lượng, mã băm SHA-256, đổi mét ra km) nằm trong một lớp tính toán không đọc ghi dữ liệu, nên kiểm thử đơn vị chạy được không cần cơ sở dữ liệu [3]. Việc lưu tệp đi qua một giao diện lưu trữ có một bản cài đặt cho Supabase Storage [3]. Số lượt và số km theo tuyến được tổng hợp bằng một truy vấn gom nhóm trên các dòng phân bổ [3].

Cơ sở dữ liệu. Chức năng không thêm bảng mới. Nó dùng các bảng sao kê, dòng kỳ và tệp bằng chứng đã có sẵn, và dùng cơ chế chặn sửa số của phiên bản cũ [3][6].

Cấu hình. Địa chỉ, khóa truy cập và tên kho của Supabase Storage, giới hạn dung lượng tệp (5.242.880 byte) và số tệp mỗi sao kê (5) đọc từ biến môi trường [3]. Tên các biến nằm ở mục 3.6.

## 3.2. Giao diện và giao tiếp

Chức năng chưa có màn hình, nên mục này chỉ nêu các lời gọi giữa máy khách và máy chủ. Mọi lời gọi cần phiên đăng nhập hợp lệ [3][5].

Bảng 3.1. Các lời gọi của chức năng

| Mục đích | Cách gọi | Ai được gọi |
|---|---|---|
| Xem danh sách sao kê của một kỳ, tùy chọn theo phiên bản | GET /settlement-runs/{id}/statements?version= | Người có quyền xem kỳ. Kế toán chỉ thấy sao kê của đơn vị mình [3] |
| Xem chi tiết sao kê, gồm sản lượng theo tuyến và danh sách tệp | GET /operator-statements/{id} | Người có quyền xem kỳ, đúng phạm vi tổ chức [3] |
| Xác nhận sao kê | POST /operator-statements/{id}/confirm | Kế toán nhà vận hành của tổ chức sở hữu sao kê [3] |
| Từ chối sao kê kèm lý do | POST /operator-statements/{id}/dispute | Kế toán nhà vận hành của tổ chức sở hữu sao kê [3] |
| Tải lên tệp bằng chứng | POST /operator-statements/{id}/evidence | Kế toán nhà vận hành của tổ chức sở hữu sao kê [3] |
| Tải xuống tệp bằng chứng | GET /operator-statements/{id}/evidence/{mã tệp}/download | Người có quyền xem kỳ, đúng phạm vi tổ chức [3] |
| Xóa tệp bằng chứng | DELETE /operator-statements/{id}/evidence/{mã tệp} | Kế toán nhà vận hành của tổ chức sở hữu sao kê [3] |
| Tính lại kỳ | POST /settlement-runs/{id}/recalculations | Người đã lập kỳ [3] |

## 3.3. Kiểm thử

Phương pháp. Kiểm thử gồm 25 ca kịch bản chạy qua các lời gọi ở Bảng 3.1 với dữ liệu mẫu bài 500.000 đồng, 17 ca đơn vị cho phần kiểm tra tệp, và 7 ca đơn vị cho lớp lưu trữ. Cả ba nhóm chạy bằng Maven ngày 01/11/2026 lúc 03:00:11 [4]. Giá trị mong đợi lấy từ đặc tả; cột Nguồn ghi mục đã dùng [1][2][3].

Bảng 3.2. Các ca kiểm thử kịch bản, kiểm tra tệp và lưu trữ

| Tình huống | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| 1. Kế toán Transerco xem danh sách sao kê của kỳ | Chỉ có sao kê của Transerco, phiên bản hiện tại | Hành vi 1 và 6 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 2. Kế toán Metro xem sao kê của Transerco | Bị từ chối, mã 403 | Yêu cầu UP-IAM-11 [2] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 3. Kế toán Metro xem sao kê của Metro | Xem được, mã 200 | Hành vi 1 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 4. Cán bộ điều hành bù trừ xem danh sách sao kê | Thấy cả sao kê Transerco và Metro | Hành vi 3 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 5. Mở sao kê Transerco của bài 500.000 đồng | Tuyến buýt 20 lượt, 50.000 m (50,0 km), 209.924 VND | Yêu cầu UP-CLR-19 và bài 500.000 đồng [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 6. Mở sao kê Metro của bài 500.000 đồng | Tuyến metro 10 lượt, 40.000 m (40,0 km), 290.076 VND | Yêu cầu UP-CLR-19 và bài 500.000 đồng [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 7. Kế toán Transerco tải lên tệp PDF 100 KB khi sao kê còn dự thảo | Tạo thành công, mã 201, lưu vào cơ sở dữ liệu | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 8. Tải lên tệp PDF 6 MB | Bị từ chối, mã 400 | Yêu cầu UP-CLR-29, kiểm tra tệp 6 MB [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 9. Tải lên tệp Word | Bị từ chối, mã 400 | Yêu cầu UP-CLR-29, kiểm tra tệp Word [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 10. Tải lên tệp thứ sáu cho sao kê đã có 5 tệp | Bị từ chối, mã 400 | Yêu cầu UP-CLR-29, kiểm tra tệp thứ sáu [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 11. Tải lên tệp rỗng 0 byte | Bị từ chối, mã 400 | Hành vi 23 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 12. Xóa tệp khi sao kê còn dự thảo | Xóa được, mã 204, tệp mất khỏi cơ sở dữ liệu và kho lưu trữ | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 13. Từ chối sao kê kèm lý do "Số lượt không khớp hệ thống nội bộ" | Mã 200, sao kê sang tranh chấp, kỳ vẫn ở trạng thái đã tính | Yêu cầu UP-CLR-13 và UP-CLR-14 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 14. Từ chối sao kê với lý do rỗng | Bị từ chối, mã 400 | Yêu cầu UP-CLR-13 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 15. Xóa tệp sau khi sao kê đã bị từ chối | Bị từ chối, mã 409 | Yêu cầu UP-CLR-29, kiểm tra xóa tệp sau khi từ chối [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 16. Tải thêm tệp sau khi sao kê đã bị từ chối | Bị từ chối, mã 409 | Hành vi 28 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 17. Kế toán Metro tải tệp của sao kê Transerco | Bị từ chối, mã 403 | Yêu cầu UP-CLR-29, kiểm tra tải tệp khác đơn vị [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 18. Kế toán Transerco tải tệp của sao kê Transerco | Tải được, mã 200, đúng nội dung tệp | Hành vi 32 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 19. Người lập kỳ tính lại khi có sao kê bị từ chối | Mã 200, phiên bản thành 2, sao kê phiên bản 1 sang đã thay thế, phiên bản 2 ở dạng dự thảo | Yêu cầu UP-CLR-14 và UP-CLR-20 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 20. Xem lại sao kê phiên bản 1 | Còn nguyên 209.924 đồng, trạng thái đã thay thế, kèm lý do từ chối | Yêu cầu UP-CLR-20 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 21. Người không phải người lập kỳ yêu cầu tính lại | Bị từ chối, mã 403 | Hành vi 15 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 22. Kế toán Transerco xác nhận sao kê phiên bản 2 | Mã 200, sao kê sang đã xác nhận | Yêu cầu UP-CLR-13 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 23. Kế toán Metro xác nhận sao kê phiên bản 2 | Mã 200, sao kê sang đã xác nhận | Yêu cầu UP-CLR-13 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 24. Xác nhận hoặc từ chối sao kê đã xác nhận hoặc đã thay thế | Bị từ chối, mã 409 | Hành vi 10 của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 25. Tải tệp lên rồi đọc mã băm trong cơ sở dữ liệu | Đúng chuỗi SHA-256 gồm 64 ký tự hex của nội dung tệp | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 26. Kiểm tra loại tệp: PDF, PNG, JPEG hợp lệ; Word và văn bản thuần bị từ chối (5 ca) | Tệp hợp lệ qua, hai loại còn lại bị từ chối với mã 400 | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 27. Kiểm tra dung lượng: đúng 5.242.880 byte, 5.242.881 byte, 6 MB, 0 byte (4 ca) | Mốc 5.242.880 byte qua; 5.242.881 byte và 6 MB bị từ chối; 0 byte bị từ chối | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 28. Kiểm tra số tệp: đang có 4 tệp và đang có 5 tệp, giới hạn 5 (2 ca) | Có 4 tệp thì nhận thêm; có 5 tệp thì từ chối | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 29. Tính SHA-256 của nội dung "UniPass" | Bằng giá trị SHA-256 chuẩn | Yêu cầu UP-CLR-29 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 30. Kiểm tra lý do từ chối: rỗng hoặc toàn khoảng trắng, và 501 ký tự (2 ca) | Cả hai bị từ chối | Yêu cầu UP-CLR-13 và giới hạn 500 ký tự [6] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 31. Đổi 50.000 m và 40.000 m ra km (2 ca) | 50,0 km và 40,0 km | Yêu cầu UP-CLR-19 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 32. Lập số sao kê cho kỳ CLR-20261001-001, tổ chức TRANSERCO, phiên bản 2 | CLR-20261001-001-TRANSERCO-V2 | Yêu cầu UP-CLR-23 [1] | Đạt (ghi nhận 01/11/2026) | Đạt |
| 33. Lớp lưu trữ: tải lên, lỗi máy chủ lưu trữ, lỗi kết nối, tải xuống, tệp không có, xóa, kiểm tra tồn tại (7 ca) | Gửi đúng địa chỉ và tiêu đề xác thực; lỗi được chuyển thành lỗi hệ thống; tệp không có cho lỗi không tìm thấy; kiểm tra tồn tại trả đúng hoặc sai | Hành vi về kho lưu trữ của bản phân tích [3] | Đạt (ghi nhận 01/11/2026) | Đạt |

Kết quả tổng hợp theo bản ghi chạy ngày 01/11/2026: 25 ca kịch bản đạt, 17 ca kiểm tra tệp đạt, 7 ca lưu trữ đạt, tổng 49 ca đạt, 0 không đạt, 0 chưa chạy [4].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, phạm vi xem theo tổ chức: đạt, theo các hàng 1 đến 4 của Bảng 3.2 [4].

Mục tiêu 2, sản lượng theo tuyến và bài 500.000 đồng: đạt, theo các hàng 5, 6, 20 và 31 [4].

Mục tiêu 3, xác nhận hoặc từ chối và việc giữ kỳ lại: đạt, theo các hàng 13, 14, 22, 23, 24 và 30 [4].

Mục tiêu 4, tính lại kỳ và xem phiên bản cũ: đạt, theo các hàng 19, 20, 21 và 32 [4].

Mục tiêu 5, tệp bằng chứng: đạt, theo các hàng 7 đến 12, 15 đến 18, 25 đến 29 và 33 [4].

## 3.5. Giới hạn

Chức năng chưa có màn hình [3].

Quy định về tệp bằng chứng được sửa ngày 04/11/2026, sau ngày chạy kiểm thử [1][4]. Các ca ở Bảng 3.2 kiểm tra quy định tại ngày 01/11/2026, gồm loại tệp PDF, PNG, JPG [3]. Việc đưa chức năng về đúng quy định đã sửa thuộc chức năng đồng bộ quy trình ký duyệt của cùng phân hệ.

Bản ghi kiểm thử không nêu lần chạy với một dự án Supabase Storage thật. Spec không nêu phần này.

Phần trình duyệt và phê duyệt hai cấp không thuộc chức năng này [3].

## 3.6. Tham chiếu mã nguồn

Bảng 3.3. Tên khái niệm và tên trong mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Lớp nhận lời gọi về sao kê và tệp | OperatorStatementController | server/src/main/java/vn/unipass/controller/OperatorStatementController.java |
| Lớp nhận lời gọi xem sao kê của kỳ và tính lại | SettlementRunController | server/src/main/java/vn/unipass/controller/SettlementRunController.java |
| Dịch vụ xác nhận, từ chối, quản lý tệp | OperatorStatementServiceImpl | server/src/main/java/vn/unipass/service/impl/OperatorStatementServiceImpl.java |
| Dịch vụ tính lại kỳ | SettlementRunServiceImpl | server/src/main/java/vn/unipass/service/impl/SettlementRunServiceImpl.java |
| Giao diện lưu trữ tệp | EvidenceStorage | server/src/main/java/vn/unipass/service/EvidenceStorage.java |
| Bản cài đặt lưu trên Supabase Storage | SupabaseEvidenceStorage | server/src/main/java/vn/unipass/service/impl/SupabaseEvidenceStorage.java |
| Kiểm tra tệp, mã băm, đổi mét ra km | EvidenceValidator | server/src/main/java/vn/unipass/service/calculator/EvidenceValidator.java |
| Lập số sao kê | SettlementNumbers | server/src/main/java/vn/unipass/service/calculator/SettlementNumbers.java |
| Truy vấn sản lượng theo tuyến | PassAllocationJdbcRepository, findRouteBreakdownForRunAndOrganization | server/src/main/java/vn/unipass/repository/PassAllocationJdbcRepository.java |
| Truy xuất sao kê | OperatorStatementRepository | server/src/main/java/vn/unipass/repository/OperatorStatementRepository.java |
| Truy xuất tệp bằng chứng | StatementEvidenceRepository | server/src/main/java/vn/unipass/repository/StatementEvidenceRepository.java |
| Dữ liệu mẫu bài 500.000 đồng | ClearingDemoSeeder | server/src/main/java/vn/unipass/database/ClearingDemoSeeder.java |
| Bảng sao kê nhà vận hành | tblOperatorStatement | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Bảng dòng kỳ | tblSettlementLine | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Bảng tệp bằng chứng | tblStatementEvidence | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Cơ chế chặn sửa sao kê phiên bản cũ | TRG_tblOperatorStatement_Lock, TRG_tblSettlementLine_Lock | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Quyền xem kỳ | SETTLEMENT:READ | bảng quyền của phân hệ Đăng nhập |
| Quyền xác nhận sao kê | STATEMENT:CONFIRM | bảng quyền của phân hệ Đăng nhập |
| Quyền chạy và tính lại kỳ | SETTLEMENT:RUN | bảng quyền của phân hệ Đăng nhập |
| Vai trò kế toán nhà vận hành | OPERATOR_ACCOUNTANT | bảng vai trò của phân hệ Đăng nhập |
| Vai trò cán bộ điều hành bù trừ | CLEARING_OPERATOR | bảng vai trò của phân hệ Đăng nhập |
| Biến môi trường cấu hình lưu trữ | SUPABASE_URL, SUPABASE_KEY, SUPABASE_STORAGE_BUCKET, EVIDENCE_MAX_FILE_SIZE_BYTES, EVIDENCE_MAX_FILES_PER_STATEMENT | .env.example, application.properties |
| Lỗi tệp quá dung lượng, sai loại, quá số tệp, tệp rỗng | EVIDENCE_FILE_SIZE_EXCEEDED, EVIDENCE_FILE_TYPE_UNSUPPORTED, EVIDENCE_FILE_COUNT_EXCEEDED, EVIDENCE_FILE_EMPTY | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Lỗi lý do từ chối trống, sao kê không còn dự thảo, tệp bị khóa | STATEMENT_DISPUTE_REASON_REQUIRED, STATEMENT_NOT_DRAFT, EVIDENCE_LOCKED_AFTER_DISPUTE | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Lỗi người gọi không phải người lập kỳ | SETTLEMENT_RUN_NOT_MAKER | server/src/main/java/vn/unipass/exception/ErrorCode.java |
| Kiểm thử kịch bản (25 ca) | OperatorStatementScenarioTest | server/src/test/java/vn/unipass/clearing/OperatorStatementScenarioTest.java |
| Kiểm thử kiểm tra tệp (17 ca) | EvidenceValidatorTest | server/src/test/java/vn/unipass/service/calculator/EvidenceValidatorTest.java |
| Kiểm thử lưu trữ (7 ca) | SupabaseEvidenceStorageTest | server/src/test/java/vn/unipass/service/impl/SupabaseEvidenceStorageTest.java |

**Kết đoạn.** Chương 3 nêu cách triển khai theo tầng, tám lời gọi, 33 hàng kiểm thử gộp 49 ca đạt ngày 01/11/2026, đối chiếu năm mục tiêu, các giới hạn và bảng tên trong mã nguồn.

## Tài liệu tham chiếu

[1] Đặc tả yêu cầu phần Chia doanh thu và duyệt, phiên bản 0.4, mục 3 (yêu cầu UP-CLR-13, 14, 19, 20, 23, 29, 33) và mục 4 (kiểm tra). (docs/specs/kien/srs-08-bu-tru.md)
[2] Đặc tả Đăng nhập và phân quyền, yêu cầu UP-IAM-11 và mục kiểm tra tương ứng. (docs/specs/kien/srs-01-dang-nhap.md)
[3] Bản phân tích yêu cầu của chức năng xác nhận sao kê, được duyệt ngày 01/11/2026, mục 1 và mục 2. (.vibe/UNI-67/SPECS.md)
[4] Bản ghi kết quả kiểm thử của chức năng, lần chạy ngày 01/11/2026 lúc 03:00:11. (.vibe/UNI-67/TEST.md)
[5] Tài liệu API phân hệ Chia và Duyệt, các lời gọi về sao kê và tính lại kỳ. (docs/api/chia-duyet.md)
[6] Thiết kế cơ sở dữ liệu phần Chia doanh thu và duyệt, mục 4.10 và 4.14. (docs/database/08-revenue-clearing.md)
