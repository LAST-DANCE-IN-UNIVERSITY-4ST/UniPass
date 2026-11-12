# Spec: UNI-88 — Nút "Hủy kỳ" (VOID) cho người lập kỳ, để tạo lại và tính lại kỳ khi demo

Status: `APPROVED` (13/11/2026: đổi hướng từ xóa cứng sang hủy bằng `VOID`; Q1 đến Q13 đã có câu trả lời; người dùng `approve 1`)
Database: `docs/database/08-revenue-clearing.md` (§3 `tblSettlementRun` và máy trạng thái, §4.8 `tblPassAllocation`, §4.9 `tblSettlementLine`, §4.10 `tblOperatorStatement`), `docs/database/01-iam-rbac.md` (quyền và vai)
P0: yes. Kỳ bù trừ và các bảng liên quan thuộc P0. Không thêm bảng, không đổi cột. Có một migration mới: sửa một trigger (`TRG_tblSettlementRun_Lock`) và thêm một quyền (Q10, Q7).

Lịch sử hướng đi: 13/11/2026 người dùng đầu tiên chọn **xóa cứng** kỳ (Q1 đến Q15 cũ), rồi đổi sang **hủy kỳ bằng `VOID`** ("Có thể làm theo luồng này không: Thêm chức năng hủy kỳ... Kì ở tất cả trạng thái nào cũng cho hủy và tính lại được"). Hướng xóa cứng bị bỏ; các câu về xóa tệp, xóa dây chuyền, thông báo, số kỳ trùng không còn áp dụng vì không xóa dòng nào.

## 1. Behavior

Nguyên tắc cũ vẫn đúng ở mọi chỗ khác: kỳ, sao kê, dòng kỳ và lượt duyệt không sửa, không xóa; sai thì tính lại thành version mới hoặc lập kỳ `ADJUSTMENT` (`docs/database/08-revenue-clearing.md` §3 dòng 127 đến 129, §4.9 dòng 341, §6 dòng 489; `docs/specs/kien/srs-08-bu-tru.md` UP-CLR-20). Task này thêm **một đường duy nhất** để một kỳ ra khỏi vòng đời bình thường: trạng thái `VOID` (đã có sẵn trong ràng buộc `CK_tblSettlementRun_Status`, `V11__clearing.sql` dòng 33 đến 36, và đã được loại khỏi index "một kỳ thường mỗi tháng", `V20__clearing_approval.sql` dòng 14 đến 15).

Hành vi mới theo câu trả lời của người dùng (§4):

1. **Nút "Hủy kỳ"** nằm trong menu thao tác (`actionMenuItems`) của màn chi tiết kỳ (`frontend/src/features/clearing/components/RunDetailView.tsx` dòng 154 đến 194). Chỉ hiện cho người giữ quyền `SETTLEMENT:VOID` và khi chức năng đang bật (Q6, Q7, Q9).
2. **Mọi trạng thái hủy được**: `DRAFT`, `CALCULATED`, `PENDING_APPROVAL`, `LEVEL_1_APPROVED`, `APPROVED`, `REJECTED`, `PAYOUT_IN_PROGRESS`, `CLOSED` (Q1). `VOID` là trạng thái cuối: kỳ đã `VOID` không hủy lại và không đổi sang trạng thái khác (Q10).
3. **Bấm nút** mở popup xác nhận; chỉ khi người dùng xác nhận mới gọi server (Q5).
4. **Server, trong một giao dịch:** đổi `tblSettlementRun.Status` sang `VOID`, và nhả các phân bổ vé thời gian đang gắn kỳ này: `tblPassAllocation` có `SettlementRunId` = kỳ, trạng thái `INCLUDED_IN_SETTLEMENT`, về `CALCULATED` và bỏ `SettlementRunId` (Q8). Sao kê, dòng kỳ, lượt duyệt, tệp bằng chứng giữ nguyên, không xóa, không sửa (Q2).
5. **Sau khi hủy**, index "một kỳ thường mỗi tháng" không còn tính kỳ này, nên người lập kỳ tạo lại kỳ cùng tháng. Kỳ mới gắn lại được các phân bổ vừa nhả, vì `markIncludedInSettlement` chỉ bỏ qua phân bổ đang thuộc kỳ khác (`PassAllocationServiceImpl.java` dòng 200 đến 209). Số kỳ mới không trùng số kỳ cũ vì kỳ `VOID` vẫn còn trong bảng khi đếm (`SettlementRunServiceImpl.java` dòng 158, `countByPeriodStart + 1`; bước 2 xác nhận phương thức đếm cả `VOID`).
6. **Nhật ký:** `tblSystemLog` có thêm một dòng "đã hủy kỳ" kèm số kỳ, trạng thái trước khi hủy, người hủy và số phân bổ đã nhả; các dòng cũ giữ nguyên (Q4).
7. **Biến môi trường bật/tắt** chức năng, mặc định tắt; khi tắt, server từ chối hủy kỳ (Q6).
8. **Quyền mới** `SETTLEMENT:VOID`, gắn cho vai `CLEARING_OPERATOR`; mọi người giữ quyền đều hủy được, không cần là người đã lập kỳ đó (Q7).
9. **Thao tác tiếp trên kỳ `VOID`** (tính, trình duyệt, duyệt, từ chối, xác nhận sao kê, thêm tệp) và cách hiển thị: chờ Q11.

