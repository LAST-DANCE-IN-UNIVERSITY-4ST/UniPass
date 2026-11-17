Trạng thái dán: Sẵn sàng dán
Phân hệ / Module: Chia & Duyệt (Clearing) - Kiên
Người phụ trách: Kiên
Mã Jira: UNI-64
Nguồn tham chiếu: Đặc tả nhiệm vụ lược đồ bù trừ, mục 1 và mục 6 [.vibe/UNI-64/SPECS.md]; Kế hoạch cài đặt [.vibe/UNI-64/PLAN.md]; Bản ghi kết quả kiểm thử [.vibe/UNI-64/TEST.md]

# Chương 3 — Cài đặt và thử nghiệm lược đồ bù trừ

Chương này nêu cách cài đặt lược đồ bù trừ, bốn trigger khóa số, kết quả kiểm thử ngày 31/10/2026 và các giới hạn. Nhiệm vụ không có màn hình và không có lời gọi phía máy chủ [1].

## 3.1. Cách triển khai

Cơ sở dữ liệu là PostgreSQL 16, cấu trúc quản lý bằng Flyway. Một tệp thay đổi duy nhất (phiên bản 20) gồm tám phần: kỳ, sao kê, dòng kỳ, bảng cấu hình người duyệt cùng dữ liệu tạo sẵn, lượt duyệt, bảng tệp bằng chứng, các trigger, và vai trò thứ 12 [2][3]. Người phụ trách chọn gộp cột, trigger, cấu hình người duyệt và vai trò vào một tệp [3].

Các luật khóa số nằm trong bốn trigger chạy theo từng dòng trên lệnh thêm, sửa và xóa, nên áp dụng cho cả ứng dụng lẫn câu SQL gõ trực tiếp [4]. Mỗi trigger so dòng cũ với dòng mới sau khi bỏ các cột được phép đổi, nên một cột thêm sau này cũng tự bị khóa [5]. Trigger của sao kê và dòng kỳ đọc kỳ bằng khóa chia sẻ; không thấy kỳ thì để khóa ngoại báo lỗi [3]. Khi vi phạm, trigger trả một lỗi kèm câu tiếng Anh nêu luật [5].

Phía máy chủ, nhiệm vụ chỉ thêm tầng dưới cùng: sáu lớp ánh xạ bảng, sáu lớp truy vấn và chín kiểu liệt kê cho các cột có ràng buộc giá trị [1][2]. Khóa ngoại được ánh xạ bằng cột mã, không dùng quan hệ giữa các lớp [3]. Hibernate kiểm lớp khớp lược đồ lúc khởi động [3]. Tài khoản người duyệt thứ 17 do bộ tạo dữ liệu nhân viên thêm, bỏ qua tài khoản đã có [2]. Nhiệm vụ không thêm thư viện và không thêm biến môi trường [5].

## 3.2. Giao diện và giao tiếp

Spec không nêu giao diện hay lời gọi cho nhiệm vụ này: nhiệm vụ không có màn hình và không có điểm gọi phía máy chủ, nên không có tài liệu API [1].

Bốn trigger được nêu trong bảng sau [6].

Bảng 3.1. Bốn trigger khóa số và việc mỗi trigger chặn

| Trigger | Bảng và sự kiện | Việc chặn |
|---|---|---|
| Khóa kỳ | Kỳ, trước khi sửa hoặc xóa | Hạ version của kỳ. Kỳ đang chờ duyệt: đổi cột ngoài trạng thái, ghi chú và cột theo dõi. Kỳ đã khóa: đổi cột ngoài các cột đó, đổi trạng thái sai chuỗi đã duyệt, đang chi trả, đã đóng, và xóa [2][6] |
| Khóa sao kê | Sao kê, trước khi thêm, sửa hoặc xóa | Chèn vào kỳ đang chờ duyệt, kỳ đã khóa hoặc khác version hiện tại. Xóa khi kỳ đang chờ duyệt. Đổi kỳ hoặc version. Version cũ: xóa, đổi cột ngoài trạng thái, đổi trạng thái khác bị thay thế. Kỳ đã khóa: xóa, đổi cột ngoài trạng thái, đổi trạng thái sai chuỗi. Còn lại: đổi cột ngoài trạng thái, người xác nhận, thời điểm xác nhận và ghi chú xác nhận [2][6] |
| Khóa dòng kỳ | Dòng kỳ, trước khi thêm, sửa hoặc xóa | Chèn vào kỳ đang chờ duyệt, kỳ đã khóa hoặc khác version hiện tại. Xóa ở mọi trạng thái. Đổi kỳ hoặc version. Sửa dòng của version cũ hoặc của kỳ đã khóa. Còn lại: đổi mọi cột ngoài việc gán sao kê một lần khi cột còn trống. Lúc chèn và lúc gán: sao kê khác kỳ, version hoặc tổ chức của dòng [2][6] |
| Nhật ký duyệt chỉ thêm | Lượt duyệt, trước khi sửa hoặc xóa | Mọi lệnh sửa và xóa [2][6] |

