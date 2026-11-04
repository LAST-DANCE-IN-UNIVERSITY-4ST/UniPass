# REVIEW UNI-73 (vòng 1, auto-review)

## 1. Kết luận

`KHÔNG KHỚP`

Lý do: cột Kết quả của 34 ca T1–T34 trong `.vibe/UNI-73/TEST.md:11-44` đều ghi "Chưa chạy" (máy không có Postgres). Theo `unipass-review` mục 6, ở bước 4 một ô Result chưa có kết quả thì không được `KHỚP SPEC`. Ngoài ra còn 5 câu hỏi CRITICAL chưa có câu trả lời (mục 2) và 3 phát hiện Major (mục 3).

Không có Blocker nào được xác nhận. Mã tiền không đổi, không có công thức chia hay làm tròn mới, các số khóa (8.595; 18.625; 4.000; 216.585 + 83.415) không bị đụng tới.

Đã đọc: SPECS, PLAN, TEST, quy trình QT, srs-08, 08 §4.10/4.14/9, 3 trang overview, V20, V26, các file Java trong danh sách, test dưới `server/src/test`, báo cáo surefire dưới `server/target/surefire-reports/`.

Test đã ghi nhận: bốn lớp unit thuần đạt 22 + 17 + 5 + 7 = 51 ca, 0 lỗi (`server/target/surefire-reports/*.txt`, khớp `TEST.md:70-73`). Các ca Spring và CSDL **chưa chạy**, báo cáo này không coi là đạt.

| Hạng mục | Kết quả | Căn cứ |
|---|---|---|
| Quy ước code | Đạt, có lưu ý nhỏ | Một bình luận mỗi hàm, `AppException`, `ApiResponse`; hai biến `.env` không có mặc định (`server/src/main/resources/application.properties:91-92`); luật hạn nằm ở `service.calculator` nhưng service không gọi `isOverdue` (F9) |
| Logic khớp spec | Khớp phần lớn, lệch ở F1 và F2 | mục 3 |
| Ca trong TEST.md | Chưa chạy (34/34) | `TEST.md:11-44` |
| Unit test | Đạt 51/51 | surefire |

## 2. Câu hỏi cho người