Hành vi hiện tại phải giữ nguyên:
- Mọi đường khác vẫn không xóa, không sửa số của kỳ, sao kê, dòng kỳ, lượt duyệt đã khóa. Chỉ trigger của bảng kỳ mở thêm đường đổi trạng thái sang `VOID` (Q10).
- Tạo kỳ, tính, tính lại, trình duyệt, duyệt, từ chối, xác nhận sao kê: không đổi cho kỳ chưa `VOID`.
- Số tiền là số nguyên đồng; task không tính tiền và không đổi công thức nào (`CLAUDE.md` "Locked business rules").

## 2. Out of scope

- Xóa cứng dữ liệu kỳ (hướng đã bỏ).
- Khôi phục kỳ đã `VOID` về trạng thái cũ.
- Sửa `docs/database/`, `docs/overview/`, `docs/report/` (Q3). Khác biệt giữa mã và tài liệu (kỳ `APPROVED` nay hủy được; luật "không xóa, không đổi trạng thái" của kỳ đã duyệt) ghi ở `DELIVERY.md`.
- Gửi thông báo khi hủy kỳ.
- `auto-review`, `auto-review-docs`, `auto-review-round2` (người dùng bỏ qua).

## 3. Data

| Bảng | Thay đổi khi hủy | Ghi chú |
|---|---|---|
| `tblSettlementRun` | `Status` → `VOID` (từ mọi trạng thái) | Trigger `TRG_tblSettlementRun_Lock` (V20 dòng 131 đến 172) hiện chỉ cho `APPROVED → PAYOUT_IN_PROGRESS → CLOSED` ở kỳ từ `APPROVED` trở đi; migration mới thêm đường `→ VOID` và đặt `VOID` là trạng thái cuối. Số tiền và cột khác của kỳ vẫn khóa |
| `tblPassAllocation` | `Status`: `INCLUDED_IN_SETTLEMENT` → `CALCULATED`, `SettlementRunId` → rỗng, với dòng thuộc kỳ bị hủy | Không có trigger trên bảng này; bước 2 xác nhận lại |
| `tblSystemLog` | Thêm một dòng | Q4 |
| `tblPermission`, `tblRolePermission` | Thêm quyền `SETTLEMENT:VOID` (nhạy cảm) và gắn `CLEARING_OPERATOR` | Migration mới, theo mẫu `V17__iam_seed.sql` |
| `tblOperatorStatement`, `tblSettlementLine`, `tblSettlementApproval`, `tblStatementEvidence` | Không đổi | Giữ làm chứng cứ kiểm toán |

Migration mới: số kế tiếp sau `V39` (tên chốt ở bước 2). Không sửa V11/V17/V20/V26. Không thêm bảng, không đổi cột.

Biến môi trường mới (chỉ tên, tên chốt ở bước 2): một công tắc bật/tắt hủy kỳ, mặc định `false` (Q6). Thêm cùng lúc vào `.env.example`, `scripts/init-env.mjs` (`KEYS`), `docker-compose.yml`; không sửa `.env`.

Tệp dự kiến chạm (xác nhận ở bước 2): `server/.../controller/SettlementRunController.java`, `service/SettlementRunService.java`, `service/impl/SettlementRunServiceImpl.java`, `SettlementRunRepository`, `PassAllocationRepository` (và `PassAllocationService` nếu nhả phân bổ đi qua nó), `SettlementRunStatus` (đã có `VOID`), phản hồi chi tiết kỳ (trường `voidable`, Q9), `ResponseMessage.java`, `ErrorCode.java` (lỗi thao tác trên kỳ `VOID`), một migration, `frontend/src/features/clearing/components/RunDetailView.tsx`, service gọi API, từ điển i18n `vi` và `en`, `docs/api/` (xuất lại). Chạm chéo module: bảng kỳ thuộc Kiên (Chia & Duyệt); `tblPassAllocation` thuộc Tuấn Anh (Thu, phân bổ DTi). Ở bước 2 ghi rõ chủ từng phần (`CLAUDE.md` "Owners").

## 4. Questions

