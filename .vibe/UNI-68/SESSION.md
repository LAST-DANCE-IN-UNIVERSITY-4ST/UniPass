# Session

- Jira: UNI-68
- Title: Trình duyệt và duyệt theo cấu hình
- Session: 2026-11-01T16:13:30+07:00
- Status: done
- Updated: 2026-11-01

## Task

Kiên (kienpt) nhận task UNI-68 ngày 01/11/2026:

Phạm vi:
- Trình duyệt khi mọi sao kê đã xác nhận và hash không đổi.
- Hàm thuần "ai phải duyệt" đọc tblApprovalPolicy.
- API duyệt và từ chối (bắt buộc lý do). Chuyển LEVEL_1_APPROVED, rồi APPROVED (sao kê FINAL), hoặc REJECTED.
- Hash lệch khi đang chờ duyệt thì tự REJECTED.
- Kiểm người duyệt khác nhau, khác người lập, đúng vai trò và loại tổ chức.
- Yêu cầu: UP-CLR-06, 07, 15, 16, 22, 26, 27, 28, UP-IAM-04, 10.

Xong khi:
- Trình lúc còn sao kê chưa xác nhận: bị từ chối.
- Người lập bấm duyệt: bị từ chối.
- Người không có quyền gọi API duyệt: bị từ chối.
- Unit test: kỳ có trợ giá mà chỉ Sở Xây dựng duyệt thì chưa APPROVED.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-11-01 | 1 | opened | UniBot, `"mode": "auto"`. Gate trước đó rỗng (`{}`). Nhánh hiện tại `feat/UNI-68` |
| 2026-11-01 | 1 | awaiting-1 | `SPECS.md` viết xong. Chờ trả lời các câu hỏi Q1–Q4 và `approve 1` |
| 2026-11-01 | 1 | approved | Người dùng duyệt Q1–Q4 và gửi `approve 1`. Mọi ô Answer đã điền. `SPECS.md` chuyển `APPROVED` |
| 2026-11-01 | 2 | auto-advance: covered by approve 1 | `approvedThrough` 1, bước 2 (lập `PLAN.md` và `TEST.md`) |
| 2026-11-01 | 2 | done | `PLAN.md` và `TEST.md` (T1–T21, U1–U17) hoàn thành |
| 2026-11-01 | 3 | auto-advance: covered by approve 1 | `approvedThrough` 2, bước 3 (mã production theo PLAN §3.1) |
| 2026-11-01 | 3 | done | Mã production hoàn tất và biên dịch sạch sẽ (258 classes, BUILD SUCCESS) |
| 2026-11-01 | 3 | awaiting-3 | Chờ người dùng đọc mã đối chiếu và cấp phép chạy test bằng 'approve 3' |
| 2026-11-01 | 3 | approved | Người dùng duyệt mã đối chiếu và cho phép chạy test bằng 'approve 3' |
| 2026-11-01 | 4 | auto-advance: covered by approve 1 | `approvedThrough` 3, bước 4 (chạy unit test và scenario test) |
| 2026-11-01 | 4 | verified | Chạy 38 ca test (21 scenario tests + 17 unit tests): 38/38 PASS (100%) |
| 2026-11-01 | 4 | docs-generated | Đã sinh 3 chương tài liệu tổng quan tại `docs/overview/`, cập nhật `00-muc-luc.md` và `docs/api/chia-duyet.md` |
| 2026-11-01 | 4 | reviewed | `auto-review` ghi nhận `REVIEW.md` (`KHỚP SPEC`), `auto-review-round2` chấm `REVIEW-2.md` đạt 3/3 |
| 2026-11-01 | 4 | awaiting-4 | Dừng chờ người dùng kiểm tra kết quả và phê duyệt bước 4 bằng 'approve 4' |
| 2026-11-01 | 4 | approved | Người dùng duyệt kết quả kiểm thử và review qua 'approve 4' |
| 2026-11-01 | 5 | deliver | Bắt đầu Bước 5: lập DELIVERY.md và git add các tệp thuộc task |
| 2026-11-01 | 5 | awaiting-5 | Toàn bộ tệp đã được stage (git add). Chờ người dùng gửi 'approve 5' |
| 2026-11-01 | 5 | approved | Người dùng duyệt bàn giao và hoàn tất task qua 'approve 5' |
| 2026-11-01 | 5 | done | Task hoàn tất thành công, đóng phiên làm việc và giải phóng gate |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Quy trình duyệt, máy trạng thái, điều kiện duyệt | `docs/specs/kien/srs-08-bu-tru.md` §1.3, §3.3, §4, §5.1 | UP-CLR-06, 07, 15, 16, 22, 26, 27, 28; Q15, Q84, Q93, Q95, Q96, Q97, Q100, Q101 |
| Quyền phê duyệt, vai trò, kiểm tra tổ chức | `docs/specs/kien/srs-01-dang-nhap.md` §3.3, §4; `docs/database/01-iam-rbac.md` §4.4, §7 | UP-IAM-04, 10, 15; các vai trò `CLEARING_APPROVER`, `REGULATOR_APPROVER`, `FINANCE_APPROVER` |
| Thiết kế bảng, cấu hình duyệt và nhật ký duyệt | `docs/database/08-revenue-clearing.md` §4.8, §4.11, §4.12, §7, §8; `V20__clearing_approval.sql` | `tblApprovalPolicy`, `tblSettlementApproval`, `tblSettlementRun`, `tblOperatorStatement`, các trigger và ràng buộc khóa |
| Tài khoản nhân viên và đơn vị seed | `server/src/main/java/vn/unipass/database/StaffSeeder.java` | FMC (`CLEARING_CENTER`), SXD (`REGULATOR`), STC (`FINANCE_AUTHORITY`), tài khoản `fmc.clearing-approver`, `sxd.regulator-approver`, `stc.finance-approver` |
| Kiểm tra tài liệu tổng quan | `docs/overview/00-muc-luc.md` và `docs/overview/` | Chưa có trang tài liệu tổng quan nào cho UNI-68 (`docs/overview/chuong-*/kien/uni-68-*.md` chưa có) |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Spring Data JPA (`ApprovalPolicyRepository`, `SettlementApprovalRepository`, `SettlementRunRepository`) | tool | https://docs.spring.io/spring-data/jpa/reference/ | conventions approved | Dùng sẵn của Spring Data JPA |
| Spring Web MVC (`@RestController`, `@PostMapping`) | tool | https://docs.spring.io/spring-framework/reference/web/webmvc.html | conventions approved | Dùng sẵn của Spring Boot |
| Spring Security (`@PreAuthorize`) | tool | https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html | conventions approved | Dùng sẵn cho phân quyền gọi API |
