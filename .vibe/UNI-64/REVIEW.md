# Review vòng 1: UNI-64 (auto-review)

## 1. Kết luận

`KHÔNG KHỚP`

Lý do (một câu): 479/479 test đạt và mã khớp từng câu B1–B28 như đã viết, nhưng còn một lỗi Major đã xác nhận (F1: đổi `SettlementRunId`/`RunVersion` bằng `UPDATE` lách được B16, B28, UP-CLR-08, UP-CLR-20) và bốn câu hỏi CRITICAL chưa có trả lời (R1–R4). Theo `unipass-review` §2 và §6, chưa được ghi `KHỚP SPEC`.

Đã đọc: `SPECS.md`, `PLAN.md`, `TEST.md`, `SESSION.md`; ba trang overview `uni-64-migration-bu-tru.md`; `docs/database/08-revenue-clearing.md` §2, §3, §4.8–§4.14, §5, §9; `docs/database/01-iam-rbac.md` §7; `docs/specs/kien/srs-08-bu-tru.md` §2, §3.1, §3.3, §4; `docs/specs/kien/srs-01-dang-nhap.md` §3.3; V11, V17, V20; 6 entity, 6 repository, 9 enum, `StaffSeeder`; 4 lớp test. Kết quả test kiểm lại bằng báo cáo surefire có sẵn (không chạy lại): `ClearingSchemaScenarioTest` 42, `SchemaMigrationTest` 24, `IamSeedScenarioTest` 9, `ClearingEnumsTest` 9, cả 48 lớp cộng lại 479 chạy, 0 hỏng, 0 lỗi, 0 bỏ qua (`server/target/surefire-reports/*.txt`, 31/10/2026 17:54).

Viết tắt đường dẫn: `V20` = `server/src/main/resources/db/migration/V20__clearing_approval.sql`; `CSST` = `server/src/test/java/vn/unipass/clearing/ClearingSchemaScenarioTest.java`; `08` = `docs/database/08-revenue-clearing.md`; `srs-08` = `docs/specs/kien/srs-08-bu-tru.md`.

### Đối chiếu nhanh (spec → mã → test)

| Spec | Mã | Ca test | Kết quả |
|---|---|---|---|
| B1, B2 | `V20:7-15` | T6a, T6b, T7, T8 | Khớp, Đạt |
| B3–B6, B22 | `V20:19-41` | T9–T12 | Khớp, Đạt |
| B7, B26 | `V20:44-48` | T33, T36 | Khớp, Đạt |
| B11, B12, B23 | `V20:52-80` | T3, T34 | Khớp, Đạt. Loại tổ chức của seed có trong V03 CHECK và V17 (`V17__iam_seed.sql:101-103`) |
| B8–B10, B24 | `V20:83-93` | T13–T16 | Khớp, Đạt |
| B13, B25 | `V20:97-117` | T17–T19 | Khớp, Đạt |
| B15 | `V20:124-155`, `V20:195-208`, `V20:251-254` | T20–T28 | Khớp với Q2, Q2b, Q2c khi đọc; còn lỗ F1, câu hỏi R2, R3 |
| B16 | `V20:174-176`, `V20:183-193`, `V20:238-250` | T29–T33 | Khớp với Q3 với `INSERT`; `UPDATE` lách được (F1) |
| B28 | `V20:171-173`, `V20:235-237` | T37a, T37b | Khớp với `INSERT`; `UPDATE` lách được (F1) |
| B14 | `V20:270-278` | T4 | Khớp với 01 §7 dòng 371, 393, 404 |
| B17 | `StaffSeeder.java:54` | T5, T35 (`IamSeedScenarioTest` T9, T10, T12) | Khớp với srs-01 §3.3 dòng 160 |
| B18–B21, B18a | 6 entity, 6 repository, 9 enum | T2, T34, U1–U9 | Khớp: tên cột, độ dài, kiểu (`smallint`↔`Short`, `bigint`↔`Long`, `char(n)` có `@JdbcTypeCode(CHAR)`), cột null được đều khớp V11 + V20 |