| Id | Docs checked | Question | Answer |
|---|---|---|---|
| Q1 | `docs/database/08-revenue-clearing.md` §3 máy trạng thái; `V20` trigger kỳ | **Hủy được ở trạng thái nào?** | Người dùng 13/11/2026: "Kì ở tất cả trạng thái nào cũng cho hủy và tính lại được" |
| Q2 | `docs/database/08-revenue-clearing.md` §3 dòng 127 đến 129 | **Xóa hay hủy?** Xóa cứng (lúc đầu) hay đổi sang `VOID`, giữ dữ liệu. | Người dùng: chọn luồng "Thêm chức năng hủy kỳ... chuyển ... sang VOID, để kỳ nhả khỏi index và tạo lại được" và "đồng ý" các câu còn lại. Quyết định: **hủy bằng `VOID`, không xóa dòng nào** |
| Q3 | `CLAUDE.md` "Schema change rule" (đòi ghi `docs/database/08`) | **Có ghi vào docs không?** | Người dùng: "3. không viết vào docs". Quyết định: không sửa `docs/database/`, `docs/overview/`, `docs/report/`; ghi ở `SPECS.md`, `DELIVERY.md` |
| Q4 | `docs/api/chia-duyet.md` (`tblSystemLog`) | **`tblSystemLog`?** Giữ log cũ, thêm một dòng khi hủy kỳ. | Người dùng: "Duyệt" (13/11/2026, câu trả lời cho hướng xóa; áp dụng cho "đã hủy kỳ" theo "còn lại đồng ý") |
| Q5 | Không có | **Xác nhận trước khi hủy?** | Người dùng: "Ra popup xác nhận" |
| Q6 | Quy tắc cấu hình `.env` (`CLAUDE.md`) | **Công tắc môi trường bật/tắt (mặc định tắt)?** | Người dùng: "4. có công tắc" |
| Q7 | `V17__iam_seed.sql` dòng 28 đến 90 (quy ước `RESOURCE:ACTION`); `SettlementRunServiceImpl.java` dòng 219 | **Quyền, vai gắn, ai được hủy.** Đề xuất: quyền `SETTLEMENT:VOID`, nhạy cảm, gắn `CLEARING_OPERATOR`; mọi người giữ quyền hủy được. | Người dùng: "4. ... settlement:void" và "còn lại đồng ý" (đồng ý gắn `CLEARING_OPERATOR`, nhạy cảm, mọi người giữ quyền) |
| Q8 | `PassAllocationServiceImpl.java` dòng 193 đến 220 (`markIncludedInSettlement` bỏ qua phân bổ thuộc kỳ khác) | **Phân bổ vé thời gian của kỳ bị hủy.** Nhả về `CALCULATED` và bỏ `SettlementRunId` (để kỳ mới dùng ngay), hay đánh `VOID` để chạy lại job phân bổ? | Người dùng: "5. đồng ý" (đồng ý đề xuất đầu: nhả về `CALCULATED`) |
| Q9 | `RunDetailView.tsx` dòng 52 đến 54, 154 đến 194; `docs/api/chia-duyet.md` | **Giao diện biết công tắc và quyền bằng cách nào?** Đề xuất: phản hồi chi tiết kỳ có trường boolean `voidable` do server tính. | Người dùng: "còn lại đồng ý" (trường `voidable` ở phản hồi chi tiết kỳ) |
| Q10 | `V20__clearing_approval.sql` dòng 131 đến 172 | **Sửa trigger kỳ để cho `→ VOID` (CRITICAL: đổi hành vi cơ sở dữ liệu).** Chỉ `TRG_tblSettlementRun_Lock` đổi; từ mọi trạng thái sang `VOID`; `VOID` là trạng thái cuối; cột khác của kỳ vẫn khóa. Bốn trigger của sao kê, dòng kỳ, lượt duyệt, tệp giữ nguyên. | Người dùng: nêu chính luồng "đụng trigger V20... cho hủy ở mọi trạng thái" và "đồng ý" |
| Q11 | `SettlementRunServiceImpl.java` (tính, trình duyệt, duyệt, từ chối), `OperatorStatementServiceImpl.java` (xác nhận, từ chối sao kê, tệp bằng chứng); `RunDetailView.tsx`, màn danh sách kỳ và sao kê | **Kỳ `VOID`: thao tác nào bị chặn, hiển thị ra sao (CRITICAL: trạng thái, duyệt).** Hiện mã không có chỗ nào kiểm `VOID`, nên kế toán nhà vận hành vẫn có thể xác nhận sao kê của kỳ đã hủy, người duyệt vẫn duyệt được. Đề xuất: (1) mọi thao tác ghi trên kỳ `VOID` và sao kê, tệp của nó bị từ chối với lỗi nghiệp vụ `422` (kỳ đã hủy); chỉ xem được. (2) Danh sách kỳ vẫn hiện kỳ `VOID` với nhãn "Đã hủy" (có chuỗi vi/en). (3) Danh sách sao kê của kế toán nhà vận hành vẫn hiện sao kê thuộc kỳ `VOID` kèm nhãn "Kỳ đã hủy", không có nút xác nhận hay từ chối. (4) Kỳ `VOID` không đếm vào kiểm tra "một kỳ thường mỗi tháng". Đồng ý, hay khác (ví dụ ẩn sao kê của kỳ `VOID` khỏi kế toán)? | Người dùng 13/11/2026: "Duyệt đề xuất" (đồng ý cả bốn ý (1) đến (4)) |
| Q12 | `V11__clearing.sql` dòng 14 (`AdjustsRunId`); `docs/database/08-revenue-clearing.md` §3 dòng 127 | **Kỳ `ADJUSTMENT` trỏ về kỳ bị hủy.** Kỳ điều chỉnh còn hoạt động (không `VOID`) có `AdjustsRunId` = kỳ cần hủy. (A) **Chặn hủy**, báo phải hủy kỳ điều chỉnh trước (đề xuất). (B) Cho hủy, kỳ điều chỉnh vẫn trỏ về kỳ `VOID`. Chọn A hay B? | Người dùng 13/11/2026: "Duyệt đề xuất" (chọn A: chặn hủy khi còn kỳ điều chỉnh hoạt động trỏ về) |
| Q13 | `tblSettlementRun.Notes` (V20 trigger cho đổi `Notes`); `docs/api/chia-duyet.md` | **Lý do hủy.** (A) Popup chỉ xác nhận, không hỏi lý do (đề xuất, đúng "ra popup xác nhận" ở Q5). (B) Popup có ô lý do tùy chọn, ghi vào `Notes` của kỳ và dòng `tblSystemLog`. Chọn A hay B? | Người dùng 13/11/2026: "Duyệt đề xuất" (chọn A: popup chỉ xác nhận, không hỏi lý do) |

