# Review vòng 2: UNI-64 (auto-review-round2)

Người làm: `auto-review-round2`, 31/10/2026. Đọc lại từ đầu, không dựa vào kết luận vòng 1.

Đã đọc: `SPECS.md`, `PLAN.md`, `TEST.md`, `SESSION.md`, `REVIEW.md` (cả mục 5 "Cập nhật docs"); ba trang overview `kien/uni-64-migration-bu-tru.md` và `00-muc-luc.md`; `V11__clearing.sql`, `V20__clearing_approval.sql`; 6 entity, `BaseEntity`, 6 repository, 9 enum, `StaffSeeder` (diff); `ClearingSchemaScenarioTest`, `ClearingEnumsTest`, diff của `SchemaMigrationTest`, `IamSeedScenarioTest`; `08-revenue-clearing.md` §2, §3, §4.9–§4.12, §4.14, §5, §9 (diff và bản hiện tại); `srs-08` §3.1 (diff); `srs-01` dòng 160; `01-iam-rbac.md` dòng 371, 393, 404. Không chạy lại test: báo cáo surefire có sẵn.

Viết tắt: `V20` = `server/src/main/resources/db/migration/V20__clearing_approval.sql`; `CSST` = `server/src/test/java/vn/unipass/clearing/ClearingSchemaScenarioTest.java`; `08` = `docs/database/08-revenue-clearing.md`; `C1`, `C2`, `C3` = `docs/overview/chuong-{1-co-so,2-phan-tich-thiet-ke,3-cai-dat-kiem-thu}/kien/uni-64-migration-bu-tru.md`.

## Tổng điểm: 2/3

Điểm chỉ để tham khảo. Thứ chặn `approve 4` là câu hỏi CRITICAL mới ở cuối file (N1) và lỗi Major N1 đi kèm.

| # | Tiêu chí | Kết quả | Căn cứ |
|---|---|---|---|
| 1 | Mọi Blocker, Major của `REVIEW.md` đã sửa trong mã/tài liệu hoặc có câu trả lời của người | Đạt | F1 (Major) sửa theo Q13 ở `V20:138-140`, `V20:208-211`, `V20:293-296`, test T38–T41 (`CSST:716-770`); R1–R4, D1 có trả lời Q13–Q16, Q18 (`SPECS.md:105-110`) và có mã: Q14 `V20:142-146`, `V20:249-251`, `V20:314-316`; Q15 thứ tự `V20:216` trước `V20:228`; Q16 `V20:329-342`; Q18 `V20:198-200`, `V20:244-246`, `V20:283-285`, `V20:310-313`; F2–F5 (Minor) sửa theo Q17: `V20:191`, `V20:214`, `V20:276`, `V20:299` (`for share`), `V20:192-194`, `V20:277-279` (`23503`), `V20:71-72` (index), T49–T55; F6 sửa ở `C1:35`, `C3:18` |
| 2 | Mọi câu hành vi trong `SPECS.md` có mã và có dòng `TEST.md` đạt | Chưa đạt | B32 phần F2 (`select … for share`, `V20:191`, `V20:214`, `V20:276`, `V20:299`) không có ca test nào, chính `SPECS.md:139` và `C3:96` ghi "chưa có ca hai kết nối". Thêm hai chỗ nhỏ không có ca: B11 `UX (PolicyCode, StepNo, RequiredRoleCode)` và `CK_tblApprovalPolicy_AppliesWhen` (`V20:65`, `V20:67`); B13 `on delete restrict` (`V20:103`). Mọi câu còn lại B1–B33 có mã và ca đạt (bảng đối chiếu bên dưới) |
| 3 | `docs/overview/`, `SPECS.md` §6 và `docs/api/` khớp mã hiện tại | Đạt | Bảng trigger `C3:36-39` khớp từng nhánh `V20:131-342`; `SPECS.md:127-150` khớp mã và surefire (67 + 24 + 9 + 9 = 109; toàn bộ 504, 0 hỏng, 0 lỗi, 0 bỏ qua); `docs/api/` không áp dụng: không endpoint, `git status` không có controller, DTO hay `docs/api/`. Có ba chỗ nói thiếu, nói lệch nhỏ (N5), không mô tả sai luật |

## Kiểm lại kết quả test