Ba trigger, đối chiếu "không thừa, không thiếu":
- Q2 (a)(b)(c)(d), Q2b, Q2c: đủ. Kỳ khóa chỉ đổi `status`, `notes`, `updatedat`, `updatedby`, `rowversion` (`V20:129`, `V20:141`); bước `Status` của kỳ đúng hai cặp (`V20:144-147`); sao kê kỳ khóa chỉ đổi `Status` và audit (`V20:165`, `V20:199`), đúng bốn cặp của Q2c (`V20:202-206`); cấm xóa ở cả ba bảng (`V20:138-139`, `V20:196-197`, `V20:251-253`). Không có luật nào ngoài các câu trả lời.
- Q3 (a)(b)(c): đủ với `INSERT`, `UPDATE`, `DELETE` của dòng cũ. Riêng điều kiện "version cũ" đọc `RunVersion` hiện tại của kỳ (`V20:181-183`, `V20:245-247`), nên đổi `RunVersion` của kỳ hay của dòng làm đổi luật áp vào dòng (F1, R1).
- Q12: đủ với `INSERT` (`V20:169-173`, `V20:233-237`), không có nhánh cho `UPDATE` chuyển dòng vào kỳ đã khóa (F1, R1).
- Thứ tự nhánh: dòng version cũ của kỳ đã khóa đi nhánh Q3a trước (`V20:183`) nên không bị luật Q2c (R3).

Test: mọi số mong đợi đọc từ spec (Q-id, 08 §, 01 §7 ghi ngay dòng assert, ví dụ `CSST:133-135`, `IamSeedScenarioTest.java:39, 91, 117`). Việc đổi số mong đợi ở `SchemaMigrationTest.java:55-56` và `IamSeedScenarioTest.java` (11→12, 16→17, 7→8) đã được duyệt ở Q10. T18 đổi đầu vào, không đổi kỳ vọng, có ghi lại (`TEST.md:30`). Không có số tiền khóa nào bị đổi; `AMOUNT = 216_585` chỉ là số mẫu có ghi nguồn (`CSST:53-54`).

## 2. Câu hỏi cho người

