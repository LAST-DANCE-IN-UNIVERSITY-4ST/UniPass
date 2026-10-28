# Session

- Jira: UNI-26
- Title: T4. Sổ cái chỉ ghi thêm và sửa nạp ví (M)
- Session: 2026-10-27
- Status: done
- Updated: 2026-10-27

## Task

Người dùng giao ngày 27/10/2026, tạo nhánh `feat/UNI-26` từ `develop` (`e34207f`, đã có UNI-23 và UNI-24; UNI-25 nằm ở nhánh khác, chưa merge). Thuộc module Thu (Tuấn Anh).

Việc: `topUp` ghi `tblLedgerEntry` kiểu `CR` và cập nhật `tblAccountBalance` trong cùng transaction. Sai thì ghi dòng đảo, không sửa dòng cũ. Có hàm kiểm tra số dư bằng tổng sổ. Thêm kiểm quyền sở hữu qua AuthZ (nếu chưa có thì bản giả).

Xong khi: sau nhiều lần nạp, hold và release, số dư khớp tổng sổ. Không có UPDATE hay DELETE nào trên sổ.

SRS: UP-WAL-01, UP-WAL-08.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-27 | 1 | opened | Đóng UNI-25 (`approve 5`), tạo nhánh `feat/UNI-26` từ `develop`, gate `mode: auto` |
| 2026-10-27 | 1 | awaiting approval | SPECS.md viết xong, có 10 câu hỏi (Q1 đến Q10). Chờ trả lời và `approve 1` |
| 2026-10-28 | 1 | refreshed | Người dùng trả lời Q1 (a: tạo `tblPayment` cho mỗi lần nạp) và pull `develop` (UNI-25, UNI-14, UNI-44). Đọc lại mã: phần server chỉ thêm UNI-25, không có thay đổi ví, sổ cái hay AuthZ; frontend ví vẫn là trang giữ chỗ. Phát hiện `UX_tblPayment_Provider` (chỉ mục duy nhất, chỉ áp khi `ProviderCode` và `ProviderTxnId` đều khác rỗng) làm Q8 thành lựa chọn rẻ hơn; `ErrorCode.UNAUTHORIZED` và `IDEMPOTENCY_CONFLICT` đã có. Sửa Behavior 1.3, Q2, Q8, Q10 và bảng Data. Chờ Q2 đến Q10 |
| 2026-10-28 | 1 | approved | `approve 1`: Q4 đồng ý đề xuất; Q7 thêm seed dev (1.10); đã giải thích UUID (README §4, lớp E) |
| 2026-10-28 | 2 | auto-advance | covered by approve 1 |
| 2026-10-28 | 2 | plan written | `PLAN.md` (F1 đến F22, D1 đến D9) và `TEST.md` (T1 đến T32, U1 đến U6). Không có câu hỏi mới |
| 2026-10-28 | 3 | auto-advance | covered by approve 1 |
| 2026-10-28 | 3 | implemented | F1 đến F20 (30 file mới/sửa), review tĩnh xong, `SPECS.md` mục 6 điền. Chưa biên dịch, chưa chạy test (bước 3 không chạy Maven). Không có CRITICAL mới ngoài D1 đến D9 |
| 2026-10-28 | 4 | auto-advance | covered by approve 1 |
| 2026-10-28 | 4 | verified | Lần 1: 60 test mới, 1 lỗi test (T8a, vị trí kiểm chữ). Sửa test; cả bộ 262/262 đạt. `docs/api` sinh lại `check=ok`. Viết 3 trang overview và mục lục. Chờ `approve 4` |

| 2026-10-28 | 4 | design change | Người dùng rà D6: thêm `@PreAuthorize("hasAuthority('WALLET:TOPUP')")` cho `POST top-up` (T33); D5 để task sao kê; Q8 giữ (a). Thêm quy tắc đổi thiết kế (Q11, F23, F24). Chạy lại cả bộ: 263/263 đạt; `docs/api` `check=ok` |
| 2026-10-28 | 4 | approved | `approve 4`: D1 đến D4, D7 đến D9 xác nhận; D5 giữ, D6 đổi (kiểm quyền hai lớp); Q8 giữ (a) |
| 2026-10-28 | 5 | opened | Viết `DELIVERY.md`, stage file của task |
| 2026-10-28 | 5 | staged | `DELIVERY.md` viết; 56 file đã stage (không gồm `.env.example`, `.mcp.json`). Chờ người dùng commit và `approve 5` |
| 2026-10-28 | 5 | done | `approve 5`. Task đóng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu | `docs/specs/tuan-anh/srs-05-vi.md` UP-WAL-01, UP-WAL-08, §3.2 | Một tài khoản đi lại, một số dư, phương tiện và sổ cái. Không sửa một dòng sổ đã ghi. Số dư sau một cụm giữ hoặc hoàn phải khớp tổng sổ |
| Thiết kế sổ cái | `docs/database/05-account-wallet.md` §4.2, §4.5, §6 | `tblLedgerEntry` bất biến, `AmountVnd > 0`, `Direction` CR/DR, `BalanceAfterVnd`, sửa sai bằng dòng `REVERSAL`. Số dư cập nhật nguyên tử bằng `UPDATE ... RETURNING` cùng transaction với dòng sổ. Đối soát `BalanceVnd = Σ(CR) − Σ(DR)` |
| Ràng buộc nguồn | `V09__ledger.sql` | Mỗi dòng sổ phải có đúng một nguồn trong `RideId`, `TicketOrderId`, `PaymentId`, `RideAdjustmentId` (`CK_tblLedgerEntry_Source`). Dòng nạp ví cần `PaymentId` trỏ thật vào `tblPayment` |
| Bất biến ở DB | `V09`, `V13__app_role_and_distance.sql` | Trigger `TRG_tblLedgerEntry_Append_Only` chặn `UPDATE` và `DELETE`; vai trò ứng dụng bị thu hồi `UPDATE, DELETE, TRUNCATE` |
| Thanh toán | `V08__sales.sql` (`tblPayment`) | `Purpose = WALLET_TOPUP`, `Method`, `Status`, `LedgerEntryId` |
| Mã mới pull (28/10) | `git diff e34207f..HEAD -- server` | Chỉ thêm UNI-25 (tra giá vé thời gian, `EntitlementService`). Không đổi ví, sổ cái, `tblPayment` hay AuthZ. `docs/database` và `docs/specs` không đổi. Frontend: `/wallet` chỉ là trang giữ chỗ |
| Mã hiện có | `WalletServiceImpl`, `WalletController`, `AccountBalance`, `TopUpRequest` | `topUp` chỉ cộng số dư, không ghi sổ, không tạo `tblPayment`, không kiểm quyền, không kiểm tài khoản tồn tại. Khóa `idempotencyKey` được nhận nhưng chưa dùng. Chưa có entity `LedgerEntry` hay `Payment`, chưa có test ví |
| AuthZ | `CurrentUserService` (UNI-13), `03-giao-dien-module.md` dòng `AuthZ`, V17 | Có `currentUserId()` và `hasPermission(...)`. Chưa có phép kiểm "tài khoản này của ai". `WALLET:TOPUP` thuộc vai trò `PASSENGER` và `OPERATOR_STAFF`. Không có quyền nào cho dòng đảo. Chưa có mã nào tạo `tblTransitAccount` |
| Overview của chức năng | `docs/overview/` | Chưa có trang cho ví và sổ cái |
| Thư viện / công cụ ngoài | Không cần | Không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |
