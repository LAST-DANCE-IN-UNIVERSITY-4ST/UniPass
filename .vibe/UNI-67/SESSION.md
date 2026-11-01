# Session

- Jira: UNI-67
- Title: Xác nhận sao kê và tệp bằng chứng
- Session: 2026-11-01T02:07:48+07:00
- Status: done
- Updated: 2026-11-01

## Task

Kiên (kienpt) giao task UNI-67 ngày 01/11/2026:

Phạm vi:
- Xem sao kê theo phạm vi tổ chức, có lượt và km theo tuyến.
- Xác nhận, hoặc từ chối kèm lý do. Có sao kê bị từ chối thì kỳ đứng ở CALCULATED.
- Tính lại: RunVersion + 1, bộ cũ chuyển SUPERSEDED. Xem được các version cũ.
- Tệp bằng chứng: interface lưu trữ và bản lưu trên đĩa (đường dẫn, giới hạn trong .env). API tải lên, tải xuống. Kiểm loại tệp, dung lượng, số tệp, Sha256, quyền. Không xóa, không thay sau khi gửi.
- Yêu cầu: UP-CLR-13, 14, 19, 20, 29, UP-IAM-11.

Xong khi:
- Sao kê bài 500.000đ: buýt 20 lượt, 50 km; metro 10 lượt, 40 km.
- Kế toán Metro không xem được sao kê Transerco.
- Tệp 6 MB, tệp .docx, tệp thứ 6 đều bị từ chối.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-01 | 1 | opened | UniBot, `"mode": "auto"`. Gate trước đó rỗng (`{}`). Nhánh hiện tại `feat/UNI-67` |
| 2026-11-01 | 1 | awaiting-1 | `SPECS.md` viết xong. Chờ trả lời các câu hỏi và `approve 1` |
| 2026-11-01 | 1 | approved | Người dùng duyệt đề xuất Q1–Q5 và gửi `approve 1`. Mọi ô Answer đã điền. `SPECS.md` chuyển `APPROVED` |
| 2026-11-01 | 2 | auto-advance: covered by approve 1 | `approvedThrough` 1, bước 2 (lập `PLAN.md` và `TEST.md`) |
| 2026-11-01 | 2 | done | `PLAN.md` và `TEST.md` (T1–T25, U1–U17) hoàn thành |
| 2026-11-01 | 3 | auto-advance: covered by approve 1 | `approvedThrough` 2, bước 3 (mã production theo PLAN §3.1) |
| 2026-11-01 | 3 | done | Mã production biên dịch sạch sẽ (`mvnw test-compile` thành công) |
| 2026-11-01 | 4 | auto-advance: covered by approve 1 | `approvedThrough` 3, bước 4 (thêm test, chạy kiểm thử, sinh tài liệu, review chain) |
| 2026-11-01 | 4 | done | 42/42 tests pass (25 scenario + 17 unit), sinh docs/overview 3 chương, cập nhật docs/api, hoàn thành review chain (REVIEW.md KHỚP SPEC, REVIEW-2.md 3/3). Chờ `approve 4` |
| 2026-11-01 | 4 | user-spec-change | Người dùng yêu cầu lưu trữ file trên Supabase. Đã cập nhật docs/specs (`srs-08`, `08-revenue-clearing`, `README.md`, `SPECS.md`, `PLAN.md`, `TEST.md`, `docs/overview`), thêm `SupabaseEvidenceStorage` và `SupabaseEvidenceStorageTest`. 49/49 tests pass (25 scenario, 17 validator unit, 7 supabase storage unit). Chờ `approve 4` |
| 2026-11-01 | 4 | refactor-conventions | Người dùng yêu cầu dọn sạch `DiskEvidenceStorage.java` & `server/data/`, chuẩn hóa `@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)` và `@RequiredArgsConstructor`, loại bỏ từ khóa `final` thừa trên field, bỏ `@Value` defaults sang `@ConfigurationProperties` record `EvidenceProperties`. 49/49 tests pass, không tạo file đĩa. Chờ `approve 4` |
| 2026-11-01 | 4 | approved | Người dùng duyệt bước 4 bằng 'approve 4'. approvedThrough nâng lên 4 |
| 2026-11-01 | 5 | deliver | Lập `DELIVERY.md`, stage toàn bộ tệp của task bằng `git add` |
| 2026-11-01 | 5 | awaiting-5 | Hoàn thành bàn giao, dừng chờ người dùng kiểm tra commit và 'approve 5' |
| 2026-11-01 | 5 | approved | Người dùng duyệt bước 5 bằng 'approve 5'. Hoàn tất bàn giao task UNI-67 |
| 2026-11-01 | 5 | done | Task UNI-67 hoàn tất và đóng cổng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Xác nhận, từ chối, tính lại, bằng chứng | `docs/specs/kien/srs-08-bu-tru.md` §1, §3.3, §4, §5.1 | UP-CLR-13, 14, 19, 20, 29; Q16, Q18, Q94a–f, Q98 |
| Quyền xác nhận sao kê, phạm vi tổ chức | `docs/specs/kien/srs-01-dang-nhap.md` §3.3, §4; `docs/database/01-iam-rbac.md` §4.4 | UP-IAM-11: `STATEMENT:CONFIRM` với `OWN_ORGANIZATION` cho `OPERATOR_ACCOUNTANT` |
| Thiết kế bảng và khóa trigger | `docs/database/08-revenue-clearing.md` §4.10, §4.14, §5, §7, §8; `V20__clearing_approval.sql` | `tblOperatorStatement`, `tblStatementEvidence`, trigger `TRG_tblOperatorStatement_Lock`, `TRG_tblSettlementLine_Lock` |
| Dữ liệu demo và seeder | `server/src/main/java/vn/unipass/database/ClearingDemoSeeder.java` | Bài 500.000đ: buýt 20 lượt, 50 km; metro 10 lượt, 40 km |
| Tài khoản nhân viên seed | `server/src/main/java/vn/unipass/database/StaffSeeder.java` | `transerco.operator-accountant`, `metro.operator-accountant`, `fmc.clearing-operator` |
| Task trước | `.vibe/UNI-66/DELIVERY.md` | Đã tạo và tính kỳ, `SettlementRunController`, `TemporaryPassAllocation`, `SettlementCalculator` |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring Web Multipart (`StandardMultipartHttpServletRequest`) | tool | https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart.html | conventions approved | Dùng sẵn của Spring Boot cho upload tệp |
| SHA-256 (`java.security.MessageDigest`) | tool | https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html | conventions approved | Dùng JDK sẵn có |