## 5. References

| Name | Kind | URL | Asked the user | Decision |
|---|---|---|---|---|
| Không thêm thư viện, công cụ hay kho mã công khai nào | — | — | — | Task chỉ dùng thư viện đã có (Spring Data JPA, Flyway, Ant Design, `App.useApp().modal`) |

## 6. Kết quả đối chiếu mã

Đối chiếu ngày 13/11/2026 (chạy xong test, xem `TEST.md` §Unit-test run). Review round 1 và 2 bị bỏ theo yêu cầu người dùng.

| Mục spec | Mã | Ca kiểm | Kết quả |
|---|---|---|---|
| B1, Q5, Q9 nút "Hủy kỳ" và popup | `RunDetailView.tsx` (`handleVoid`, mục menu), `SettlementRunDetailResponse.voidable` | T14, T23 đến T27 | Đạt |
| B2, Q1 mọi trạng thái, `VOID` cuối | `SettlementRunServiceImpl.voidRun`, `V41__settlement_run_void.sql` (hàm trigger kỳ) | T01, T03, T06, T17c | Đạt |
| B4, Q2, Q8 giữ dữ liệu, nhả phân bổ | `PassAllocation.releaseFromRun`, `PassAllocationJdbcRepository.releaseFromRun` | T02, T13, T18 | Đạt |
| B5 tạo lại và tính lại | `createMonthlyRun` (đã có), `countByPeriodStart` | T04, T05 | Đạt |
| B6, Q4 nhật ký | `systemLogService.log` trong `voidRun` | T16 | Đạt |
| B7, Q6 công tắc | `ClearingProperties.voidEnabled`, `SETTLEMENT_RUN_VOID_ENABLED` | T09, T14 | Đạt |
| B8, Q7 quyền | `V41` (`SETTLEMENT:VOID` gắn `CLEARING_OPERATOR`), `@PreAuthorize` | T10, T11, T19 | Đạt |
| B9, Q11 thao tác và hiển thị kỳ `VOID` | `SettlementRunGuards.requireNotVoid` ở 12 thao tác ghi; `RunStatusTag`, `StatementDetailScreen`, `StatementListScreen` | T12, T15, T20, T21, T22, T28 đến T30 | Đạt |
| Q10, "hành vi hiện tại giữ nguyên" | Chỉ hàm trigger kỳ đổi; bốn trigger còn lại giữ | T17a, T17b, T17c, T18 và hồi quy clearing 219 ca | Đạt (một ca cũ `t52` bị đảo có chủ ý theo Q1, Q10) |
| Q12 kỳ điều chỉnh | `SettlementRunRepository.existsByAdjustsRunIdAndStatusNot` | T07, T08 | Đạt |
| Q13 không hỏi lý do | Không có ô lý do ở popup | T25, T26 | Đạt |

Kết luận: KHỚP SPEC. Còn lại ngoài phạm vi task: 13 ca frontend hỏng sẵn ở 7 tệp không đụng tới (xem `TEST.md`).
