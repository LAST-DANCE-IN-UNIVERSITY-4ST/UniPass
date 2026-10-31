# Session

- Jira: UNI-64
- Title: Migration và entity bù trừ
- Session: 2026-10-31T00:00:00+07:00
- Status: done
- Updated: 2026-10-31

## Task

Kiên (kienpt) gọi UniBot ngày 31/10/2026.

Phạm vi (nguyên văn task):

- Migration mới theo srs-08 §3.1: `RunVersion` và các cột xác nhận, các CHECK trạng thái (`CONFIRMED`, `DISPUTED`, `SUPERSEDED`, `LEVEL_1_APPROVED`).
- Unique kỳ `REGULAR`, CK lý do khi từ chối.
- Trigger khóa số sau duyệt và khóa version cũ.
- Bảng `tblApprovalPolicy` (cột `AppliesWhen`, seed 3 dòng), bảng `tblStatementEvidence`, cột `tblSettlementApproval.ApprovalPolicyId`.
- Vai trò `FINANCE_APPROVER` và quyền của nó. Tài khoản `STC-003` thêm vào `StaffSeeder`.
- Entity, repository, enum cho 6 bảng của Kiên.
- Yêu cầu: UP-CLR-01, 08, 17, 20, 28 (phần seed), UP-IAM-15.
- Docs/specs dựa vào `docs/` và task UNI-55.

Xong khi:

