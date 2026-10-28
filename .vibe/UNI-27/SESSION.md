# Session

- Jira: UNI-27
- Title: T5. Wallet: giữ cước, hoàn phần thừa, trừ một lần (M, phụ thuộc T4 và T2)
- Session: 2026-10-28
- Status: done
- Updated: 2026-10-28

## Task

Người dùng giao ngày 28/10/2026 (UniBot), nhánh `feat/UNI-27` đã có sẵn, UNI-26 (T4, sổ cái) đã merge. Thuộc module Thu (Tuấn Anh).

Việc: `hold` ghi `DR FARE_HOLD` bằng cước đến cuối tuyến, từ chối nếu số dư thiếu. `release` ghi `CR FARE_RELEASE` bằng phần thừa. Quên xuống thì release = 0 và hold giữ nguyên. `charge` ghi `FARE_CHARGE` một lần cho metro.

Xong khi: buýt 6 km: release = hold − (3.000 + 450×6). Quên xuống thì không có dòng release.

SRS: UP-WAL-05..07. Bảo giữ bài kiểm tra hold/release; task này chỉ cung cấp Wallet. Cự ly đến cuối tuyến do Bảo cung cấp qua `NetworkQuery`; dùng bản giả ở đây.

## Lifecycle

| At | Step | Event | Note |
|---|---|---|---|
| 2026-10-28 | 1 | opened | Gate `mode: auto`. Phụ thuộc: T4 = UNI-26 (sổ cái, `LedgerService.post`), T2 = UNI-24 (`FareService`) |
| 2026-10-28 | 1 | awaiting approval | SPECS.md viết xong, có 10 câu hỏi (Q1 đến Q10). Chờ trả lời và `approve 1` |
| 2026-10-28 | 1 | answers | Người dùng trả lời Q1 đến Q10 (đồng ý đề xuất; Q2 chốt 15.000 m; Q3 a; Q5 a; Q7 a). Q10: ghi vào `docs/database/README.md` Q11 và `03-giao-dien-module.md` Q11. Chờ cụm từ `approve 1` (câu "chạy giúp tôi" không phải cụm từ duyệt) |
| 2026-10-28 | 1 | approved | `approve 1` |
| 2026-10-28 | 2 | auto-advance | covered by approve 1 |
| 2026-10-28 | 2 | plan written | `PLAN.md` (F1 đến F11, D1 đến D8) và `TEST.md` (T1 đến T18, U1 đến U8). Không có câu hỏi mới |
| 2026-10-28 | 3 | auto-advance | covered by approve 1 |
| 2026-10-28 | 3 | implemented | F1 đến F10 (19 file mới/sửa), review tĩnh xong, `SPECS.md` mục 6 điền. Chưa biên dịch, chưa chạy test. Không có CRITICAL mới ngoài D1 đến D8 |
| 2026-10-28 | 4 | auto-advance | covered by approve 1 |
| 2026-10-28 | 4 | verified | 27 test mới đạt ngay lần chạy đầu; cả bộ 290/290; `docs/api` `check=ok`, không đổi. Viết 3 trang overview và mục lục. Chờ `approve 4` |
| 2026-10-28 | 4 | approved | `approve 4`; D1 đến D8 xác nhận |
| 2026-10-28 | 5 | opened | Viết `DELIVERY.md`, stage file của task |
| 2026-10-28 | 5 | staged | `DELIVERY.md` viết; file của task đã stage (không gồm `.mcp.json`). Chờ người dùng commit và `approve 5` |
| 2026-10-28 | 5 | done | `approve 5`. Task đóng |

## Source search

| Query or topic | Source used | Result |
|---|---|---|
| Yêu cầu ví | `docs/specs/tuan-anh/srs-05-vi.md` UP-WAL-05..07, §3.2, §4 | Hold, release, charge; số dư sau một cụm giữ hoặc hoàn phải khớp tổng sổ; ca kiểm tra: buýt 6 km, không quẹt xuống |
| Quy tắc hold, release | `docs/database/05-account-wallet.md` §6.1, §4.2; `docs/database/07-afc-events-rides.md` mục B.5 | Hold = cước điểm lên → cuối tuyến, số dư < hold → từ chối; release ghi khi > 0; quên xuống: `Held` là cước cuối, `Released = 0`, ride `EXIT_INFERRED` |
| Giao diện module | `docs/specs/architecture/03-giao-dien-module.md` | `Wallet` (Tuấn Anh → Bảo), `FareQuote`, `NetworkQuery` (Bảo): cự ly tích lũy giữa hai điểm. Bản giả trả đúng số đã chốt, không tự đặt số mới. Q11 mở |
| Mã hiện có | `LedgerService`, `LedgerSource`, `WalletServiceImpl`, `FareService`, `FareQuoteResponse` | `LedgerService.post` đã là nơi ghi sổ duy nhất; `FareService.calculateFare` và `quoteByFareRuleId` đã có; chưa có `NetworkQuery`, chưa có hold, release, charge |
| Số cố định | `.vibe/UNI-24/TEST.md` T1, T2, U1, U2 | Metro 700 m = 8.595; 12.500 m = 18.625 |
| Câu hỏi mở của tài liệu | `docs/database/README.md` Q11, `03-giao-dien-module.md` Q11 | Chưa có Answer: demo có trả theo lượt bằng ví khi đi buýt không |
| Overview của chức năng | `docs/overview/` | Chưa có trang cho hold, release, charge (chỉ có UNI-26 cho sổ cái) |
| Thư viện / công cụ ngoài | Không cần | Không có mục nào chờ duyệt |

## References

| Name | Kind (library / tool / agent repo) | URL | Asked the user | Decision |
|---|---|---|---|---|
| (không có) | | | | |