| # | Mức | Nghiệp vụ / mã cần xác nhận | Căn cứ spec | Căn cứ mã | Cần quyết định | Đề xuất (nếu có) |
|---|---|---|---|---|---|---|
| R1 | CRITICAL | Mốc tính hạn 5 ngày tự xác nhận và biên "quá 5 ngày" | `SPECS.md:91` (Q2 chọn A: `CreatedAt` của sao kê + 5 ngày, người dùng trả lời "Đồng ý"); `SPECS.md:27` (B4 "quá 5 ngày"); `PLAN.md:9` giải thích đổi sang `CalculatedAt` | `StatementDeadlineCalculator.java:21,37`; `OperatorStatementServiceImpl.java:261`; `OperatorStatementRepository.java:22` (`calculatedAt <= now - days`) | (a) Người dùng đã đồng ý mốc `CreatedAt`, mã dùng `CalculatedAt` của kỳ. Hai mốc chỉ lệch vài giây hoặc phút trong một lần tính, nhưng đây là lệch so với câu trả lời đã chốt. Có chấp nhận không? (b) Đúng 5×24 giờ kể từ mốc thì đã tự xác nhận (>=) hay phải qua hẳn (>)? | Giữ `CalculatedAt` và ghi rõ vào `SPECS.md` Q2 là "đổi theo PLAN, người phụ trách duyệt". Biên: giữ >= như `TEST.md:50` (U1), nhưng cần người xác nhận |
| R2 | CRITICAL | Ai được xem và tải tệp của người duyệt đính kèm khi từ chối kỳ | `SPECS.md:35-45` (B14–B16), QT §8.1: không nói nhà vận hành có thấy lý do và tệp khi kỳ bị từ chối | `SettlementRunController.java:263` (tải: `SETTLEMENT:RUN` hoặc `SETTLEMENT:APPROVE`); `SettlementRunServiceImpl.java:777-779`; `listApprovals` (`SettlementRunController.java:207`) cũng chỉ hai quyền đó | Kế toán nhà vận hành (không có `SETTLEMENT:RUN`, `SETTLEMENT:APPROVE`) hiện không thấy tệp và lịch sử duyệt. Đúng ý, hay nhà vận hành của kỳ phải được xem lý do và tệp của lượt từ chối? | Chưa có đề xuất, spec im lặng |
| R3 | CRITICAL | Tệp "chờ quyết định" của người duyệt gắn vào lượt nào | `PLAN.md:10`; QT §7 bước 6, 7 (từ chối bắt buộc, duyệt tùy chọn) | `SettlementRunServiceImpl.java:533` (`approveRun` gắn mọi tệp chờ của người đó); `:709-721` (`uploadDecisionEvidence` không kiểm vai trò/chính sách của người tải) | (a) Người duyệt tải tệp để từ chối rồi đổi ý và duyệt: tệp bị gắn vào lượt duyệt, không báo. Chấp nhận không? (b) Người có `SETTLEMENT:APPROVE` nhưng sai cấp/loại tổ chức (ví dụ Sở Tài chính ở cấp 1) có được tải tệp không? | (a) Chấp nhận và ghi vào spec. (b) Kiểm khớp chính sách như `approveRun` |
| R4 | CRITICAL | Nhà vận hành bấm xác nhận hoặc từ chối đúng lúc hệ thống tự xác nhận (hạn, đồng thời) | QT §7 bước 3, §13.2: không nói bên nào thắng | `OperatorStatementServiceImpl.java:274` (không khóa dòng, dựa vào `@Version` của `BaseEntity.java:35`) | Bên nào thắng, và người dùng nhận thông báo gì khi thua? Hiện kết quả phụ thuộc thứ tự ghi; bên thua gặp `ObjectOptimisticLockingFailureException` (F2) | Hành động của người thắng nếu đến trước, bên thua nhận 409 |
| R5 | CRITICAL | Tệp chờ quyết định mà người duyệt không bao giờ gửi quyết định (và khi kỳ bị tự từ chối do hash lệch) | `SPECS.md:143` (lưu ý 3: "chấp nhận ở P0"); QT §3 nguyên tắc 8: không xóa tệp | Không có job dọn; tệp ở lại với `SettlementApprovalId` NULL | Giữ vĩnh viễn, hay đặt thời hạn dọn? | Giữ ở P0, ghi vào `DELIVERY.md` |

## 3. Phát hiện