- Flyway chạy được trên DB trống.
- Trigger chặn sửa kỳ `APPROVED` và chặn sửa version cũ.
- Seed có 3 dòng cấu hình, 12 vai trò, 17 nhân viên.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-31 | 1 | opened | UniBot, `"mode": "auto"`. Gate trước đó rỗng (`{}`). Nhánh hiện tại `feat/UNI-55` (đã merge vào develop) |
| 2026-10-31 | 1 | awaiting-1 | `SPECS.md` viết xong, 11 câu hỏi Q1–Q11. Chờ trả lời và `approve 1` |
| 2026-10-31 | 1 | answers added | Người dùng trả lời Q1–Q9. Chép vào ô Answer, sửa B15, B16, thêm B18a, B22–B27. Thêm Q2b (xóa kỳ và sao kê), Q2c (bước `Status` của sao kê sau duyệt), Q9f (`String` hay enum) vì câu trả lời không nói. Q10 có câu hỏi nhưng chưa có trả lời; Q11 không có trong bản dán. Vẫn chờ |
| 2026-10-31 | 1 | Q9 changed | "với Q9 sửa lại cho tôi viết theo cấu trúc backend hiện tại". Bỏ gói con `clearing`: lớp mới vào thẳng `entity/`, `repository/`, `enums/`. Q9f ghi `String` theo cùng câu (như `Role.roleCode`, `Organization.organizationType`). B18a sửa. Còn trống: Q2b, Q2c, Q10, Q11. Vẫn chờ |
| 2026-10-31 | 1 | answered | "Q2b-c : Duyệt", "Q10 duyệt", "Q11: đã tạo nhánh feat/UNI-64" (nhánh đã kiểm). "Q9 dùng skill unipass-backend, unipass-clean-code, unipass-springboot": rule `unipass-spring-boot` đòi gói con `clearing` khi thư mục quá năm lớp, lệch với "cấu trúc backend hiện tại" (phẳng). Thêm Q9g. Chưa nhận `approve 1` |
| 2026-10-31 | 1 | answered | "Q9g chọn A dto có gói con code theo cấu trúc server hiện tại". Mọi ô Answer đã có. Chờ `approve 1` |
| 2026-10-31 | 1 | approved | `approve 1`. Mọi ô Answer đã có. SPECS `APPROVED` |
| 2026-10-31 | 2 | auto-advance: covered by approve 1 | Gate `step 2, approvedThrough 1`. Viết `PLAN.md`, `TEST.md` |
| 2026-10-31 | 2 | plan done | `PLAN.md` (1 migration, 21 file Java, 3 trigger), `TEST.md` (T1–T36, U1–U9). Không có câu hỏi mới |
| 2026-10-31 | 3 | auto-advance: covered by approve 1 | Gate `step 3, approvedThrough 2`. Code theo `PLAN.md` |
| 2026-10-31 | 3 | implemented | V20, `StaffSeeder`, 6 entity, 6 repository, 9 enum. Chưa chạy Maven (bước 3). Review tĩnh: `CHƯA CHẠY TEST`, SPECS §6 |
| 2026-10-31 | 3 | stop: critical question | Q12: kỳ đã duyệt vẫn chèn được sao kê, dòng kỳ mới cùng version (tiền sau duyệt). `awaitingApproval: true` |
| 2026-10-31 | 3 | answered | "Q12: chon A". Thêm B28, T37. `awaitingApproval: false` để sửa hai hàm trigger trong V20 (file đã có trong `PLAN.md`) |
| 2026-10-31 | 3 | fixed | V20: `unipass_operator_statement_lock`, `unipass_settlement_line_lock` chặn `INSERT` vào kỳ đã khóa (Q12) |
| 2026-10-31 | 4 | auto-advance: covered by approve 1 | Gate `step 4, approvedThrough 3`. Viết test theo `TEST.md`, chạy |
| 2026-10-31 | 4 | scope note | Q12b: người dùng chỉ ra 08 §2 (sơ đồ mermaid) thiếu `tblStatementEvidence`, sót từ UNI-55. "Chọn đề xuất A": thêm vào B27 và `PLAN.md` §4, sửa cùng tài liệu bước 4. Không đổi code, test |
| 2026-10-31 | 4 | tests | Lần 1 hỏng 2 ca do test viết sai (T9 đọc sau lỗi; T18 đầu vào `.docx` vượt `varchar(50)`), sửa test. Lần 2: ba lớp kịch bản 75/75, `ClearingEnumsTest` 9/9, toàn bộ `server/` 479/479. Môi trường: `.env` có BOM, Git Bash đổi `API_BASE_PATH`, `.env` bật `SEED_WALLET_DEMO`; chạy bằng lệnh tương đương `unipass test`, không sửa `.env` (TEST.md "Unit-test run") |
| 2026-10-31 | 4 | docs | 08 (§2 sơ đồ, §4.10, §4.11, §4.12, §4.14, §9 ba dòng), srs-08 §3.1, ba trang overview `uni-64-migration-bu-tru.md`, `00-muc-luc.md`. Không có endpoint nên không xuất `docs/api/`. `docs/report/` không phải sửa |
| 2026-10-31 | 4 | review chain | Gọi `auto-review` |
| 2026-10-31 | 4 | REVIEW.md | `KHÔNG KHỚP`: F1 Major (lách khóa bằng `UPDATE`), R1–R4 CRITICAL, F2–F6 Minor. Thêm Q13–Q17. `awaitingApproval: true`, chờ trả lời trước khi sửa |
| 2026-10-31 | 4 | answered | "Duyệt đề xuất": Q13 A, Q14 B, Q15 A, Q16 A, Q17 đồng ý. Thêm B29–B32. `awaitingApproval: false`, sửa V20 và test (file đã có trong `PLAN.md`) |
| 2026-10-31 | 4 | fixed | V20: bốn trigger (thêm `TRG_tblSettlementApproval_AppendOnly`), `for share`, kỳ không có thì để khóa ngoại báo lỗi, 2 index. Test T38–T56, T15 sửa fixture, T34 thời điểm cố định. 104/104 rồi toàn bộ 499/499 đạt (vòng sửa 1/3). `PLAN.md` §2.1, §3, `TEST.md`, 08 §9 cập nhật |
| 2026-10-31 | 4 | review chain | Gọi `auto-review-docs` |
| 2026-10-31 | 4 | docs updated | `auto-review-docs`: ba trang overview, SPECS §6 cột bước 4, `REVIEW.md` §5. `docs/api/` không đổi. Câu CRITICAL mới D1 → Q18 (chèn, xóa sao kê, dòng kỳ khi kỳ đang chờ duyệt). `awaitingApproval: true` |
| 2026-10-31 | 4 | answered | "Duyệt Q18: C". Thêm B33. `awaitingApproval: false`, sửa V20 (vòng sửa 2/3), thêm test Q18 và Q15 |
| 2026-10-31 | 4 | fixed | V20: trigger sao kê, dòng kỳ chặn chèn, xóa khi kỳ chờ duyệt; dòng kỳ không xóa. T57–T61. 109/109, toàn bộ 504/504. `PLAN.md` §3, `TEST.md`, SPECS §6, 08 §9, overview chương 2, 3 cập nhật |
| 2026-10-31 | 4 | review chain | Gọi `auto-review-round2` |
| 2026-10-31 | 4 | REVIEW-2.md | Điểm 2/3 (tiêu chí 2 chưa đạt: `for share`, B11, B13 chưa có ca). N1 CRITICAL/Major → Q19; N2–N5 Minor → Q20. `awaitingApproval: true` |
| 2026-10-31 | 4 | answered | "Q19: A, Q20: đồng ý". Thêm B34. `awaitingApproval: false`, vòng sửa 3/3 |
| 2026-10-31 | 4 | fixed | V20: hàm `unipass_settlement_line_check_statement` (Q19). Javadoc ba entity (N2). 08 §3, §4.12 luật 8, §5, §9 (N3). Overview N5. Test T62–T68 (gồm ca hai kết nối `for share`). 116/116, toàn bộ 511/511 |
| 2026-10-31 | 4 | awaiting-4 | `unipass-review` cuối: `KHỚP SPEC` (SPECS §6). Mọi câu Q1–Q20 có trả lời, không còn Blocker, Major mở. REVIEW-2 điểm 2/3 (tiêu chí 2 hụt vì thiếu ca, đã bổ sung T65–T68 sau khi chấm). Trạng thái dán: Sẵn sàng dán. Chờ `approve 4` |
| 2026-10-31 | 4 | approved | `approve 4` |
| 2026-10-31 | 5 | deliver | Gate `step 5, approvedThrough 4`. Viết `DELIVERY.md`, `git add` file của task và cả `.vibe/UNI-64/`. Chờ người dùng commit rồi `approve 5` |
| 2026-10-31 | 5 | done | Người dùng commit `b8099a6` trên `feat/UNI-64`, gửi `approve 5`. Gate xóa |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Thay đổi so với V11 | `docs/specs/kien/srs-08-bu-tru.md` §3.1, §3.3, UP-CLR-01, 08, 17, 20, 28 | Bảng thay đổi ở §3.1 là danh sách việc của migration |
| Cột, khóa, CHECK từng bảng | `docs/database/08-revenue-clearing.md` §3, §4.8–§4.12, §4.14, §5, §9 | Đủ cột. Bất biến sau `APPROVED` ở §3. Chưa nói trigger khóa những cột nào |
| Quy ước cột audit | `docs/database/README.md` dòng 86–87 (AC-FULL, AC-MIN) | `tblApprovalPolicy` là AC-FULL, `tblStatementEvidence` là AC-MIN, nhưng §4.11 và §4.14 không liệt kê cột audit |
| Câu trả lời đã chốt | `.vibe/UNI-55/SPECS.md` Q84–Q101 | Dùng làm nguồn; Q101 (chỗ ghi lý do) để task duyệt chốt |
| Vai trò, quyền | `docs/database/01-iam-rbac.md` §7 dòng 371, 393, 404; `docs/specs/kien/srs-01-dang-nhap.md` UP-IAM-15, §3.3 dòng 160 | `FINANCE_APPROVER`: `SETTLEMENT:READ`, `SETTLEMENT:APPROVE`; `STC-003`, email `stc.finance-approver@…`, chức danh "Người duyệt trợ giá" |
| Migration hiện có | `server/src/main/resources/db/migration/V11__clearing.sql`, `V17__iam_seed.sql` | V19 là bản cuối. `StatementNo varchar(30)`, `OrganizationCode varchar(30)` (V03) |
| Số migration trên nhánh khác | `git ls-tree` mọi nhánh `origin/*` sau `git fetch` | Không nhánh nào có V20 trở lên |
| Test đang khóa số cũ | `SchemaMigrationTest` (version "19"), `IamSeedScenarioTest` T6, T9, T10, T12 (11 vai trò, 16 nhân viên) | Sẽ hỏng khi thêm V20, vai trò 12, nhân viên 17 |
| Tiền lệ test trigger | `LedgerAppendOnlyScenarioTest` (UNI-26 T8b), `SchemaMigrationTest` | Test trigger bằng JDBC trên DB thật |
| Mẫu entity | `entity/BaseEntity.java`, `entity/FareMedium.java`, `database/StaffSeeder.java` | Khóa ngoại map bằng cột id (`UUID transitAccountId`), không `@ManyToOne`; `entity/` và `enums/` đang phẳng |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện hay công cụ | | | | Flyway, JPA, Lombok đã có |