Các trigger không chặn: xóa kỳ chưa khóa; chèn sao kê và dòng kỳ, hoặc xóa sao kê của version hiện tại, khi kỳ ở trạng thái nháp, đã tính, bị từ chối hoặc đã hủy; các bước chuyển trạng thái trước khi đã duyệt. Các bước này do phần xử lý của nhiệm vụ tính kỳ và duyệt kỳ kiểm [6].

## 3.3. Kiểm thử

Các ca kiểm thử được sinh từ đặc tả: 68 ca kịch bản (T1 đến T68) trên cơ sở dữ liệu thật và 9 ca đơn vị (U1 đến U9) [7]. Mỗi lớp test kịch bản tạo cơ sở dữ liệu mới rồi chạy Flyway từ phiên bản 1 đến 20; các ca SQL chạy trong một giao dịch rồi hủy bỏ. Môi trường chạy là Windows với Git Bash và PostgreSQL 16 trong Docker [7][8].

Bảng kết quả dưới đây gom các ca theo nhóm; mỗi nhóm có mã ca ở cột đầu. Cột nguồn ghi câu hỏi hoặc yêu cầu mà người phụ trách đã duyệt.

Bảng 3.2. Kết quả kiểm thử lược đồ bù trừ (chạy ngày 31/10/2026)