| # | Mức | Trạng thái | Loại | Vị trí | Spec | Tình huống | Cách sửa |
|---|---|---|---|---|---|---|---|
| F1 | Major | Xác nhận | Mã | `frontend/src/features/auth/lib/demoStaffEmails.ts:9-10` | B1, Q1 (đổi cả tài khoản mẫu); `PLAN.md:32` | Sau V26 và `StaffSeeder.java:50-51`, tài khoản `sxd.org-admin`, `sxd.regulator-approver` không còn. Ô demo trên `/login` vẫn hiện hai email này, người đăng nhập thử bằng mật khẩu seed sẽ bị từ chối. File không nằm trong `PLAN.md` §2, và danh sách ghi "16 tài khoản" trong khi seeder có 17 (thiếu `stc.finance-approver`, không thuộc UNI-73) | Đổi thành `sgtvt.org-admin`, `sgtvt.regulator-approver`. File này thuộc login của Kiên, cần thêm vào `PLAN.md` (hoặc báo người chủ frontend) |
| F2 | Major | Nghi ngờ | Mã | `OperatorStatementServiceImpl.java:274`; `GlobalExceptionHandler.java:26` | PLAN §1 hàng `autoConfirmOverdueStatements`: "không ném lỗi từng dòng, ghi log" | `saveAllAndFlush` gom cả lô trong một giao dịch. Với hai sao kê quá hạn A, B: nhà vận hành từ chối A giữa lúc job đọc và ghi, `RowVersion` của A tăng, cả lô rollback, B không được tự xác nhận ở lượt quét này (tự phục hồi ở lượt sau). Bên thua (nhà vận hành) có thể nhận 500 nếu `GlobalExceptionHandler` chỉ có nhánh `Exception.class` cho lỗi khóa lạc quan. Xác nhận bằng cách chạy test đồng thời hoặc đọc thân hàm xử lý ở dòng 26 | Xử lý từng dòng (`REQUIRES_NEW` hoặc gọi `save` từng dòng, bắt `ObjectOptimisticLockingFailureException`); map lỗi khóa lạc quan sang 409 |
| F3 | Major | Xác nhận | Tài liệu | `.vibe/UNI-73/TEST.md:11-44`, `SPECS.md:115` | `unipass-review` §6 | 34 ca chưa có Result, SPECS §6 vẫn ghi `CHƯA CHẠY TEST`. Cần chạy bằng Postgres rồi điền Result thật. Không được đổi giá trị mong đợi để cho đạt | Chạy `scripts/unipass.sh test` (hoặc quy trình `running-server-tests`), ghi lại từng ca |
| F4 | Minor | Xác nhận | Mã | `EvidenceFileStore.java:58` so với `EvidenceValidator.java:43` và `V21__clearing_process_sync.sql:110-113` | B11 | Validator so sánh sau `toLowerCase()`, nhưng `ContentType` lưu nguyên chuỗi gửi lên. Tệp `a.png` với `Content-Type: Image/PNG` qua kiểm tra, rồi vi phạm CHECK phân biệt hoa thường: 500 thay vì 400 | Chuẩn hóa về chữ thường trước khi lưu |
| F5 | Minor | Xác nhận | Mã | `OperatorStatementServiceImpl.java:73-74`; `SettlementRunServiceImpl.java:341-344` | B10 | `confirmDeadlineAt` trả về cả với sao kê đã `CONFIRMED`, `DISPUTED`, `AUTO_CONFIRMED`, `FINAL`. Màn hình đếm ngược sẽ hiện thời hạn cho sao kê đã trả lời | Chỉ trả hạn khi `Status = DRAFT`, hoặc ghi rõ trong tài liệu bàn giao màn hình |
| F6 | Minor | Xác nhận | Mã | `SettlementTaskServiceImpl.java:107-131`, `:157-171` | B19 | Vòng lặp gọi repository cho mỗi kỳ (`existsBy...`, `findBy...StatementNo`): N+1. `makerTasks` đọc mọi kỳ rồi lọc `calculatedBy` trong bộ nhớ. Số kỳ nhỏ nên không sai kết quả | Thêm truy vấn lọc `calculatedBy` và gom sao kê theo danh sách kỳ |
| F7 | Minor | Xác nhận | Mã | `SettlementRunServiceImpl.java:600-607` | B14 | Kiểm tệp (400) chạy trước kiểm khớp chính sách (403, dòng 637). Người sai vai trò mà chưa có tệp nhận 400 thay vì 403. Nếu có tệp thì nhận 403 đúng | Đưa kiểm chính sách lên trước kiểm tệp |
| F8 | Minor | Xác nhận | Mã | `SettlementRunServiceImpl.java:709-744`, `:722-725` | B14, Q6 | Giới hạn 5 tệp kiểm bằng đếm rồi ghi (check-then-act), hai lần tải song song vẫn có thể vượt 5. Tệp lưu vào kho trước khi ghi dòng CSDL, nếu ghi lỗi thì còn tệp mồ côi. Cùng mẫu với UNI-67 | Chấp nhận ở P0, ghi `DELIVERY.md` |
| F9 | Minor | Xác nhận | Mã | `OperatorStatementRepository.java:20-26`, `OperatorStatementServiceImpl.java:261`, `StatementDeadlineCalculator.java:37` | `unipass-clean-code` (một quy tắc một chỗ) | Luật "quá hạn" có hai bản: truy vấn `calculatedAt <= now - days` và `isOverdue`. `isOverdue` chỉ được test dùng, job không gọi, nên test unit U1, U2 không bảo vệ nhánh chạy thật | Gọi `StatementDeadlineCalculator` trong job (lọc thêm trong bộ nhớ), hoặc ghi chú rõ hai bản tương đương |
| F10 | Minor | Xác nhận | Tài liệu | `docs/report/01-mo-dau.md:31`; `docs/overview/chuong-1-co-so/kien/uni-68-trinh-duyet-va-duyet.md:40`; `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-68-trinh-duyet-va-duyet.md:51,170` | B1, Q1 ("tất cả tài liệu liên quan") | Còn tên "Sở Xây dựng" hoặc mã `SXD` ở tài liệu đang dùng. `01-mo-dau.md` do Bảo giữ bút (CLAUDE.md "Owners"). Trang UNI-68 chương 3 (`:68,82-109`) là kết quả lịch sử, có thể giữ nếu thêm chú thích | Sửa các dòng trên (riêng `01-mo-dau.md`: báo Bảo hoặc xin phép), thêm chú thích lịch sử cho chương 3 |
| F11 | Minor | Xác nhận | Tài liệu | `.vibe/UNI-73/PLAN.md:85-88` so với `server/src/test/java/vn/unipass/clearing/` | PLAN §3 | PLAN liệt kê 4 file scenario mới (`StatementAutoConfirmScenarioTest`, `DecisionEvidenceScenarioTest`, `SettlementComparisonScenarioTest`, `SettlementTaskScenarioTest`). Không file nào có; các ca được thêm vào `OperatorStatementScenarioTest.java` và `SettlementApprovalScenarioTest.java` | Cập nhật PLAN cho khớp, hoặc tách file |
| F12 | Minor | Nghi ngờ | Mã (test) | `server/src/test/java/vn/unipass/clearing/` | `TEST.md` T6, T14, T15, T22, T30, T33, T34 | Tìm chuỗi `UNI-73 T<n>` chỉ thấy T1–T5, T7–T13, T16–T21, T23–T29, T31, T32. Không thấy nhãn cho T6, T14, T15, T22 (hash lệch, không cần tệp, B17), T30 (danh sách rỗng, không `null`). Có thể nằm trong ca cũ không gắn nhãn. Xác nhận bằng cách chỉ ra tên test ứng với từng ca. Cũng chưa có test cho trigger `unipass_statement_evidence_lock` và cho đua nhau lúc tự xác nhận | Thêm hoặc gắn nhãn; thêm ca cho trigger tệp (xóa, đổi, gắn khác kỳ) |
| F13 | Minor | Xác nhận | Tài liệu | `docker-compose.yml:63-64` | Q3, Q6 | Hai biến `STATEMENT_AUTO_CONFIRM_DAYS`, `STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL` chưa có trong khối `environment` của dịch vụ `server`. Vẫn chạy được vì `env_file: .env` (`docker-compose.yml:25-26`) nạp cả `.env`. Compose là phần của Tuấn Anh, không sửa; báo để cho đồng bộ với hai biến `EVIDENCE_*` | Ghi vào `DELIVERY.md` mục "báo team" |