Báo cáo `server/target/surefire-reports/*.txt` lúc 18:30–18:34 ngày 31/10/2026, sau lần sửa cuối của `V20` (18:27:37) và `CSST` (18:27:50). `target/classes/db/migration/V20__clearing_approval.sql` giống hệt file nguồn. `ClearingSchemaScenarioTest` 67, `SchemaMigrationTest` 24, `IamSeedScenarioTest` 9, `ClearingEnumsTest` 9; cộng mọi báo cáo: 504 chạy, 0 hỏng, 0 lỗi, 0 bỏ qua. Khớp `TEST.md:114-115`.

Số mong đợi: chỉ đổi những số đã duyệt ở Q10 (`SchemaMigrationTest.java` "19" → "20"; `IamSeedScenarioTest.java` 11 → 12 vai trò, 16 → 17 nhân viên, 7 → 8 `GLOBAL`), có ghi nguồn ngay dòng. T15 đổi fixture, T18 đổi đầu vào, đều có ghi (`TEST.md:27`, `TEST.md:30`). Không số khóa nào bị đổi; `AMOUNT = 216_585` chỉ là số mẫu có ghi nguồn (`CSST:53-54`).

## Trigger: đúng Q2, Q2b, Q2c, Q3, Q12–Q18, không thừa

| Câu trả lời | Mã | Ca |
|---|---|---|
| Q2 (kỳ khóa chỉ đổi `Status`, `Notes`, audit; `Status` chỉ đi tiếp) | `V20:136`, `V20:158-164` | T20–T22, T49, T51, T52, T55 |
| Q2b (cấm xóa kỳ, sao kê của kỳ khóa) | `V20:155-157`, `V20:229-231` | T23, T27, T50 |
| Q2c (sao kê kỳ khóa: bốn bước tiến) | `V20:232-239` | T25, T26, T53, T54 |
| Q2 "cấm xóa dòng kỳ" | `V20:305-308` | T28 |
| Q3a, Q3b, Q3c (version cũ) | `V20:216-226`, `V20:301-304`, `V20:201-204`, `V20:286-289` | T29–T32 |
| Q12 (không chèn vào kỳ khóa) | `V20:195-197`, `V20:280-282` | T37 |
| Q13 (không đổi kỳ, version; kỳ không hạ version) | `V20:138-140`, `V20:208-211`, `V20:293-296` | T38–T41 |
| Q14 (số khóa khi ghi; kỳ chờ duyệt chỉ đổi `Status`, `Notes`, audit) | `V20:142-146`, `V20:184`, `V20:249-251`, `V20:314-316` | T33, T42–T47 |
| Q15 (version cũ xét trước) | `V20:216` trước `V20:228` | T61 |
| Q16 (lượt duyệt chỉ thêm) | `V20:329-342` | T48 |
| Q17 (`for share`, `23503`, index) | `V20:191`, `V20:214`, `V20:276`, `V20:299`; `V20:192-194`, `V20:277-279`; `V20:71-72` | T56, T36 (F2 không có ca) |
| Q18 (chờ duyệt: không chèn, không xóa; dòng kỳ không xóa) | `V20:198-200`, `V20:244-246`, `V20:283-285`, `V20:310-313` | T57–T60 |

Không có nhánh nào ngoài các câu trả lời. Hai chỗ mã chọn cách hiểu, đã ghi trong spec nên không thành lỗi:
- Kỳ chờ duyệt khóa mọi cột trừ `Status`, `Notes`, audit (`V20:142-146`). Đáp án Q14 (B) viết "cột số khóa"; `SPECS.md:33` (B30) và `PLAN.md:68` dùng tập cột của Q2. Hệ quả: task duyệt muốn vừa chuyển `REJECTED` vừa ghi `InputDataHash` mới (08 §4.12 luật 7, Q101) phải tách hai lệnh `UPDATE`.
- Kỳ `VOID`, `REJECTED` không bị chặn chèn, xóa sao kê (`V20:195-200`, `V20:243-247`), vì không câu trả lời nào nói tới.

V11 không có `on delete cascade` (`V11__clearing.sql:42`, `:118`, `:119`, `:147`), nên xóa kỳ còn dòng con luôn hỏng ở khóa ngoại. Không có đường xóa dây chuyền nào lách được trigger.

## Phát hiện mới (vòng 1 bỏ sót)