| Tình huống (mã ca) | Kết quả mong đợi | Nguồn của giá trị mong đợi | Kết quả quan sát | Kết luận |
|---|---|---|---|---|
| Chạy Flyway trên cơ sở dữ liệu trống (T1); khởi động có kiểm lớp khớp lược đồ (T2) | Áp đủ đến phiên bản 20; sáu lớp khớp lược đồ | Đặc tả nhiệm vụ, mục 1.1 và 1.3 [2][9] | Đạt | Đạt |
| Dữ liệu tạo sẵn (T3 đến T5) | Đúng 3 dòng cấu hình do tài khoản hệ thống tạo; 12 vai trò; 17 nhân viên | Yêu cầu UP-CLR-28; yêu cầu UP-IAM-15 [10][11] | Đạt | Đạt |
| Trạng thái và loại kỳ (T6 đến T8) | Trạng thái đã duyệt cấp 1 được nhận; trạng thái không tồn tại bị từ chối; kỳ thường thứ hai cùng tháng bị từ chối | Yêu cầu UP-CLR-17 và UP-CLR-27 [12][10] | Đạt (lỗi ràng buộc 23514 và 23505) | Đạt |
| Sao kê (T9 đến T12) | Một sao kê mỗi tổ chức mỗi version; sao kê đã xác nhận hoặc bị từ chối thiếu thông tin bị từ chối; số hiệu 31 ký tự được nhận | Yêu cầu UP-CLR-23 và thiết kế cơ sở dữ liệu, mục 4.10 [13][14] | Đạt | Đạt |
| Lượt duyệt (T13 đến T16) | Từ chối phải có lý do; một lượt đồng ý mỗi dòng cấu hình mỗi version; cấp duyệt khớp cấu hình | Yêu cầu UP-CLR-22 và UP-CLR-28 [13][10] | Đạt (lỗi 23514, 23505, 23503; ca T15 được sửa dữ liệu mẫu sau câu hỏi về khóa số, không sửa giá trị mong đợi) | Đạt |
| Tệp bằng chứng (T17 đến T19, T68) | Dung lượng 0, tệp Word, trùng khóa lưu trữ bị từ chối; xóa sao kê còn bằng chứng bị từ chối | Đặc tả nhiệm vụ, mục 1.1 [2][9] | Đạt (lỗi 23514, 23505, 23503) | Đạt |
| Khóa sau khi duyệt (T20 đến T28, T37, T49 đến T55) | Sửa số, đi lùi, xóa, chèn thêm bị từ chối; các bước tiến hợp lệ được nhận | Yêu cầu UP-CLR-08 và câu trả lời về khóa số [4][9] | Đạt | Đạt |
| Khóa version cũ (T29 đến T33, T61) | Chỉ chuyển sang bị thay thế, số và lý do giữ nguyên; sửa, xóa, chèn sai version bị từ chối; version hiện tại vẫn gán được sao kê | Yêu cầu UP-CLR-20 và câu trả lời về version cũ [6][9] | Đạt | Đạt |
| Không đổi kỳ và version (T38 đến T41) | Chuyển dòng sang kỳ đã duyệt, chuyển sao kê sang kỳ khác, hạ version của dòng và của kỳ đều bị từ chối | Câu trả lời về không đổi kỳ và version [9] | Đạt | Đạt |
| Số khóa ngay khi ghi, kỳ chờ duyệt (T42 đến T47) | Sửa số của sao kê đã xác nhận, sửa số của dòng kỳ, gán lại sao kê bị từ chối; sao kê từ nháp sang đã xác nhận kèm người và thời điểm được nhận; kỳ đã duyệt cấp 1 sửa tổng bị từ chối, sang đã duyệt kèm ghi chú được nhận | Câu trả lời về khóa số ngay khi ghi [9] | Đạt | Đạt |
| Nhật ký duyệt chỉ thêm (T48) | Sửa quyết định, sửa ghi chú, xóa lượt duyệt đều bị từ chối | Câu trả lời về nhật ký duyệt; đặc tả Chia doanh thu và duyệt, mục 3.3 [9][15] | Đạt | Đạt |
| Ghi qua lớp ánh xạ (T34, T55); seeder chạy lần hai (T35); chỉ mục khóa ngoại (T36); kỳ không tồn tại (T56) | Lưu và đọc lại đúng kiểu liệt kê và số tiền; vẫn 17 nhân viên; có chỉ mục mới; chèn dòng cho kỳ không có báo lỗi khóa ngoại | Đặc tả nhiệm vụ, mục 1.1 đến 1.3 và câu trả lời về kiểm thử [2][9] | Đạt | Đạt |
| Kỳ chờ duyệt giữ nguyên bộ dòng (T57 đến T60) | Chèn sao kê hoặc dòng kỳ, xóa sao kê vào kỳ chờ duyệt, và xóa dòng kỳ ở kỳ đã tính đều bị từ chối | Câu trả lời về kỳ chờ duyệt; thiết kế cơ sở dữ liệu, mục 4.9 [9][14] | Đạt | Đạt |
| Dòng kỳ vào đúng sao kê (T62 đến T64) | Gán dòng vào sao kê đã duyệt của kỳ khác, sao kê bị thay thế hoặc sao kê của tổ chức khác bị từ chối | Câu trả lời về gán dòng kỳ [9] | Đạt | Đạt |
| Ghi cùng lúc với duyệt (T65) | Kết nối ghi dòng kỳ phải chờ giao dịch đang duyệt kỳ (lỗi hết thời gian chờ khóa 55P03) | Câu trả lời về khóa chia sẻ [9] | Đạt | Đạt |
| Ràng buộc bảng cấu hình người duyệt (T66, T67) | Dòng cấu hình trùng và điều kiện áp dụng không hợp lệ bị từ chối | Đặc tả nhiệm vụ, mục 1.1 [2] | Đạt (lỗi 23505, 23514) | Đạt |
| Kiểm thử đơn vị (U1 đến U9) | Mỗi kiểu liệt kê có đúng các giá trị mà ràng buộc của đặc tả cho phép | Đặc tả nhiệm vụ, mục 1.3 [2] | Đạt (9 trên 9) | Đạt |