Đã kiểm và không thấy lỗi:

- Trigger `unipass_operator_statement_lock` ở V26 (`V26...sql:22-98`) so với V20 (`V20...sql:179-254`): thân hàm giống nhau từng nhánh, chỉ thêm cặp `('AUTO_CONFIRMED', 'FINAL')` ở `V26...sql:79`. Nhánh `DRAFT → AUTO_CONFIRMED` đi qua nhóm cột `decidable` của kỳ chưa duyệt, đúng ý. Nhánh phiên bản cũ vẫn chỉ cho `SUPERSEDED`.
- CHECK ở V26: `Status` thêm `AUTO_CONFIRMED` (14 ký tự, vừa `varchar(20)`); `ConfirmedBy/At` bắt buộc cho cả `AUTO_CONFIRMED` (đúng Q2 (b) A, tài khoản `SYSTEM`).
- Dữ liệu seed ở `V26...sql:167-187`: `V17` không bị sửa (checksum an toàn); `LoginIdentifier` là `citext` nên ép `::text` đúng; CSDL mới chạy V26 trước seeder, CSDL cũ đổi `SXD-00n` thành `SGTVT-00n` nên `existsByStaffCode` không tạo trùng.
- Bảng tệp: CHECK đúng một chủ và CHECK liên kết lượt duyệt (`V26...sql:117-122`), chỉ mục cho hai FK mới, trigger khóa tệp đã gắn lượt (xóa bị chặn, liên kết đặt một lần, đúng kỳ); các dòng tệp sao kê của V20 vẫn thỏa CHECK. Không bảng hay cột nào bị xóa, đổi tên hay chuyển; nhật ký đã ghi ở `docs/database/08-revenue-clearing.md:570-572`.
- Trạng thái: `submitRun` nhận `CONFIRMED` và `AUTO_CONFIRMED` (`SettlementRunServiceImpl.java:426-427`); `approveRun` chuyển cả hai sang `FINAL` (`:548-553`); `confirmStatement`, `disputeStatement`, `uploadEvidence` chỉ nhận `DRAFT` nên sao kê đã `AUTO_CONFIRMED` không bị từ chối hay xác nhận lại (`OperatorStatementServiceImpl.java:107,147,180`).
- Từ chối: sao kê cần lý do và ít nhất 1 tệp (`:135-156`), kỳ cần lý do và ít nhất 1 tệp chờ (`SettlementRunServiceImpl.java:587-607`). Tự từ chối do hash lệch đi qua `settlementRunRejectHelper.rejectDueToDataChanged` (`:474`, `:596`) không đòi tệp, và kiểm hash đứng trước kiểm tệp, đúng B17.
- Phân quyền endpoint mới: `POST/DELETE decision-evidence` cần `SETTLEMENT:APPROVE`, người lập bị chặn 422 (`:714-717`); xóa chỉ cho người tải và chỉ khi chưa gắn lượt (`:755-761`); tải tệp chờ chỉ cho người tải (`:777`); `comparisons` cần `SETTLEMENT:READ` và nhà vận hành chỉ thấy tổ chức mình (`:799-809`); `GET /settlement-tasks` cần một trong ba quyền (`SettlementTaskController.java:37`) và sao kê lọc theo tổ chức người gọi (`SettlementTaskServiceImpl.java:88-93`); tệp của sao kê không lẫn vào đường tải tệp quyết định vì truy vấn theo `SettlementRunId`.
- Đồng thời của job: lấy `@Version` từ `BaseEntity.java:35` bảo vệ khỏi ghi đè đua với xác nhận, từ chối, tính lại; trigger đọc kỳ `FOR SHARE` nên chờ `findForUpdate` của tính lại và trình duyệt. Job chỉ quét kỳ `CALCULATED` và cùng `RunVersion` (`OperatorStatementRepository.java:20-26`). Nhiều tiến trình chạy cùng lúc không tự xác nhận hai lần. Phần còn lại ở F2 và R4.
- `.env`: `.env.example:70-71` chỉ có tên và giá trị mẫu không bí mật (`5`, `PT5M`), cùng kiểu với `EVIDENCE_*`; `application.properties:91-92` dùng `${...}` không giá trị mặc định; `ClearingProperties` bắt `@NotNull @Positive`; `@EnableScheduling` ở `AppConfig.java:15`. Không đọc `.env`.
- Phạm vi: không thấy thay đổi nào vào `tblPassAllocation*`, vé, ví, mạng lưới, chuyến trong các file được liệt kê. `StaffSeeder` và `V26` chỉ đổi dữ liệu của tổ chức, vai trò, nhân viên.