| # | Mức | Trạng thái | Loại sửa | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| N1 | Major | Xác nhận | Mã | `V20:314-316` (chỉ kiểm "gán một lần khi đang trống"); `V11__clearing.sql:119` (khóa ngoại `OperatorStatementId` chỉ trỏ id); `CSST:817-832` (T45 chỉ thử gán lần hai) | srs-08 UP-CLR-08, UP-CLR-20; 08 §4.9 "Gán sau khi gom statement" (`08:326`); 08 §5 "Gom dòng" (`08:486`); Q13, Q14, Q18 | Gán `OperatorStatementId` không kiểm sao kê có cùng `SettlementRunId`, `RunVersion`, `OrganizationId` với dòng kỳ. (a) Kỳ Y `APPROVED` có sao kê S của Transerco; kỳ X `CALCULATED` v1 có dòng kỳ L (Transerco, 216.585, `OperatorStatementId` trống). `update tblSettlementLine set OperatorStatementId = S where SettlementLineId = L`: trigger đọc kỳ X (mở, đúng version), cột khác không đổi, ô đang trống, nên cho qua; trigger của S không chạy vì S không đổi. Sao kê đã duyệt S có thêm một dòng 216.585 không thuộc kỳ của nó, tổng dòng của S lệch `GrossRevenueVnd`. Cùng lỗ với F1, nhưng đi qua cột `OperatorStatementId`. (b) Dòng v2 gán vào sao kê v1 `SUPERSEDED` (trái UP-CLR-20). (c) Dòng Transerco gán vào sao kê Metro cùng kỳ, kể cả khi kỳ đang chờ duyệt (trái ý Q18: cấp 2 thấy đúng bộ dòng cấp 1 đã thấy) | Chờ câu hỏi N1. Nếu chọn (A): trong nhánh `UPDATE` của `unipass_settlement_line_lock`, khi `OperatorStatementId` vừa được gán, đọc sao kê (`for share`) và từ chối nếu `SettlementRunId`, `RunVersion`, `OrganizationId` khác của dòng. Thêm ca cho (a), (b), (c) vào `TEST.md` và `CSST`. Sau đó sửa `C1:35` (câu "trigger … từ chối các câu đó" hiện nói quá) và `C3:38` |
| N2 | Minor | Xác nhận | Mã | `server/src/main/java/vn/unipass/entity/SettlementLine.java:17-18`; `OperatorStatement.java:12-13`; `SettlementRun.java:17-18` | B30, B33 (`SPECS.md:33`, `SPECS.md:36`); `unipass-backend` "One comment per function" | Javadoc còn ghi luật trước Q14, Q18: `SettlementLine` "Append-only once its version is superseded or its run approved" trong khi `V20:310-316` cấm sửa, xóa dòng ở mọi trạng thái; `OperatorStatement` "An earlier version or an approved run keeps its figures" trong khi `V20:249-251` khóa số ở mọi trạng thái; `SettlementRun` "Once APPROVED, a trigger keeps its figures" bỏ sót khóa khi chờ duyệt (`V20:142-146`). Người viết task tính kỳ đọc Javadoc sẽ viết `delete` dòng kỳ ở `DRAFT` rồi gặp lỗi `P0001` | Sửa ba câu Javadoc cho khớp B30, B33 (file đã có trong `PLAN.md`) |
| N3 | Minor | Xác nhận | Tài liệu | `08:484`; `08:127`; `08:419-426` | Q18 (C), B33; Q14 (B), B30; Q16, B31 | `08` §5 vẫn ghi `tblSettlementRun → tblSettlementLine` "RESTRICT sau CALCULATED", nghĩa là trước `CALCULATED` xóa được; mã cấm xóa dòng kỳ ở mọi trạng thái (`V20:310-313`) và khóa ngoại V11 luôn `NO ACTION`. §3 "Bất biến" chỉ nói khóa từ `APPROVED`; §4.12 "Ràng buộc ứng dụng / trigger" không có luật chỉ thêm. Ba luật mới chỉ nằm ở dòng nhật ký §9 (`08:564`). Không thuộc tiêu chí 3, nhưng người đọc §5 hay §4.12 sẽ hiểu sai | Sửa `08:484` thành "RESTRICT (dòng kỳ không xóa, Q18)"; thêm một câu vào §3 và một luật vào §4.12 trỏ về §9 |
| N4 | Minor | Xác nhận | Mã (test) | `TEST.md` không có dòng; `V20:65`, `V20:67`, `V20:103`; `V20:191`, `V20:214`, `V20:276`, `V20:299` | B11, B13, B32 (`SPECS.md:25`, `:27`, `:35`); checklist A ("Sentence with no test row: Minor") | Ba ràng buộc không có ca: hai dòng cấu hình trùng (`PolicyCode`, `StepNo`, `RequiredRoleCode`) phải ra `23505`; `AppliesWhen = 'NEVER'` phải ra `23514`; xóa sao kê còn bằng chứng phải ra `23503`. `for share` (F2) chưa có ca hai kết nối (REVIEW P5) | Thêm ba ca SQL vào `TEST.md` và `CSST`. Ca F2 làm được không cần `sleep`: kết nối A đổi kỳ sang `APPROVED`, chưa commit; kết nối B `set lock_timeout = '500ms'` rồi chèn dòng kỳ, phải nhận `55P03` |
| N5 | Nit | Xác nhận | Tài liệu | `C3:43`; `C2:109`; `C2:16` | B28, B33; B27 | `C3:43` liệt kê kỳ `DRAFT`, `CALCULATED`, `REJECTED` là chỗ trigger không chặn chèn, xóa sao kê, nhưng bỏ sót `VOID` (`V20:195-200` cũng cho qua). `C2:109` nói mọi thay đổi trong bảng đã ghi ở 08 §9, nhưng dòng sơ đồ Q12b không có ở `08:562-564`. `C2:16` "số của kỳ khóa từ `PENDING_APPROVAL`": thật ra chỉ khóa trong lúc chờ duyệt, `REJECTED` mở lại (`V20:142`) | Thêm `VOID` vào `C3:43`; đổi `C2:109` thành "ghi ở 08 §2, §4 và §9"; đổi `C2:16` thành "trong lúc chờ duyệt" |

