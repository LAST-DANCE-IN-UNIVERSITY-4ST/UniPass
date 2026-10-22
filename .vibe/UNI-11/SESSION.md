# Session

- Jira: UNI-11
- Title: Đăng nhập: admin tổ chức, OTP mỗi lần đăng nhập nhân viên, phiên máy chủ, hành khách đăng ký bằng email
- Session: 2026-10-22T23:13:40+07:00
- Status: done
- Updated: 2026-10-23T00:45:00+07:00

## Task

Kiên giao ngày 22/10/2026. Đổi workflow đăng nhập so với bản chốt 17/10/2026 (srs-01 v0.2):

1. Nhân viên và tổ chức tham gia bù trừ:
   - Mỗi tổ chức có một tài khoản admin seed sẵn. Admin thêm nhân viên và cấp quyền.
   - Tài khoản nhân viên chỉ do admin tạo và phân quyền.
   - Nhân viên phải nhập OTP mỗi lần đăng nhập.
   - Mỗi lần thoát hoặc truy cập lại web, nhân viên phải đăng nhập lại. Phiên quản lý bằng session.
2. Hành khách:
   - Đăng ký bằng email và mật khẩu, xác minh bằng OTP gửi qua email, rồi vào hệ thống. Minh chứng cập nhật sau, ở module khác.
   - Đăng nhập bằng email và mật khẩu, không cần OTP.
   - Quên mật khẩu thì nhận mã qua email.
   - Chỉ đăng ký được bằng email chưa đăng ký.

"Xong" ở bước 1: docs database, specs và SPECS.md phản ánh workflow mới. Mọi câu hỏi có câu trả lời. Người dùng gửi `approve 1`.