## 4. Đề xuất bổ sung

| # | Thiếu gì | Spec im lặng ở | Đề xuất | Cỡ | Vừa P0 và 20/11 |
|---|---|---|---|---|---|
| P1 | Kiểm nội dung tệp: hiện chỉ so MIME với đuôi tệp, một tệp `.exe` đổi tên `.pdf` vẫn qua | QT §13.1 mục 4 ghi "quét virus, macro" là thiết kế, chưa làm | Kiểm chữ ký đầu tệp (PDF `%PDF`, PNG, JPEG, ZIP cho DOCX và XLSX) trong `EvidenceValidator`, không thêm thư viện | S | Có |
| P2 | Dọn tệp chờ mồ côi và tệp đã lưu nhưng ghi CSDL lỗi | `SPECS.md:143` | Ghi vào `DELIVERY.md` "đã thiết kế, chưa làm"; sau này thêm job dọn tệp chờ quá N ngày | M | Ghi nhận, chưa làm |
| P3 | Nhà vận hành xem lý do và tệp khi kỳ bị từ chối | Xem R2 | Sau khi người trả lời R2, thêm endpoint đọc lịch sử duyệt theo phạm vi tổ chức | S | Có, nếu người trả lời "có" |
| P4 | Lịch làm việc và ngày lễ cho hạn 5 ngày | QT §13.2 dòng a (đã quyết: đếm liên tục theo lịch) | Giữ, nhưng ghi vào tài liệu bàn giao màn hình là hạn có thể rơi vào cuối tuần | S | Có |
| P5 | Nhắc trước hạn (ví dụ còn 24 giờ) | QT §13.1 mục 6 chỉ cho danh sách việc chờ, không thư | Danh sách việc chờ có thể thêm cờ "sắp hết hạn" nếu người muốn, không gửi thư | S | Tùy |