Tổng kết, chạy ngày 31/10/2026: ba lớp test kịch bản đạt 107 trên 107 (74, 24 và 9 test), test đơn vị đạt 9 trên 9, tổng bốn lớp đạt 116 trên 116; toàn bộ test của máy chủ đạt 511 trên 511, không lỗi, không bỏ qua. Không giá trị mong đợi nào bị sửa [7]. Không ca nào không đạt hay chưa chạy. Mọi luật của đặc tả có ít nhất một ca test [7].

## 3.4. Kết quả đối chiếu với đặc tả

Mục tiêu 1, có đủ cột version, cột xác nhận và hai bảng mới: đạt, theo nhóm Flyway, sao kê, lượt duyệt và tệp bằng chứng ở Bảng 3.2 [7].

Mục tiêu 2, số đã ghi và số đã duyệt không đổi được: đạt, theo nhóm khóa sau khi duyệt, số khóa ngay khi ghi và khóa kỳ chờ duyệt [7].

Mục tiêu 3, version cũ giữ nguyên số: đạt, theo nhóm khóa version cũ và nhóm không đổi kỳ và version [7].

Mục tiêu 4, nhật ký duyệt chỉ thêm: đạt, theo nhóm nhật ký duyệt chỉ thêm [7].

Mục tiêu 5, dữ liệu tạo sẵn: đạt, theo nhóm dữ liệu tạo sẵn và ca seeder chạy lần hai [7].

Mục tiêu 6, các lớp Java khớp lược đồ: đạt, theo ca khởi động có kiểm khớp, ca ghi và đọc lại, và 9 ca đơn vị [7].

Bản ghi kiểm thử kết luận mã khớp đặc tả [7].

## 3.5. Giới hạn

- Các trigger không xét lệnh xóa toàn bộ bảng và không xét việc chủ bảng tắt trigger [4][5].
- Phần xử lý (tính kỳ, trình duyệt, duyệt, từ chối) chưa có trong nhiệm vụ này; các bước chuyển trạng thái trước khi đã duyệt do nhiệm vụ sau kiểm [6].
- Nhiệm vụ không có màn hình và không có tài liệu API [1].
- Các thay đổi lược đồ về sau (trạng thái tự xác nhận, thêm loại tệp, đổi mã và tên của Sở) thuộc nhiệm vụ khác, ghi ở đặc tả Chia doanh thu và duyệt, mục 3.1 [16].

## 3.6. Tham chiếu mã nguồn

| Khái niệm | Tên trong mã | Vị trí |
|---|---|---|
| Tệp thay đổi cơ sở dữ liệu của nhiệm vụ | V20__clearing_approval.sql | server/src/main/resources/db/migration/V20__clearing_approval.sql |
| Trigger khóa kỳ | TRG_tblSettlementRun_Lock | V20__clearing_approval.sql |
| Trigger khóa sao kê | TRG_tblOperatorStatement_Lock | V20__clearing_approval.sql |
| Trigger khóa dòng kỳ | TRG_tblSettlementLine_Lock | V20__clearing_approval.sql |
| Trigger nhật ký duyệt chỉ thêm | TRG_tblSettlementApproval_AppendOnly | V20__clearing_approval.sql |
| Kỳ bù trừ | SettlementRun, SettlementRunRepository | server/src/main/java/vn/unipass/entity/SettlementRun.java; server/src/main/java/vn/unipass/repository/SettlementRunRepository.java |
| Dòng kỳ | SettlementLine, SettlementLineRepository | server/src/main/java/vn/unipass/entity/SettlementLine.java |
| Sao kê nhà vận hành | OperatorStatement, OperatorStatementRepository | server/src/main/java/vn/unipass/entity/OperatorStatement.java |
| Lượt duyệt | SettlementApproval, SettlementApprovalRepository | server/src/main/java/vn/unipass/entity/SettlementApproval.java |
| Cấu hình người duyệt | ApprovalPolicy, ApprovalPolicyRepository | server/src/main/java/vn/unipass/entity/ApprovalPolicy.java |
| Tệp bằng chứng | StatementEvidence, StatementEvidenceRepository | server/src/main/java/vn/unipass/entity/StatementEvidence.java |
| Các kiểu liệt kê (trạng thái kỳ, loại kỳ, chu kỳ, trạng thái sao kê, loại doanh thu, nguồn tiền, chiều ghi, quyết định duyệt, điều kiện áp dụng) | SettlementRunStatus, SettlementRunType, SettlementPeriodType, OperatorStatementStatus, RevenueClass, FundingSource, SettlementDirection, ApprovalDecision, ApprovalAppliesWhen | server/src/main/java/vn/unipass/enums/ |
| Tạo tài khoản người duyệt Sở Tài chính | StaffSeeder | server/src/main/java/vn/unipass/database/StaffSeeder.java |
| Test kịch bản của lược đồ | ClearingSchemaScenarioTest, SchemaMigrationTest, IamSeedScenarioTest | server/src/test/java/vn/unipass/ |
| Test đơn vị của kiểu liệt kê | ClearingEnumsTest | server/src/test/java/vn/unipass/enums/ClearingEnumsTest.java |