Không có Blocker. N1 cần câu trả lời trước khi sửa, vì spec im lặng về sao kê nào được gán (luật CRITICAL: khóa số sau duyệt, version cũ).

## Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P6 | Dòng kỳ và lượt duyệt không bao giờ xóa được (Q16, Q18), nên seeder demo bù trừ (Q89–Q91 của UNI-55) và test kịch bản của task sau không dọn được dữ liệu đã commit bằng `DELETE` | `SPECS.md:69` (seeder demo là task khác); `08` §4.9, §4.12 | Ghi vào `DELIVERY.md` mục "Thay đổi thiết kế cần báo team": test ghi bù trừ chạy trong giao dịch rồi rollback như `CSST:1088-1098`; làm lại dữ liệu demo bằng DB mới | S | Có |

P1, P3, P4, P5 của vòng 1 vẫn chưa có trả lời; P5 nằm trong N4.

## Ghi chú cho UniBot khi đóng bước 4

- Dòng kết luận `SPECS.md:123` vẫn là `CHƯA CHẠY TEST` (bước 3); trạng thái `C1:1`, `C2:1`, `C3:1` và dòng UNI-64 trong `docs/overview/00-muc-luc.md` vẫn "Chưa khớp spec". Theo `REVIEW.md:101`, UniBot đặt sau review cuối. Còn N1 (Major, CRITICAL chưa trả lời) thì chưa được ghi `KHỚP SPEC`.
- Danh sách file thay đổi (`git status`) đúng bằng danh sách của `PLAN.md` §2 và §4; không có file thừa.

## Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| N1 | CRITICAL | Gán dòng kỳ vào sao kê (`tblSettlementLine.OperatorStatementId`). Trigger chỉ kiểm "gán một lần, khi đang trống", không kiểm sao kê có cùng kỳ, cùng version, cùng tổ chức với dòng. Vì vậy một dòng của kỳ đang mở gán được vào sao kê đã duyệt của kỳ khác, vào sao kê `SUPERSEDED` của version cũ, hay vào sao kê của tổ chức khác (kể cả khi kỳ đang chờ duyệt) | 08 §4.9 "Gán sau khi gom statement" (`08:326`), §5 "Gom dòng" (`08:486`); srs-08 UP-CLR-08, UP-CLR-20; Q13, Q14 (B) "chỉ được gán `OperatorStatementId` một lần khi đang trống", Q18. Không câu nào nói được gán vào sao kê nào | `V20:314-316`; `V11__clearing.sql:119`; T45 `CSST:817-832` | Trigger có phải kiểm sao kê được gán có cùng `SettlementRunId`, `RunVersion`, `OrganizationId` với dòng kỳ không? | Các phương án: (A) trigger dòng kỳ đọc sao kê và từ chối khi một trong ba cột khác (thêm ca test cho ba tình huống); (B) khóa ngoại ghép `(OperatorStatementId, SettlementRunId, RunVersion, OrganizationId)` sang một unique mới của `tblOperatorStatement` (thêm ràng buộc, ghi 08 §9); (C) để service tính kỳ giữ, ghi rõ vào 08 §4.9 rằng DB không kiểm |