Mọi câu dưới đây là CRITICAL (khóa số sau duyệt, version, dấu vết duyệt). Agent không chọn đáp án.

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | `UPDATE` cột khóa làm lách luật Q3c, Q12 và UP-CLR-20. (1) Đổi `tblSettlementLine.SettlementRunId` hay `tblOperatorStatement.SettlementRunId` của một dòng ở kỳ đang mở sang một kỳ đã `APPROVED`: trigger chỉ đọc kỳ cũ `old.SettlementRunId`, kỳ đó chưa khóa nên cho qua. (2) Đổi `RunVersion` của dòng version hiện tại thành số nhỏ hơn: tương đương chèn vào version cũ. (3) Giảm `tblSettlementRun.RunVersion` khi kỳ chưa khóa (2 → 1): sao kê và dòng của version 1 thành "hiện tại", sửa và xóa được | Q3c "cấm chèn dòng có RunVersion khác version hiện tại"; Q12 "chon A" (chặn `INSERT`); srs-08:67 UP-CLR-08; srs-08:79 UP-CLR-20 "Không sửa, không xóa"; 08:127 "cấm UPDATE số tiền trên run/line/statement"; 08:283 "`RunVersion` tăng khi tính lại" | `V20:131-136` (kỳ chưa khóa thì không kiểm gì); `V20:181`, `V20:210-213`; `V20:245`, `V20:256-259` | Câu trả lời Q3c và Q12 chỉ nói `INSERT`. Có chặn cả ba đường `UPDATE` trên không, và chặn đến đâu? | Các phương án để chọn: (A) cấm đổi `SettlementRunId`, `RunVersion` của sao kê và dòng kỳ ở mọi trạng thái, và cấm giảm `RunVersion` của kỳ; (B) chỉ áp luật `INSERT` (kỳ đích chưa khóa, version bằng version hiện tại) cho `UPDATE` khi hai cột đó đổi, và cấm giảm `RunVersion` của kỳ; (C) để service giữ, trigger giữ như hiện tại |
| R2 | CRITICAL | Khóa số trước `APPROVED`. Trigger chỉ khóa từ `APPROVED`. Trong lúc kỳ `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, số tiền của sao kê đã `CONFIRMED` và `AmountVnd` của dòng kỳ hiện tại vẫn sửa được. Ví dụ: kế toán Transerco đã `CONFIRMED` 216.585, sau đó sửa `GrossRevenueVnd`/`NetPayableVnd` mà trạng thái vẫn `CONFIRMED`; hoặc sau khi cấp 1 duyệt, sửa `AmountVnd` rồi cấp 2 duyệt số cấp 1 chưa thấy. `InputDataHash` chỉ băm id đầu vào (08:286), không bắt được số tiền đổi | Hai nguồn lệch: 08:339 "Dòng chỉ thêm, không sửa, không xóa" (không giới hạn trạng thái) và 08:484 "`tblSettlementRun` → `tblSettlementLine` RESTRICT sau CALCULATED", so với câu trả lời Q2 (khóa từ `APPROVED`) và 08:326 "`OperatorStatementId` gán sau khi gom statement" (cần `UPDATE`) | `V20:195`, `V20:210-213`; `V20:251`, `V20:256-259`; T33 (`CSST:626-639`) xác nhận dòng kỳ mở sửa được | Số của kỳ và sao kê có phải khóa từ một trạng thái sớm hơn `APPROVED` không? Nếu có, từ trạng thái nào và cột nào vẫn được đổi (ví dụ `OperatorStatementId` trước `CALCULATED`, `Status`/`ConfirmedBy`/`ConfirmedAt`/`ConfirmComment` của sao kê lúc xác nhận)? | Các phương án: (A) giữ Q2, khóa từ `APPROVED`, ghi rõ 08:339 và 08:484 là luật service; (B) khóa số tiền của dòng kỳ và sao kê từ `CALCULATED` (dòng kỳ chỉ thêm, chỉ gán `OperatorStatementId` khi `DRAFT`); (C) khóa từ `PENDING_APPROVAL`; (D) để task duyệt băm thêm số tiền vào `InputDataHash` |
| R3 | CRITICAL | Sao kê version cũ trong kỳ đã khóa. Trigger xét "version cũ" trước "kỳ đã khóa", nên sao kê version 1 của kỳ đã `APPROVED` ở version 2 đi được `DRAFT/CONFIRMED/FINAL/PAID → SUPERSEDED`, dù Q2c chỉ cho bốn bước | Q2c (chỉ `CONFIRMED → FINAL`, `FINAL → PAYOUT_SCHEDULED → PAID/PARTIALLY_PAID`); Q3a (version cũ chỉ đổi thành `SUPERSEDED`). Hai câu trả lời chồng nhau, không câu nào nói thứ tự | `V20:183-193` chạy trước `V20:195-208` | Khi hai luật cùng áp, luật nào thắng? | (A) Q3a thắng (như mã hiện tại); (B) Q2c thắng: sao kê version cũ của kỳ đã khóa không đổi gì; (C) cả hai: chỉ cho `→ SUPERSEDED` khi kỳ chưa khóa |
| R4 | CRITICAL | Nhật ký duyệt không bị khóa. `tblSettlementApproval` của kỳ đã `APPROVED` vẫn `UPDATE` (`Decision`, `DecidedAt`, `Comment`, `RunVersion`) và `DELETE` được; chỉ có trigger maker ≠ checker của V11 | srs-08:136 "dấu vết người duyệt, thời điểm, version nằm ở `tblSettlementApproval` (Q97)"; 08:399 gọi bảng là "nhật ký duyệt"; không câu nào nói bảng chỉ thêm. Q2 không hỏi bảng này | `V11__clearing.sql:161-182` (chỉ kiểm `DecidedBy`); V20 không có trigger cho bảng này | Lượt duyệt có phải chỉ thêm, không sửa, không xóa không? Làm trong UNI-64 (thêm vào `PLAN.md`) hay để task duyệt? | (A) trigger chỉ thêm ngay trong V20; (B) task duyệt làm; (C) không khóa |
| D1 | CRITICAL | (Thêm bởi `auto-review-docs` khi viết lại tài liệu sau Q13–Q17.) Kỳ đang chờ duyệt (`PENDING_APPROVAL`, `LEVEL_1_APPROVED`) vẫn **chèn** được sao kê và dòng kỳ mới cùng version, và **xóa** được sao kê và dòng kỳ của version hiện tại. Ví dụ: sau khi cấp 1 duyệt, xóa một dòng `PASS_PRORATA` của Transerco hoặc chèn thêm một dòng; cột tổng của `tblSettlementRun` không đổi, cấp 2 duyệt một bộ dòng cấp 1 chưa thấy. Đây đúng là tình huống R2 nêu, nhưng đi bằng `INSERT`/`DELETE` thay vì `UPDATE` | 08 §4.9 "Dòng chỉ thêm, không sửa, không xóa" (nguồn ghi ở B30); Q14 (B) chỉ nói "Kỳ: cột số khóa cả khi `PENDING_APPROVAL`, `LEVEL_1_APPROVED`" và luật `UPDATE` của sao kê, dòng kỳ; Q12 chặn chèn chỉ từ `APPROVED`; không câu trả lời nào nói xóa sao kê, dòng kỳ của version hiện tại | `V20:195` (sao kê, chèn), `V20:240-242` (sao kê, xóa); `V20:273` (dòng kỳ, chèn), `V20:300-302` (dòng kỳ, xóa) | Có chặn chèn, xóa sao kê và dòng kỳ khi kỳ đang chờ duyệt không? Có cấm xóa dòng kỳ ở mọi trạng thái (đúng chữ 08 §4.9) không? | (A) Giữ mã, để task duyệt kiểm (ví dụ băm số tiền vào `InputDataHash`); ghi rõ ở 08. (B) Trigger chặn chèn, xóa sao kê và dòng kỳ khi kỳ ở `PENDING_APPROVAL`, `LEVEL_1_APPROVED`. (C) Như B, thêm cấm xóa dòng kỳ ở mọi trạng thái; tính lại thì tạo version mới. Tài liệu hiện mô tả đúng mã (chương 3 §3.2.3), không nói quá |

## 3. Phát hiện

Không có Blocker. Lỗi Major F1 làm kết luận là `KHÔNG KHỚP`.

| # | Mức | Trạng thái | Loại sửa | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | Mã | `V20:131-136`, `V20:181`, `V20:210-213`, `V20:245`, `V20:256-259` | srs-08:67 UP-CLR-08; srs-08:79 UP-CLR-20; Q3c; Q12 (B16, B28) | (a) Kỳ X `CALCULATED` v1 có dòng kỳ L (v1). Kỳ Y `APPROVED` v1. `update tblSettlementLine set SettlementRunId = Y where SettlementLineId = L`: trigger đọc kỳ X (chưa khóa, cùng version), cho qua. Tổng dòng của kỳ Y đã duyệt tăng 216.585 mà không ai duyệt lại. Sao kê cũng chuyển được như vậy, nếu không trùng `(SettlementRunId, OrganizationId, RunVersion)`. (b) Kỳ X v2 `CALCULATED`, sao kê v1 `SUPERSEDED` (giữ lý do "Thiếu chuyến ngày 14"). `update tblSettlementRun set RunVersion = 1` (kỳ chưa khóa nên `V20:131-136` cho qua), rồi sửa số hay xóa sao kê, dòng kỳ v1: đều được, trái UP-CLR-20. (c) `update tblSettlementLine set RunVersion = 1` cho dòng v2 của kỳ v2: dòng vào version cũ, đúng điều Q3c muốn chặn | Chờ R1. Khi có trả lời: thêm nhánh `UPDATE` cho cột `SettlementRunId`, `RunVersion` ở `unipass_operator_statement_lock` và `unipass_settlement_line_lock` (kiểm kỳ đích bằng `new.SettlementRunId`), thêm điều kiện `RunVersion` của kỳ không giảm ở `unipass_settlement_run_lock` (trigger phải chạy cả khi kỳ chưa khóa). Thêm ca test cho ba tình huống |
| F2 | Minor | Nghi ngờ | Mã | `V20:170`, `V20:181`, `V20:234`, `V20:245` | srs-08:67 UP-CLR-08; Q12 | Hàm trigger đọc `Status` của kỳ bằng `select` không khóa dòng. Giao dịch A đổi kỳ `LEVEL_1_APPROVED → APPROVED` (giữ khóa `FOR NO KEY UPDATE`, chưa commit); giao dịch B chèn dòng kỳ: `select` thấy bản đã commit `LEVEL_1_APPROVED`, kiểm FK chỉ lấy `FOR KEY SHARE` (không xung đột), nên B chèn được, rồi A commit. Kết quả: dòng mới trong kỳ đã duyệt. Cần một test hai kết nối để xác nhận | Đọc kỳ bằng `select … for share` trong ba hàm, để `INSERT`/`UPDATE` dòng con chờ giao dịch duyệt. Không đổi luật |
| F3 | Minor | Xác nhận | Mã | `V20:174-176`, `V20:238-240` | 08 §5 (khóa ngoại); `unipass-backend` (Responses and errors: 404/409/422 theo luật) | Chèn sao kê hay dòng kỳ với `SettlementRunId` không tồn tại: `run_version` là `null`, trigger báo `P0001` "is for version 1 but the settlement run is at version <NULL>" thay vì lỗi khóa ngoại `23503`. Task sau sẽ nhận nhầm loại lỗi | Khi không tìm thấy kỳ (`not found`), `return new` để khóa ngoại tự báo `23503`, hoặc báo lỗi riêng "settlement run % does not exist" |
| F4 | Minor | Xác nhận | Mã | `V20:61`, `V20:63`; `PLAN.md:29` | `SPECS.md:39` "Mọi khóa ngoại mới có index (`unipass-backend`)"; `.claude/rules/unipass-backend.md` (Database: "A foreign key added in a migration has an index") | `tblApprovalPolicy.CreatedBy`, `UpdatedBy` là khóa ngoại mới, không có index. `PLAN.md:29` tự đặt ngoại lệ "như V18", không có câu trả lời nào trong `SPECS.md` cho ngoại lệ này. Bảng có 3 dòng nên không ảnh hưởng hiệu năng, nhưng lệch câu spec | Thêm hai index (V20 chưa commit), hoặc ghi ngoại lệ thành câu trả lời của người vào `SPECS.md` |
| F5 | Minor | Xác nhận | Mã | `CSST:731-737`, `CSST:377-389`, `CSST:666`, `CSST:670` | B15 (`SPECS.md:29`), checklist I (biên và ca lỗi cho luật CRITICAL) | Luật B15 khóa ba trạng thái nhưng mọi ca chỉ dựng kỳ `APPROVED`. Chưa có ca: kỳ `PAYOUT_IN_PROGRESS`/`CLOSED` bị sửa số, bị xóa, bị chèn; `APPROVED → CLOSED` (nhảy bước) và `APPROVED → VOID` bị chặn; `PAYOUT_SCHEDULED → PARTIALLY_PAID` được nhận; `ConfirmedBy`/`ConfirmComment` của sao kê kỳ khóa bị chặn; đổi riêng `UpdatedAt`, `UpdatedBy`, `RowVersion` của kỳ hay sao kê đã khóa được nhận. Ca cuối quan trọng vì service sau ghi qua JPA (`@Version`, `@UpdateTimestamp` ở `BaseEntity.java:28-38`): nếu nhánh này sai, mọi `save()` kỳ đã duyệt sẽ hỏng. Đọc mã thì đúng (`V20:129`, `V20:165`), nhưng chưa có test. T34 dùng đồng hồ thật `OffsetDateTime.now()` | Thêm các ca trên vào `TEST.md` (lấy kỳ vọng từ Q2, Q2b, Q2c) và `CSST`; ca audit nên đi qua repository (`SettlementRunRepository.saveAndFlush` đổi `status` của kỳ `APPROVED`). Dùng thời điểm cố định trong T34 |
| F6 | Minor | Xác nhận | Tài liệu | `docs/overview/chuong-1-co-so/kien/uni-64-migration-bu-tru.md:35`; `docs/overview/chuong-3-cai-dat-kiem-thu/kien/uni-64-migration-bu-tru.md:18`; `08:564`; `SPECS.md:122-123`, `SPECS.md:137` | F1, R1 | Trang overview viết trigger "chặn cả trường hợp" câu SQL sai và "áp dụng cho … người sửa trực tiếp bằng SQL"; 08 §9 viết "không chèn sao kê, dòng kỳ mới". Với F1, `UPDATE` vẫn chuyển được dòng vào kỳ đã duyệt, nên các câu này nói quá. `SPECS.md` §6 vẫn ở kết luận bước 3, cột "Kết quả bước 4" trống | Sau khi sửa F1 theo R1: cập nhật ba chỗ cho khớp luật cuối cùng, điền cột bước 4 của `SPECS.md` §6 và bảng đối chiếu chương 3 |

Ghi chú không thành lỗi:
- Entity khớp migration: độ dài `RunNo` 30, `StatementNo` 60, `RevenueClass` 25, `FundingSource` 20, `Direction` `char(2)`, `PolicyCode` 40, `RequiredRoleCode` 50, `RequiredOrganizationType` 25, `AppliesWhen` 20, `FileName` 255, `ContentType` 50, `StorageKey` 300, `Sha256` `char(64)`, `Comment`/`ConfirmComment` 500, `Description` 300 (`SettlementRun.java:36`, `OperatorStatement.java:40`, `SettlementLine.java:54-65`, `ApprovalPolicy.java:28-48`, `StatementEvidence.java:38-54`, `SettlementApproval.java:46-57`); tiền `Long` (B21); gói phẳng (Q9g); khóa ngoại bằng cột id (Q9b); ba lớp kế thừa `BaseEntity` (Q9c).
- `StaffSeeder.java:54` khớp srs-01:160 (mã, tổ chức, chức danh, vai trò, email); `StaffSeeder.java:174-175` để `OrganizationId` của lượt gán rỗng cho vai trò `GLOBAL`, khớp srs-01:170-172.
- `V20:271` tên vai trò khớp 01 §7 dòng 371; quyền khớp dòng 393; không có mật khẩu hay bí mật trong V20.

## 4. Đề xuất bổ sung

Đây là đề xuất, không phải lỗi. Không đưa vào mã của task này nếu người chưa đồng ý.

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Lỗi trigger đều là `P0001`; task tính kỳ và task duyệt sẽ phải đọc chuỗi thông báo để đổi sang `ErrorCode` (422/409), nếu không sẽ thành 500 qua `GlobalExceptionHandler` | srs-08 §3.3; `unipass-backend` bảng HTTP không nói lỗi trigger | Mỗi luật một `errcode` riêng (`raise exception using errcode = …`) và một bảng ánh xạ sang `ErrorCode` trong task duyệt | S | Có, nếu làm cùng R1 |
| P2 | Sao kê `PARTIALLY_PAID` không đi tiếp `PAID` được (đã ghi ở `SPECS.md:139`); kỳ không đi `CLOSED` được nếu còn sao kê trả thiếu | Q2c; 08:359 | Ghi câu hỏi cho task chi trả (ngoài P0) khi mở lại; không làm ở 20/11 | S | Không (chi trả ngoài P0) |
| P3 | Kỳ có thể lên `PENDING_APPROVAL` khi sao kê version cũ chưa sang `SUPERSEDED` (trigger không bắt buộc) | srs-08:126, srs-08:138 ("mọi sao kê của version cũ … chuyển `SUPERSEDED`") không nói ai kiểm | Task tính lại chuyển mọi sao kê version cũ sang `SUPERSEDED` trong cùng giao dịch tăng `RunVersion`; task trình duyệt kiểm không còn sao kê cũ khác `SUPERSEDED` | S | Có |
| P4 | Khóa bằng chứng sau `DISPUTED` (08:473 luật 3) chưa có ở DB, đã để task bằng chứng làm (Q7) | 08 §4.14 luật 3 | Khi làm task bằng chứng, dùng cùng kiểu trigger như `unipass_operator_statement_lock` (cấm `UPDATE`/`DELETE` khi sao kê đã `DISPUTED`, `SUPERSEDED` hoặc kỳ đã khóa) | S | Có |
| P5 | Không có test hai kết nối cho khóa sau duyệt khi duyệt và ghi dòng chạy cùng lúc (F2) | srs-08 UP-CLR-08 không nói đồng thời | Sau khi sửa F2, thêm một ca kịch bản dùng hai kết nối JDBC: A đổi kỳ sang `APPROVED` chưa commit, B chèn dòng kỳ phải chờ rồi bị từ chối | M | Có, nếu còn thời gian |

Có thể chuyển R1–R4 và P1, P3 thành dòng Question trong `SPECS.md` ở bước 1 của task sau, hoặc trả lời ngay để sửa trong UNI-64.

## 5. Cập nhật docs

Người làm: `auto-review-docs`, 31/10/2026, sau khi UniBot sửa F1–F5 theo Q13–Q17. Đối chiếu với `V20` hiện tại (bốn trigger), `PLAN.md` §3, `TEST.md` (T1–T56, U1–U9 Đạt) và báo cáo surefire (`ClearingSchemaScenarioTest` 62, `SchemaMigrationTest` 24, `IamSeedScenarioTest` 9, `ClearingEnumsTest` 9; toàn bộ 499, 0 hỏng, 0 lỗi, 0 bỏ qua). Viết tắt: `C1`, `C2`, `C3` = trang overview chương 1, 2, 3 `kien/uni-64-migration-bu-tru.md`.

| # | Loại | File đã sửa | Ghi chú |
|---|---|---|---|
| F1 | Mã (đã sửa, Q13) | `C1` §1.3; `C2` §2.1 (UP-CLR-20), §2.2.1, §2.4.3; `C3` §3.2.3 bảng trigger, §3.4 (T38–T41); `SPECS.md` §6 dòng B29 | Luật mới: sao kê, dòng kỳ không đổi `SettlementRunId`, `RunVersion`; kỳ không hạ `RunVersion` |
| F2 | Mã (đã sửa, Q17) | `C2` §2.2.2; `C3` §3.2.3, §3.4; `SPECS.md` §6 dòng B32 | Ghi rõ `for share` chỉ kiểm bằng đọc mã, chưa có ca hai kết nối (P5) |
| F3 | Mã (đã sửa, Q17) | `C2` §2.2.2; `C3` §3.2.3, §3.4 (T56); `SPECS.md` §6 dòng B32 | Kỳ không tồn tại: lỗi khóa ngoại `23503` |
| F4 | Mã (đã sửa, Q17) | `C2` §2.2.2 (bỏ chữ "nghiệp vụ" trong câu index), §2.4.2; `C3` §3.4 (T36); `SPECS.md` §6 Quy ước, Ghi chú bước 4 | Ghi chú bước 3 về "không có index" giữ làm lịch sử, ghi chú bước 4 nói đã thay |
| F5 | Mã, test (đã sửa, Q17) | `C3` §3.4 (T49–T55); `SPECS.md` §6 dòng B15 | |
| F6 | Tài liệu | `C1` §1.3 (câu "chặn cả trường hợp đó" viết lại: trigger xét từng dòng của `INSERT`/`UPDATE`/`DELETE`, nêu cả câu chuyển dòng, hạ version; không xét `TRUNCATE`, tắt trigger); `C1` §1.4.3 (ba → bốn trigger); `C3` §3.1.3 (cùng ý); `SPECS.md` §6 cột bước 4 và bảng hạng mục; `C3` thêm bảng đối chiếu chép từ §6 | `08:564` không sửa: UniBot đã viết lại dòng nhật ký §9 theo bốn trigger, đọc lại thấy khớp `V20`. Agent này không sửa `docs/database/` |
| R1 | Câu hỏi → Q13 (A) | Như F1 | |
| R2 | Câu hỏi → Q14 (B) | `C1` §1.2, §1.3; `C2` §2.1 (UP-CLR-08, UP-CLR-14), §2.2.1, §2.3.2, §2.4.3; `C3` §3.2.3, §3.4 (T42–T47); `SPECS.md` §6 dòng B30 | Khi viết lại, thấy `INSERT`/`DELETE` sao kê và dòng kỳ của kỳ chờ duyệt vẫn qua được: câu hỏi mới D1 ở §2. `C3` §3.2.3 liệt kê đúng những gì trigger không chặn |
| R3 | Câu hỏi → Q15 (A) | `C2` §2.2.1; `C3` §3.2.3 ("version cũ, xét trước"), §3.4; `SPECS.md` §6 dòng B16 | Chưa có ca test riêng cho sao kê version cũ của kỳ đã khóa sang `SUPERSEDED`; đã ghi, không đổi `TEST.md` |
| R4 | Câu hỏi → Q16 (A) | `C1` §1.2, §1.3, §1.4.3; `C2` §2.1, §2.2.1, §2.4.2, §2.4.3; `C3` §3.2.3, §3.4 (T48); `SPECS.md` §6 dòng B31 | |
| D1 | Câu hỏi mới (§2) | Không sửa mã, không sửa luật trong tài liệu | Chờ người trả lời. Tài liệu mô tả mã như hiện tại |
| P1–P5 | Đề xuất | Không đổi | Chưa có trả lời. `C3` chỉ nhắc P5 khi nói F2 chưa có ca |
| API | — | Không đổi `docs/api/` | Task không có endpoint (`SPECS.md` §2, `PLAN.md` §2.2). `git status` không có file controller, DTO hay `docs/api/` thay đổi; không chạy `scripts/unipass.sh docs` |
| Mục lục | — | Không đổi `docs/overview/00-muc-luc.md` | Trạng thái vẫn "Chưa khớp spec" ở mục lục và ba trang; UniBot đặt sau review cuối. Dòng kết luận `SPECS.md` §6 giữ nguyên |

Ghi chú: câu "trigger không xét `TRUNCATE` hay việc chủ bảng tắt trigger" là sự thật của mã (`for each row`, sự kiện `INSERT`/`UPDATE`/`DELETE`), viết vào để tài liệu không nói quá; không nêu thành câu hỏi vì không spec nào yêu cầu chặn hai việc đó.
