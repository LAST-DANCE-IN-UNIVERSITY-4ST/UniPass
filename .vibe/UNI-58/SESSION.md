# SESSION — UNI-58

| Mục | Giá trị |
|---|---|
| Jira key | UNI-58 |
| Title | Bảo-00: Chốt các câu hỏi và hợp đồng liên module |
| Opened | 2026-10-29T23:20:00+07:00 |
| Status | `done` |
| Who asked | Bảo (nhóm) |
| Done means | Mọi ô Answer trong SPECS.md đã có lời người; các điểm T/Q liên quan đã được ghi vào tài liệu nguồn (`nghiep-vu-thu-va-do`, `00-phan-cong`, SRS Bảo, `03-giao-dien-module`, README Q#); không còn code dựa trên giả định về snapshot nhà vận hành, thanh toán demo, cự ly thiếu tap-out, ngưỡng cảnh báo, trạng thái miễn phí |

## Lifecycle

| When | Status | Note |
|---|---|---|
| 2026-10-29T23:20:00+07:00 | analyze | Mở task; đọc overview (chưa có trang Bảo), database, SRS, hợp đồng liên module |
| 2026-10-29T23:25:00+07:00 | awaiting-1 | SPECS.md DRAFT; chờ Answer và `approve 1` |
| 2026-10-30T22:39:00+07:00 | awaiting-1 | Người dùng bổ sung Answer Q3–Q5; còn hỏi Q13 |
| 2026-10-30T22:40:00+07:00 | plan | `approve 1`; auto-advance bước 2: PLAN.md + TEST.md |
| 2026-10-30T22:41:00+07:00 | implement | auto-advance: covered by approve 1 — cập nhật docs/hợp đồng, không production code |
| 2026-10-30T22:50:00+07:00 | verify | check-locks.mjs ok 15/15; overview bao/uni-58; review KHỚP SPEC |
| 2026-10-30T22:51:00+07:00 | awaiting-4 | Chờ `approve 4` rồi mới stage (bước 5) |
| 2026-10-30T22:55:00+07:00 | deliver | `approve 4`; viết DELIVERY.md; git add task files |
| 2026-10-30T22:56:00+07:00 | awaiting-5 | Chờ người commit rồi `approve 5` |
| 2026-10-30T22:58:00+07:00 | done | `approve 5` — đóng task; gate xóa |

## Source search

| When | What read | Outcome |
|---|---|---|
| 2026-10-29 | `docs/overview/00-muc-luc.md` | Chưa có overview chức năng Bảo / UNI-58; tiếp tục từ database + SRS |
| 2026-10-29 | `docs/specs/bao/00-module-do.md` §9 | Q8–Q12 và ngưỡng cảnh báo còn trống |
| 2026-10-29 | `docs/specs/bao/srs-02`, `srs-07`, `srs-10b` | UP-NET-03 snapshot; UP-RIDE-08 FareRuleId/OrganizationId; Q8 cự ly thiếu tap-out; ngưỡng gian lận im số |
| 2026-10-29 | `docs/specs/architecture/03-giao-dien-module.md` | NetworkQuery / RideQuery / Wallet; Q11 trả lời một phần |
| 2026-10-29 | `docs/report/nghiep-vu-thu-va-do.md` mục 8 | T1–T9 trống; hai bản NetworkQuery |
| 2026-10-29 | `docs/report/00-phan-cong.md` mục Điểm cần chốt | T1–T8 trống |
| 2026-10-29 | `docs/database/07-afc-events-rides.md` §4.3–4.4 | Snapshot; ExitInferred; CoverageType vs ZONE_WAIVER; quên xuống = giữ hold |
| 2026-10-29 | `docs/database/02-organization-network.md` §4.5, §6.1 | `tblRouteOperator` ngoài P0; snapshot từ bảng này |
| 2026-10-29 | `docs/database/00-danh-gia-va-pham-vi.md` §3 | P0 mạng không có `tblRouteOperator` |
| 2026-10-29 | `docs/database/README.md` §8 Q8–Q11 | Q8, phần tiền mặt Q11 còn mở |
| 2026-10-29 | `docs/database/10-ai.md` §4.3 | IMPOSSIBLE_TRAVEL không có số phút/km/h |
| 2026-10-29 | `server/.../NetworkQuery.java` (UNI-27 Q1) | Chữ ký Thu: `routeVariantId` + `SeqNo`; chưa có zone/operator |

## References

| Name | Kind | URL / path | Asked | Decision |
|---|---|---|---|---|
| (không thêm thư viện) | | | | Task chỉ chốt tài liệu và hợp đồng |
