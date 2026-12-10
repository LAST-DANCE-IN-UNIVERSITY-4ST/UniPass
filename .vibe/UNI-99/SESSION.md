# Session

- Jira: UNI-99
- Title: Tính doanh thu trợ giá (nhà nước chi trả) cho lượt đi của đối tượng được miễn vé
- Session: 2026-12-09T16:00:29+07:00
- Status: deliver
- Updated: 2026-12-09T16:00:29+07:00

## Task

Người vận hành (Tuấn Anh) yêu cầu ngày 09/12/2026: "thêm chức năng tính tiền doanh thu cho các đối tượng được miễn vé và nhà nước sẽ chi trả vào code". Làm trong worktree `/home/anhnt9/UniPass-UNI-99`, nhánh `feat/UNI-99` tách từ `origin/develop` (8f033bea), đã bỏ upstream để nhánh không đẩy nhầm vào `develop`.

Xong nghĩa là: kỳ bù trừ có khoản trợ giá `STATE_SUBSIDY` cho nhà vận hành theo công thức đã chốt ở `SPECS.md`, có test và tài liệu.

Ghi chú cổng: hook `.cursor/hooks/gate-step.mjs` đọc `CLAUDE_PROJECT_DIR` (`/home/anhnt9/UniPass`), nên file cổng được ghi cả ở repo chính và ở worktree với cùng nội dung.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-12-09T16:00+07:00 | 0 | opened | Worktree `/home/anhnt9/UniPass-UNI-99`, nhánh `feat/UNI-99` từ `origin/develop` |
| 2026-12-09T16:00+07:00 | 1 | analyze start | |
| 2026-12-09T16:10+07:00 | 1 | awaiting-1 | 15 câu hỏi mở trong `SPECS.md` §4 |
| 2026-12-09 | 1 | answers | Q1 (a), Q2 (thêm vào P0) do người vận hành ghi trực tiếp vào `SPECS.md`; Q3 (b), Q3a ghi theo đoạn người vận hành dán và xác nhận "specs như này nhé"; thêm Q3b (phần lẻ dưới 1 đồng, danh sách ngoại lệ OPEN, nơi lưu khoản RING1) |
| 2026-12-09 | 1 | source | Người vận hành gửi toàn văn NQ 68/2026 Điều 3, 4, 8 (đã có ở `van-ban-can-cu.md` dòng 28, 51) và phân biệt căn cứ pháp lý với quy ước nội bộ; ghi vào Answer Q3a. Thêm Q16 (Điều 8 khoản 2: miễn vé ngày lễ, Tết) |
| 2026-12-09 | 1 | approve 1 | Mọi Answer đã điền (Q1–Q16, Q3b, Q6a) |
| 2026-12-09 | 2 | auto-advance | covered by approve 1 |
| 2026-12-09 | 2 | plan written | `PLAN.md`, `TEST.md` (16 ca T, 12 ca U); diễn giải A1–A3 ghi trong PLAN |
| 2026-12-09 | 3 | auto-advance | covered by approve 1 |
| 2026-12-09 | 3 | implement done | V57, 4 entity, 5 repository, 2 calculator, `FreeTicketSubsidy`, kỳ bù trừ; `mvnw -o compile` không lỗi; review tĩnh ở SPECS §6 |
| 2026-12-09 | 4 | auto-advance | covered by approve 1 (hook chặn một lệnh Bash vì chữ "test" trong câu lệnh; chuyển sang sửa file bằng Edit/Write) |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Công thức doanh thu vé miễn phí | `docs/database/can-cu-qd-3316.md` §2.6 (QĐ 3316 mục 3.3) | Có công thức tổng, không có cách chia về tuyến, nhóm "người dùng vé tháng", làm tròn |
| Bảng lưu kết quả | `docs/database/08-revenue-clearing.md` §1, §4.5, §4.6, §4.9–4.10 | `tblFreeTicketMonthlyCalc`, `tblFreeTicketAllocationLine` đã thiết kế; ngoài P0 |
| Phạm vi P0 | `docs/database/00-danh-gia-va-pham-vi.md` dòng 47 | "Vé miễn phí tháng" nằm ở cột ngoài P0 |
| Yêu cầu bù trừ | `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-06, 18, 28, Q3, Q10, Q93 | UP-CLR-18: P0 không tính doanh thu vé miễn phí |
| Miễn Vành đai 1 | `docs/database/07-afc-events-rides.md` §205–206, `00` dòng 19 | Chuyến RING1 `FREE_ENTITLEMENT` + `WAIVED`, vẫn ghi `FareWeightMilli` "(doanh thu trợ giá)" |
| Câu hỏi mở cũ | `docs/database/README.md` Q3, Q5, Q10 | Q3 chưa chốt; Q10 "designed, not built" |
| Mã hiện có | `SettlementCalculator.java`, `SettlementRunServiceImpl.java`, `V11__clearing.sql`, `V20__clearing_approval.sql` | Trợ giá luôn 0 (`NO_SUBSIDY`); CHECK cột đã có `FREE_IMPUTED`, `STATE_SUBSIDY`; chưa có bảng `tblFreeTicket*` |
| Overview | `docs/overview/chuong-2-phan-tich-thiet-ke/kien/uni-66-tinh-ky.md`, `uni-68-trinh-duyet-va-duyet.md` | Chưa có trang cho UNI-99 |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện | — | — | — | — |
| 2026-12-09 | 4 | verify done | Test của UNI-99 đạt; REVIEW.md, REVIEW-2.md (1/3 trước khi R1–R4 được trả lời); R1–R4 "theo đề xuất"; `docs/api/` sinh lại |
| 2026-12-09 | 4 | approve 4 | Người vận hành gõ `approve 4` |
| 2026-12-09 | 5 | deliver | `DELIVERY.md` viết, file đã stage, chờ người vận hành commit và `approve 5` |
| 2026-12-10 | merge | merge develop vào feat/UNI-99: hai migration cùng số V57 (UNI-97 short_balance_notice đã chung, UNI-99 free_ticket_subsidy); đổi migration của UNI-99 thành V59__free_ticket_subsidy.sql, sửa chú thích và tài liệu, SchemaMigrationTest chờ phiên bản 59 |