**Kết đoạn.** Mục 3.1 đến 3.6 nêu cách cài đặt lược đồ và bốn trigger, bảng việc mỗi trigger chặn, kết quả 68 ca kịch bản cùng 9 ca đơn vị, đối chiếu sáu mục tiêu, các giới hạn và bảng tên trong mã.

## Tài liệu tham chiếu

[1] Đặc tả nhiệm vụ lược đồ bù trừ, mục 2 (ngoài phạm vi: không máy chủ, không màn hình, không tài liệu API). (.vibe/UNI-64/SPECS.md)
[2] Đặc tả nhiệm vụ lược đồ bù trừ, mục 1 (mục 1.1 đến 1.3: thay đổi cơ sở dữ liệu, seeder, mã Java), phiên bản đã duyệt 31/10/2026. (.vibe/UNI-64/SPECS.md)
[3] Đặc tả nhiệm vụ lược đồ bù trừ, mục 4, các câu hỏi về số tệp thay đổi, cách viết mã Java và khóa chia sẻ, kèm câu trả lời ngày 31/10/2026. (.vibe/UNI-64/SPECS.md)
[4] Biên bản rà soát vòng 1 của nhiệm vụ lược đồ bù trừ, mục F6 và ghi chú cuối (phạm vi trigger theo từng dòng). (.vibe/UNI-64/REVIEW.md)
[5] Kế hoạch cài đặt lược đồ bù trừ, mục về trigger, thư viện và biến môi trường. (.vibe/UNI-64/PLAN.md)
[6] Đặc tả nhiệm vụ lược đồ bù trừ, mục 1.1, các dòng về trigger khóa kỳ, sao kê, dòng kỳ và nhật ký duyệt. (.vibe/UNI-64/SPECS.md)
[7] Bản ghi kết quả kiểm thử lược đồ bù trừ, các lần chạy ngày 31/10/2026: 116 trên 116 test của nhiệm vụ và 511 trên 511 test của máy chủ đạt. (.vibe/UNI-64/TEST.md)
[8] Bản ghi giao hàng của nhiệm vụ lược đồ bù trừ, ghi chú về máy Windows và Git Bash. (.vibe/UNI-64/DELIVERY.md)
[9] Đặc tả nhiệm vụ lược đồ bù trừ, mục 4, các câu hỏi và câu trả lời của người phụ trách về khóa số, version cũ, nhật ký duyệt, kỳ chờ duyệt, gán dòng kỳ và kiểm thử. (.vibe/UNI-64/SPECS.md)
[10] Đặc tả yêu cầu Chia doanh thu và duyệt (UP-SRS-08), bản 0.4, 04/11/2026, mục 3, yêu cầu UP-CLR-28 và UP-CLR-27. (docs/specs/kien/srs-08-bu-tru.md)
[11] Đặc tả yêu cầu Đăng nhập và phân quyền, bản 0.5, mục 3, yêu cầu UP-IAM-15 (vai trò thứ 12). (docs/specs/kien/srs-01-dang-nhap.md)
[12] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-17 (một kỳ mỗi tháng).
[13] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3, yêu cầu UP-CLR-22 và UP-CLR-23.
[14] Thiết kế cơ sở dữ liệu miền doanh thu và bù trừ (08-revenue-clearing), mục 4.9 và 4.10. (docs/database/08-revenue-clearing.md)
[15] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.3 (dấu vết duyệt).
[16] Đặc tả yêu cầu Chia doanh thu và duyệt, bản 0.4, mục 3.1, các dòng ghi thay đổi cơ sở dữ liệu sau nhiệm vụ này.