Có thể chuyển P1 và R1–R5 thành dòng Question ở bước 1 của một task nối tiếp.

## 5. Docs đã cập nhật

| Phát hiện hoặc câu hỏi | File đã đổi hoặc lý do không đổi |
|---|---|
| F1 | Trang overview chương 3 (mục 3.2.3) ghi danh sách email demo dùng `sgtvt.*` |
| F2, R4 (Q16) | `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-34, Q117; overview chương 2 (mục 2.4) và chương 3 (mục 3.2.3) |
| F4 | Overview chương 2 (mục 2.4) và chương 3 (mục 3.2.3) |
| R1 (Q13) | srs-08 Q114; overview chương 1 (mục "Điểm chốt sau kiểm tra vòng 1"), chương 2 |
| R2 (Q14) | srs-08 Q115, UP-CLR-33; overview chương 1, 2, 3 |
| R3 (Q15) | srs-08 Q116, UP-CLR-33; overview chương 1, 2, 3 |
| R5 (Q17) | srs-08 Q118, UP-CLR-33; overview chương 1, 2, 3 |
| F3 | `.vibe/UNI-73/SPECS.md` mục 6 giữ `KHÔNG KHỚP`; không ghi Đạt cho ca chưa chạy; overview chương 3 ghi rõ chưa chạy |
| F5–F9, F11, F12 | Không đổi docs: là mã hoặc test, UniBot quyết định; trạng thái ghi ở `SPECS.md` mục 6 |
| F10 | Không đổi: `docs/report/01-mo-dau.md` do Bảo giữ; trang UNI-68 chưa sửa trong lượt này, cần người phụ trách quyết định |
| F13 | Không đổi: `docker-compose.yml` của Tuấn Anh; ghi `DELIVERY.md` ở bước 5 |
| `docs/api/chia-duyet.md` | Không sửa tay (server không chạy ở máy này). Cần chạy `scripts/unipass.sh docs` ở máy có Docker cho đến khi `check=ok`, vì UNI-73 thêm endpoint decision-evidence, comparisons, settlement-tasks, trường `confirmDeadlineAt`, `autoConfirmed`, `evidenceFiles` và mã lỗi 409 `CONCURRENT_UPDATE` |