Người dùng yêu cầu ngày 22/10/2026: "Jira task là UNI-11: hãy cập nhật docs, specs,.. database cho tôi". Vì vậy bước 1 sửa cả `docs/database/`, `docs/specs/`, `docs/agent/orchestrator.md`, `docs/report/00-phan-cong.md`, ngoài `SESSION.md` và `SPECS.md`. Migration SQL và code không sửa ở bước này.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-22T23:13:40+07:00 | 1 | opened | Gate chuyển từ UNI-15 (thư mục `.vibe/UNI-15/` trống, trạng thái cũ) sang UNI-11 bước 1 |
| 2026-10-22T23:13:40+07:00 | 1 | docs updated | Theo yêu cầu người dùng. Danh sách file ở SPECS.md §5 |
| 2026-10-22T23:20:00+07:00 | 1 | answer added | Người dùng bổ sung chính sách mật khẩu (Q45). Lệch NIST SP 800-63B-4, ghi là lựa chọn có chủ ý |
| 2026-10-22T23:55:00+07:00 | 1 | design revised | Q54: OTP giữ trên `tblMfaFactor`, bỏ `tblOtpChallenge`. Q55: `tblUserSession` thay `tblRefreshToken`. Q56 (bảng ánh xạ vai trò) và Q57 (P0 32 bảng) còn mở |
| 2026-10-23T00:05:00+07:00 | 1 | approved | Người dùng gửi "approve 1" kèm trả lời Q44, Q46–Q53. Q44 hỏi lại, trả lời "Màn hình gửi lại". Q56: không thêm bảng. Q57: đếm nhầm, P0 41 bảng |
| 2026-10-23T00:10:00+07:00 | 2 | opened | Viết PLAN.md và TEST.md |
| 2026-10-23T00:30:00+07:00 | 2 | scope changed | Người dùng: "Task UNI-11 chỉ dừng ở phạm vi cập nhật docs, specs nghiệp vụ cho task khác đọc hiểu và implement sau chưa code gì cả". Dừng lập kế hoạch code, chưa tạo PLAN.md hay TEST.md. Ghi chú bàn giao ở SPECS.md §4a. Thêm Q58, Q59 vào srs-01 §5.1 cho task code. Chờ người dùng chọn cách đóng task |
| 2026-10-23T00:45:00+07:00 | 5 | done | Người dùng: "Đồng ý tôi đã commit". Bỏ qua bước 2–4 vì task chỉ có docs. Commit `4c9c780` do người dùng tạo. Viết DELIVERY.md, xóa trạng thái gate |
| 2026-10-23T09:00:00+07:00 | 1 | reopened (docs) | Người dùng hỏi về Spring Session rồi chọn "Dùng thư viện" (Q60). Sửa srs-01 v0.4, 01 §4.4, P0 42 bảng, orchestrator duyệt `spring-session-jdbc`. Nguồn: Spring Session 3.4 reference (jdbc, api, spring-security) |
| 2026-10-23T09:00:00+07:00 | 5 | done | Chỉ docs. Chờ người dùng commit lần hai |
| 2026-10-23 | 1 | reopened (docs) | Q80: một endpoint đăng nhập chung, email duy nhất toàn hệ thống (`UX (LoginIdentifier)`). Sửa srs-01 v0.5 (UP-IAM-13, 14, 18, 21, 26, ca kiểm tra), 01 §4.1, §4.4, README. Không sửa code và hồ sơ UNI-13 |
| 2026-10-22T23:40:00+07:00 | 1 | awaiting approval | Còn trống Q44, Q46–Q53 trong SPECS.md §4. Skill `unipass-spring-boot` (`.claude` và `.cursor`) và rule `.cursor/rules/unipass-spring-boot.mdc` vẫn ghi JWT, chưa sửa vì nằm ngoài docs/specs/database |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Thiết kế đăng nhập hiện tại | `docs/database/01-iam-rbac.md`, `docs/specs/kien/srs-01-dang-nhap.md` v0.2, `docs/database/00-danh-gia-va-pham-vi.md` | Nhân viên chỉ seed (Q27), JWT 15 phút không lưu trạng thái (Q21, Q24, Q25), hành khách đăng ký bằng SĐT (Q29), OTP một ô trên `tblMfaFactor` (Q23) |
| Hành khách | `docs/database/03-passenger-identity-entitlement.md`, `docs/specs/bao/srs-03-hanh-khach.md` | `VerificationLevel` chưa có mức email. Minh chứng thuộc module khác |
| Migration hiện có | Flyway `V02__iam.sql`, `V04__staff.sql`, `V05__passenger.sql` của backend Spring Boot | `tblMfaFactor` chưa có migration. `UX_tblUserAccount_LoginIdentifier` là duy nhất trên toàn bảng |
| Cổng mail đã duyệt | `docs/agent/orchestrator.md` dòng 44, `pom.xml` và `.env.example` của backend | Chưa có SMTP host/cổng nào được duyệt hay cấu hình. Chưa có `spring-boot-starter-mail` trong pom |
| Mailpit | https://mailpit.axllent.org/docs/install/docker/ , https://mailpit.axllent.org/docs/configuration/smtp/ , https://mailpit.axllent.org/docs/configuration/http/ | Image `axllent/mailpit`. SMTP cổng 1025, mặc định không mã hóa, không xác thực. Web UI và API cổng 8025 |
| Độ dài mật khẩu | NIST SP 800-63B-4 (bản cuối 07/2025): https://pages.nist.gov/800-63-4/sp800-63b.html , https://pages.nist.gov/800-63-4-Implementation-Resources/faqs/ | Mật khẩu dùng một mình tối thiểu 15 ký tự. Mật khẩu chỉ dùng trong MFA tối thiểu 8. Cho phép tối đa ít nhất 64. Không ép quy tắc ghép ký tự |
| Căn cứ pháp lý | `docs/database/can-cu-qd-3680.md` Điều 12.8 | 12.8.a tài khoản đặc quyền, 12.8.d xác thực đa nhân tố, 12.8.e giới hạn kết nối đồng thời |
| Overview chức năng đăng nhập | `docs/overview/` | Chưa có trang nào cho chức năng này |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Mailpit (`axllent/mailpit`) | tool | https://mailpit.axllent.org/docs/ | Có, 22/10/2026 | Duyệt: "hiện tại được approve cổng nào để nhận mail? nếu chưa có thì duyệt mailpit". Repo chưa có cổng nào được duyệt, nên Mailpit được duyệt và thay Q26 |
| Spring Session JDBC (`spring-session-jdbc`) | library | https://docs.spring.io/spring-session/reference/configuration/jdbc.html | Có, 23/10/2026 | Duyệt: "Dùng thư viện" (Q60). Thay bảng tự viết |

## Ghi chú

Hook `gate-step.ps1` coi mọi lần ghi có chuỗi đường dẫn backend là sửa code. Các file Markdown ở bước 1 vì vậy ghi tên migration không kèm đường dẫn thư mục backend.
